package com.workboard;

import jakarta.transaction.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;

@Service
class DashboardService {
 private final ProjectService projects; private final TaskService taskService; private final UserRepository users; private final AuditRepository audits;
 DashboardService(ProjectService projects,TaskService taskService,UserRepository users,AuditRepository audits){this.projects=projects;this.taskService=taskService;this.users=users;this.audits=audits;}
 @Transactional DashboardView build(String email){var p=projects.page(email,null,null,0,100);var t=taskService.list(email,null,null,null,null,null,0,100);long completed=t.content().stream().filter(x->x.status()==TaskStatus.COMPLETED).count();long overdue=t.content().stream().filter(x->x.dueDate()!=null&&x.dueDate().isBefore(LocalDate.now())&&x.status()!=TaskStatus.COMPLETED).count();var status=List.of(new StatView("To do",t.content().stream().filter(x->x.status()==TaskStatus.TODO).count(),"#9AA8BF"),new StatView("In progress",t.content().stream().filter(x->x.status()==TaskStatus.IN_PROGRESS).count(),"#3B6EF5"),new StatView("Completed",completed,"#35A879"));var upcoming=t.content().stream().filter(x->x.dueDate()!=null&&!x.dueDate().isBefore(LocalDate.now())&&x.status()!=TaskStatus.COMPLETED).sorted(Comparator.comparing(TaskView::dueDate)).limit(5).toList();Map<Long,long[]> performance=new LinkedHashMap<>();for(TaskView x:t.content()){if(x.assignee()!=null){long[] n=performance.computeIfAbsent(x.assignee().id(),k->new long[]{0,0});n[0]++;if(x.status()==TaskStatus.COMPLETED)n[1]++;}}List<StatView> team=performance.entrySet().stream().map(e->{UserAccount u=users.findById(e.getKey()).orElse(null);return new StatView(u==null?"Team member":u.getName(),e.getValue()[1],"#3B6EF5");}).toList();long total=t.totalElements();return new DashboardView(p.totalElements(),total,completed,Math.max(0,total-completed),overdue,total==0?0:Math.round((completed*1000.0/total))/10.0,status,p.content(),upcoming,team);}
 @Transactional PageView<AuditView> audit(int page,int size){var p=audits.findAllByOrderByCreatedAtDesc(PageRequest.of(page,Math.min(size,100)));return new PageView<>(p.getContent().stream().map(a->new AuditView(a.getId(),a.getActor()==null?"System":a.getActor().getName(),a.getAction(),a.getEntityType(),a.getEntityId(),a.getDetails(),a.getCreatedAt())).toList(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages(),p.isLast());}
}
@RestController @RequestMapping("/api/v1")
class DashboardController {
 private final DashboardService dashboard;DashboardController(DashboardService dashboard){this.dashboard=dashboard;}
 @GetMapping("/dashboard") DashboardView dashboard(Authentication a){return dashboard.build(a.getName());}
 @GetMapping("/audit") @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") PageView<AuditView> audit(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return dashboard.audit(page,size);}
}
