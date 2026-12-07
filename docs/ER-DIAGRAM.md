# Workboard data model

```mermaid
erDiagram
  USERS ||--o{ PROJECTS : manages
  USERS }o--o{ PROJECTS : joins
  PROJECTS ||--o{ TASKS : contains
  USERS ||--o{ TASKS : assigned_to
  USERS ||--o{ TASKS : creates
  TASKS ||--o{ TASK_COMMENTS : has
  USERS ||--o{ TASK_COMMENTS : writes
  TASKS ||--o{ TASK_ATTACHMENTS : includes
  USERS ||--o{ TASK_ATTACHMENTS : uploads
  USERS o|--o{ AUDIT_EVENTS : performs
  USERS { bigint id PK string name string email UK string password_hash string role }
  PROJECTS { bigint id PK string name string status date deadline bigint manager_id FK }
  PROJECT_MEMBERS { bigint project_id PK_FK bigint user_id PK_FK }
  TASKS { bigint id PK string title string status string priority date due_date bigint project_id FK bigint assignee_id FK bigint created_by_id FK }
  TASK_COMMENTS { bigint id PK text body bigint task_id FK bigint author_id FK }
  TASK_ATTACHMENTS { bigint id PK string file_name string storage_key bigint task_id FK bigint uploaded_by_id FK }
  AUDIT_EVENTS { bigint id PK string action string entity_type bigint entity_id bigint actor_id FK }
```

`PROJECT_MEMBERS` is the many-to-many membership join. `TASKS.project_id` cascades on project deletion; deleting a task cascades its comments and attachment metadata. User deletion cascades membership joins, sets task assignments and audit actors to null, and is otherwise restricted by created records.
