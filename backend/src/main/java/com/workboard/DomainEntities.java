package com.workboard;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Getter @Setter @NoArgsConstructor @Entity @Table(name="users")
class UserAccount {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=120) private String name;
 @Column(nullable=false,unique=true,length=190) private String email;
 @Column(name="password_hash",nullable=false,length=100) private String passwordHash;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private Role role=Role.MEMBER;
 @Column(name="avatar_url",length=500) private String avatarUrl;
 @Column(nullable=false) private boolean active=true;
 @CreationTimestamp @Column(name="created_at",updatable=false) private LocalDateTime createdAt;
 @UpdateTimestamp @Column(name="updated_at") private LocalDateTime updatedAt;
}

@Getter @Setter @NoArgsConstructor @Entity @Table(name="projects")
class ProjectSpace {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=180) private String name;
 @Column(columnDefinition="TEXT") private String description;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private ProjectStatus status=ProjectStatus.ACTIVE;
 @Column(nullable=false,length=20) private String color="#3B6EF5";
 @Column(name="start_date") private LocalDate startDate;
 private LocalDate deadline;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="manager_id") private UserAccount manager;
	 @ManyToMany(fetch=FetchType.LAZY) @JoinTable(name="project_members",joinColumns=@JoinColumn(name="project_id"),inverseJoinColumns=@JoinColumn(name="user_id")) private Set<UserAccount> members=new HashSet<>();
	 @OneToMany(mappedBy="project",cascade=CascadeType.REMOVE,orphanRemoval=true) private Set<TaskItem> tasks=new HashSet<>();
 @CreationTimestamp @Column(name="created_at",updatable=false) private LocalDateTime createdAt;
 @UpdateTimestamp @Column(name="updated_at") private LocalDateTime updatedAt;
}

@Getter @Setter @NoArgsConstructor @Entity @Table(name="tasks")
class TaskItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=180) private String title;
 @Column(columnDefinition="TEXT") private String description;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private TaskStatus status=TaskStatus.TODO;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private Priority priority=Priority.MEDIUM;
 @Column(name="due_date") private LocalDate dueDate;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="project_id") private ProjectSpace project;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="assignee_id") private UserAccount assignee;
	 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="created_by_id") private UserAccount createdBy;
	 @OneToMany(mappedBy="task",cascade=CascadeType.REMOVE,orphanRemoval=true) private Set<TaskComment> comments=new HashSet<>();
	 @OneToMany(mappedBy="task",cascade=CascadeType.REMOVE,orphanRemoval=true) private Set<TaskAttachment> attachments=new HashSet<>();
 @CreationTimestamp @Column(name="created_at",updatable=false) private LocalDateTime createdAt;
 @UpdateTimestamp @Column(name="updated_at") private LocalDateTime updatedAt;
}

@Getter @Setter @NoArgsConstructor @Entity @Table(name="task_comments")
class TaskComment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,columnDefinition="TEXT") private String body;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="task_id") private TaskItem task;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="author_id") private UserAccount author;
 @CreationTimestamp @Column(name="created_at",updatable=false) private LocalDateTime createdAt;
}

@Getter @Setter @NoArgsConstructor @Entity @Table(name="task_attachments")
class TaskAttachment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="file_name",nullable=false,length=255) private String fileName;
 @Column(name="storage_key",nullable=false,length=500) private String storageKey;
 @Column(name="content_type",length=120) private String contentType;
 @Column(name="size_bytes",nullable=false) private long sizeBytes;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="task_id") private TaskItem task;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="uploaded_by_id") private UserAccount uploadedBy;
 @CreationTimestamp @Column(name="created_at",updatable=false) private LocalDateTime createdAt;
}

@Getter @Setter @NoArgsConstructor @Entity @Table(name="audit_events")
class AuditEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="actor_id") private UserAccount actor;
 @Column(nullable=false,length=80) private String action;
 @Column(name="entity_type",nullable=false,length=80) private String entityType;
 @Column(name="entity_id") private Long entityId;
 @Column(length=1000) private String details;
 @CreationTimestamp @Column(name="created_at",updatable=false) private LocalDateTime createdAt;
}

enum Role { ADMIN, PROJECT_MANAGER, MEMBER }
enum ProjectStatus { ACTIVE, ON_HOLD, COMPLETED }
enum TaskStatus { TODO, IN_PROGRESS, COMPLETED }
enum Priority { LOW, MEDIUM, HIGH }
