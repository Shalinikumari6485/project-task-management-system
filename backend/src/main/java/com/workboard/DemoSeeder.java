package com.workboard;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.LocalDate;
import java.util.List;

@Configuration
class DemoSeeder {
 @Bean ApplicationRunner seedDemo(UserRepository users,ProjectRepository projects,TaskRepository tasks,PasswordEncoder encoder,@Value("${app.demo-seed:true}") boolean enabled){return args->{if(!enabled||users.count()>0)return;
  UserAccount maya=user(users,encoder,"Maya Chen","maya@workboard.local",Role.PROJECT_MANAGER);UserAccount leo=user(users,encoder,"Leo Martin","leo@workboard.local",Role.MEMBER);UserAccount priya=user(users,encoder,"Priya Shah","priya@workboard.local",Role.MEMBER);UserAccount noah=user(users,encoder,"Noah Williams","noah@workboard.local",Role.MEMBER);UserAccount admin=user(users,encoder,"Avery Brooks","admin@workboard.local",Role.ADMIN);
  ProjectSpace p1=project(projects,"Website refresh","A clearer, faster customer website experience.","#3B6EF5",maya,LocalDate.now().plusDays(12),List.of(leo,priya));ProjectSpace p2=project(projects,"Mobile app launch","Ship the first release with a polished onboarding journey.","#8A67E8",maya,LocalDate.now().plusDays(24),List.of(noah,priya));ProjectSpace p3=project(projects,"Analytics foundation","Reliable reporting for the teams making the next decisions.","#26A889",maya,LocalDate.now().plusDays(38),List.of(leo,noah));
  task(tasks,p1,"Map the customer journey","Capture key paths and friction points.",TaskStatus.COMPLETED,Priority.HIGH,LocalDate.now().minusDays(1),leo,maya);task(tasks,p1,"Refresh homepage wireframes","Build a flexible responsive page system.",TaskStatus.IN_PROGRESS,Priority.HIGH,LocalDate.now().plusDays(2),priya,maya);task(tasks,p1,"Review the design system","Align colors, type, and component states.",TaskStatus.TODO,Priority.MEDIUM,LocalDate.now().plusDays(5),leo,maya);task(tasks,p1,"Prepare launch checklist","Confirm content, QA, and release owners.",TaskStatus.TODO,Priority.LOW,LocalDate.now().plusDays(8),maya,maya);
  task(tasks,p2,"Set up app navigation","Add the core tab and deep-link structure.",TaskStatus.IN_PROGRESS,Priority.MEDIUM,LocalDate.now().plusDays(4),noah,maya);task(tasks,p2,"Design onboarding screens","Create a concise first-run experience.",TaskStatus.TODO,Priority.HIGH,LocalDate.now().plusDays(7),priya,maya);task(tasks,p2,"Run accessibility review","Check contrast, keyboard paths, and labels.",TaskStatus.TODO,Priority.MEDIUM,LocalDate.now().plusDays(11),noah,maya);
  task(tasks,p3,"Define event taxonomy","Agree on event names and ownership.",TaskStatus.COMPLETED,Priority.MEDIUM,LocalDate.now().minusDays(2),leo,maya);task(tasks,p3,"Connect the metrics pipeline","Validate events from source to dashboard.",TaskStatus.IN_PROGRESS,Priority.HIGH,LocalDate.now().plusDays(6),noah,maya);task(tasks,p3,"Draft reporting views","Sketch useful weekly and monthly summaries.",TaskStatus.TODO,Priority.LOW,LocalDate.now().plusDays(13),leo,maya);
 };}
 private UserAccount user(UserRepository repo,PasswordEncoder encoder,String name,String email,Role role){UserAccount u=new UserAccount();u.setName(name);u.setEmail(email);u.setPasswordHash(encoder.encode("WorkboardDemo!2026"));u.setRole(role);return repo.save(u);}
 private ProjectSpace project(ProjectRepository repo,String name,String desc,String color,UserAccount manager,LocalDate deadline,List<UserAccount> members){ProjectSpace p=new ProjectSpace();p.setName(name);p.setDescription(desc);p.setStatus(ProjectStatus.ACTIVE);p.setColor(color);p.setStartDate(LocalDate.now().minusDays(10));p.setDeadline(deadline);p.setManager(manager);p.getMembers().addAll(members);return repo.save(p);}
 private void task(TaskRepository repo,ProjectSpace p,String title,String desc,TaskStatus status,Priority priority,LocalDate due,UserAccount assignee,UserAccount creator){TaskItem t=new TaskItem();t.setProject(p);t.setTitle(title);t.setDescription(desc);t.setStatus(status);t.setPriority(priority);t.setDueDate(due);t.setAssignee(assignee);t.setCreatedBy(creator);repo.save(t);}
}
