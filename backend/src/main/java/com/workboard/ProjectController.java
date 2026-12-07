package com.workboard;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
class AuditService {
 private final AuditRepository repo; private final UserRepository users;
 AuditService(AuditRepository repo,UserRepository users){this.repo=repo;this.users=users;}
 void record(String email,String action,String type,Long id,String details){ AuditEvent e=new AuditEvent(); e.setActor(users.findByEmailIgnoreCase(email).orElse(null)); e.setAction(action); e.setEntityType(type); e.setEntityId(id); e.setDetails(details==null?null:details.substring(0,Math.min(details.length(),1000))); repo.save(e); }
}

@Service
class ProjectService {
 private final ProjectRepository projects; private final UserRepository users; private final TaskRepository tasks; private final AuditService audit;
 ProjectService(ProjectRepository projects,UserRepository users,TaskRepository tasks,AuditService audit){this.projects=projects;this.users=users;this.tasks=tasks;this.audit=audit;}
 private UserAccount actor(String email){return users.findByEmailIgnoreCase(email).orElseThrow(()->new EntityNotFoundException("User not found"));}
 private boolean admin(UserAccount u){return u.getRole()==Role.ADMIN;}
 ProjectSpace requireVisible(Long id,UserAccount u){ProjectSpace p=projects.findById(id).orElseThrow(()->new EntityNotFoundException("Project not found")); if(!canAccess(p,u)) throw new AccessDeniedException("Project access denied"); return p;}
 boolean canAccess(ProjectSpace p,UserAccount u){return admin(u)||p.getManager().getId().equals(u.getId())||p.getMembers().stream().anyMatch(m->m.getId().equals(u.getId()));}
 boolean canManage(ProjectSpace p,UserAccount u){return admin(u)||p.getManager().getId().equals(u.getId());}
 @Transactional List<ProjectView> list(String email,String q,ProjectStatus status,int page,int size){UserAccount u=actor(email); var p=projects.searchVisible(u.getId(),admin(u),clean(q),status,PageRequest.of(page,Math.min(size,100),org.springframework.data.domain.Sort.by("deadline").ascending())); return p.getContent().stream().map(this::view).toList();}
 @Transactional PageView<ProjectView> page(String email,String q,ProjectStatus status,int page,int size){UserAccount u=actor(email); var p=projects.searchVisible(u.getId(),admin(u),clean(q),status,PageRequest.of(page,Math.min(size,100),org.springframework.data.domain.Sort.by("deadline").ascending())); return new PageView<>(p.getContent().stream().map(this::view).toList(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages(),p.isLast());}
 @Transactional ProjectView get(String email,Long id){return view(requireVisible(id,actor(email)));}
 @Transactional ProjectView create(String email,ProjectRequest r){UserAccount u=actor(email); if(u.getRole()==Role.MEMBER) throw new AccessDeniedException("Only a project manager or admin can create projects"); UserAccount manager=resolveManager(r.managerId(),u); if(!admin(u)&&!manager.getId().equals(u.getId())) throw new AccessDeniedException("Project managers may assign themselves only"); ProjectSpace p=new ProjectSpace(); p.setName(r.name().trim()); p.setDescription(r.description()); p.setManager(manager); setFields(p,r); p.setMembers(resolveMembers(r.memberIds())); projects.save(p); audit.record(email,"PROJECT_CREATED","project",p.getId(),p.getName()); return view(p);}
 @Transactional ProjectView update(String email,Long id,ProjectRequest r){UserAccount u=actor(email); ProjectSpace p=requireVisible(id,u); if(!canManage(p,u)) throw new AccessDeniedException("Only the project manager or admin can edit this project"); UserAccount manager=resolveManager(r.managerId(),p.getManager()); if(!admin(u)&&!manager.getId().equals(u.getId())) throw new AccessDeniedException("Only an admin may reassign the project manager"); p.setName(r.name().trim()); p.setDescription(r.description()); p.setManager(manager); setFields(p,r); if(r.memberIds()!=null)p.setMembers(resolveMembers(r.memberIds())); audit.record(email,"PROJECT_UPDATED","project",p.getId(),p.getName()); return view(p);}
 @Transactional void delete(String email,Long id){UserAccount u=actor(email); ProjectSpace p=requireVisible(id,u); if(!canManage(p,u))throw new AccessDeniedException("Only the project manager or admin can delete this project"); audit.record(email,"PROJECT_DELETED","project",id,p.getName()); projects.delete(p);}
 @Transactional ProjectView setMembers(String email,Long id,List<Long> ids){UserAccount u=actor(email);ProjectSpace p=requireVisible(id,u);if(!canManage(p,u))throw new AccessDeniedException("Membership changes require project manager or admin");p.setMembers(resolveMembers(ids));audit.record(email,"PROJECT_MEMBERS_UPDATED","project",id,"members="+ids.size());return view(p);}
 private UserAccount resolveManager(Long id,UserAccount fallback){if(id==null)return fallback; UserAccount u=users.findById(id).orElseThrow(()->new EntityNotFoundException("Project manager not found")); if(u.getRole()!=Role.PROJECT_MANAGER&&u.getRole()!=Role.ADMIN)throw new IllegalArgumentException("Manager must have a Project Manager or Admin role");return u;}
 private Set<UserAccount> resolveMembers(List<Long> ids){if(ids==null)return Set.of();return ids.stream().distinct().map(id->users.findById(id).orElseThrow(()->new EntityNotFoundException("Team member not found: "+id))).filter(UserAccount::isActive).collect(Collectors.toSet());}
 private void setFields(ProjectSpace p,ProjectRequest r){if(r.status()!=null)p.setStatus(r.status());if(r.color()!=null)p.setColor(r.color());p.setStartDate(r.startDate());p.setDeadline(r.deadline());if(p.getDeadline()!=null&&p.getStartDate()!=null&&p.getDeadline().isBefore(p.getStartDate()))throw new IllegalArgumentException("Deadline cannot be before the start date");}
 private String clean(String q){return q==null||q.isBlank()?null:q.trim();}
 private UserView uv(UserAccount u){return u==null?null:new UserView(u.getId(),u.getName(),u.getEmail(),u.getRole(),u.getAvatarUrl());}
 private ProjectView view(ProjectSpace p){return new ProjectView(p.getId(),p.getName(),p.getDescription(),p.getStatus(),p.getColor(),p.getStartDate(),p.getDeadline(),uv(p.getManager()),p.getMembers().stream().map(this::uv).toList(),tasks.countByProjectId(p.getId()),tasks.countByProjectIdAndStatus(p.getId(),TaskStatus.COMPLETED));}
}

@RestController @RequestMapping("/api/v1/projects")
class ProjectController {
 private final ProjectService service; ProjectController(ProjectService service){this.service=service;}
 @GetMapping PageView<ProjectView> list(Authentication a,@RequestParam(required=false) String q,@RequestParam(required=false) ProjectStatus status,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){if(page<0)throw new IllegalArgumentException("page must be non-negative");return service.page(a.getName(),q,status,page,size);}
 @GetMapping("/{id}") ProjectView get(Authentication a,@PathVariable Long id){return service.get(a.getName(),id);}
 @PostMapping @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED) ProjectView create(Authentication a,@Valid @RequestBody ProjectRequest r){return service.create(a.getName(),r);}
 @PutMapping("/{id}") ProjectView update(Authentication a,@PathVariable Long id,@Valid @RequestBody ProjectRequest r){return service.update(a.getName(),id,r);}
 @DeleteMapping("/{id}") @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) void delete(Authentication a,@PathVariable Long id){service.delete(a.getName(),id);}
 @PutMapping("/{id}/members") ProjectView members(Authentication a,@PathVariable Long id,@Valid @RequestBody MemberRequest r){return service.setMembers(a.getName(),id,r.memberIds());}
}
