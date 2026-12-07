package com.workboard;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

record RegisterRequest(@NotBlank @Size(max=120) String name,@NotBlank @Email @Size(max=190) String email,@NotBlank @Size(min=10,max=72) String password) {}
record LoginRequest(@NotBlank @Email String email,@NotBlank String password) {}
record UserView(Long id,String name,String email,Role role,String avatarUrl) {}
record AuthResponse(String token,String tokenType,UserView user) {}
record ProjectRequest(@NotBlank @Size(max=180) String name,@Size(max=4000) String description,ProjectStatus status,@Pattern(regexp="^#[0-9A-Fa-f]{6}$") String color,LocalDate startDate,LocalDate deadline,Long managerId,List<Long> memberIds) {}
record ProjectView(Long id,String name,String description,ProjectStatus status,String color,LocalDate startDate,LocalDate deadline,UserView manager,List<UserView> members,long taskCount,long completedTasks) {}
record TaskRequest(@NotBlank @Size(max=180) String title,@Size(max=5000) String description,@NotNull Long projectId,Long assigneeId,TaskStatus status,Priority priority,LocalDate dueDate) {}
record TaskUpdateRequest(@Size(max=180) String title,@Size(max=5000) String description,Long projectId,Long assigneeId,TaskStatus status,Priority priority,LocalDate dueDate) {}
record TaskView(Long id,String title,String description,TaskStatus status,Priority priority,LocalDate dueDate,Long projectId,String projectName,UserView assignee,UserView createdBy,LocalDateTime createdAt,LocalDateTime updatedAt) {}
record CommentRequest(@NotBlank @Size(max=4000) String body) {}
record CommentView(Long id,String body,UserView author,LocalDateTime createdAt) {}
record PageView<T>(List<T> content,int page,int size,long totalElements,int totalPages,boolean last) {}
record DashboardView(long projectCount,long taskCount,long completedTasks,long pendingTasks,long overdueTasks,double completionRate,List<StatView> taskByStatus,List<ProjectView> projects,List<TaskView> upcomingDeadlines,List<StatView> teamPerformance) {}
record StatView(String label,long value,String color) {}
record ErrorView(String code,String message,LocalDateTime timestamp,java.util.Map<String,String> fieldErrors) {}
record AuditView(Long id,String actor,String action,String entityType,Long entityId,String details,LocalDateTime createdAt) {}
record MemberRequest(@NotNull List<Long> memberIds) {}
