package com.workboard;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

interface UserRepository extends JpaRepository<UserAccount,Long> { Optional<UserAccount> findByEmailIgnoreCase(String email); boolean existsByEmailIgnoreCase(String email); List<UserAccount> findByActiveTrueOrderByNameAsc(); }
interface ProjectRepository extends JpaRepository<ProjectSpace,Long> {
 @Query("select distinct p from ProjectSpace p left join p.members m where :admin = true or p.manager.id = :userId or m.id = :userId")
 Page<ProjectSpace> findVisible(@Param("userId") Long userId,@Param("admin") boolean admin,Pageable pageable);
 @Query("select distinct p from ProjectSpace p left join p.members m where (:admin = true or p.manager.id = :userId or m.id = :userId) and (:q is null or lower(p.name) like lower(concat('%',:q,'%')) or lower(coalesce(p.description,'')) like lower(concat('%',:q,'%'))) and (:status is null or p.status = :status)")
 Page<ProjectSpace> searchVisible(@Param("userId") Long userId,@Param("admin") boolean admin,@Param("q") String q,@Param("status") ProjectStatus status,Pageable pageable);
 List<ProjectSpace> findByManagerId(Long managerId);
}
interface TaskRepository extends JpaRepository<TaskItem,Long> {
 @Query("select t from TaskItem t where (:admin = true or t.project.manager.id = :userId or t.assignee.id = :userId or exists (select m.id from ProjectSpace p join p.members m where p.id=t.project.id and m.id=:userId)) and (:projectId is null or t.project.id=:projectId) and (:assigneeId is null or t.assignee.id=:assigneeId) and (:status is null or t.status=:status) and (:priority is null or t.priority=:priority) and (:q is null or lower(t.title) like lower(concat('%',:q,'%')))" )
 Page<TaskItem> searchVisible(@Param("userId") Long userId,@Param("admin") boolean admin,@Param("projectId") Long projectId,@Param("assigneeId") Long assigneeId,@Param("status") TaskStatus status,@Param("priority") Priority priority,@Param("q") String q,Pageable pageable);
 long countByProjectId(Long projectId); long countByProjectIdAndStatus(Long projectId,TaskStatus status);
 List<TaskItem> findTop8ByDueDateBetweenAndStatusNotOrderByDueDateAsc(LocalDate start,LocalDate end,TaskStatus status);
 List<TaskItem> findByProjectId(Long projectId);
}
interface CommentRepository extends JpaRepository<TaskComment,Long> { List<TaskComment> findByTaskIdOrderByCreatedAtAsc(Long taskId); }
interface AttachmentRepository extends JpaRepository<TaskAttachment,Long> { List<TaskAttachment> findByTaskIdOrderByCreatedAtDesc(Long taskId); }
interface AuditRepository extends JpaRepository<AuditEvent,Long> { Page<AuditEvent> findAllByOrderByCreatedAtDesc(Pageable pageable); }
