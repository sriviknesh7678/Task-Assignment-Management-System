# MongoDB Collections & Schema Diagram — Task Assignment Management System (FSD-18)

**Assignment ID:** `FSD-18`  
**System:** Task Assignment Management System  
**Database:** MongoDB (`task_assignment_db`)  
**User Roles:** `MANAGER`, `MEMBER`

---

## 1. Entity-Relationship (Collections) Diagram

```mermaid
erDiagram
    USERS {
        ObjectId _id PK "Unique user identifier"
        String name "Full name of the user"
        String email UK "Unique login email address"
        String passwordHash "Bcrypt-hashed password"
        String role "MANAGER or MEMBER"
        Date createdAt "Account creation timestamp"
        Date updatedAt "Last profile update timestamp"
    }

    TASKS {
        ObjectId _id PK "Unique task identifier"
        String title "Short task title"
        String description "Detailed task instructions"
        Date startDate "Scheduled task start date"
        Date deadline "Task due date (must be >= assignmentDate and >= startDate)"
        String status "PENDING, IN_PROGRESS, or COMPLETED"
        ObjectId createdBy FK "References USERS._id (MANAGER)"
        Date createdAt "Task creation timestamp"
        Date updatedAt "Last task update timestamp"
    }

    ASSIGNMENTS {
        ObjectId _id PK "Unique assignment identifier"
        ObjectId taskId FK "References TASKS._id"
        ObjectId memberId FK "References USERS._id (MEMBER)"
        ObjectId assignedBy FK "References USERS._id (MANAGER)"
        Date assignmentDate "Date the task was assigned (must be <= task deadline)"
        String progressStatus "ASSIGNED, IN_PROGRESS, or COMPLETED"
        String progressNote "Optional status update note from MEMBER"
        Date createdAt "Assignment creation timestamp"
        Date updatedAt "Last progress update timestamp"
    }

    USERS ||--o{ TASKS : "creates (createdBy)"
    USERS ||--o{ ASSIGNMENTS : "assigns (assignedBy)"
    USERS ||--o{ ASSIGNMENTS : "receives (memberId)"
    TASKS ||--o{ ASSIGNMENTS : "has (taskId)"
```

---

## 2. Design Rationale: Referencing vs. Embedding

This schema uses **normalized document references (`ObjectId`)** across three collections (`users`, `tasks`, and `assignments`) rather than embedding tasks or assignments inside `users`:

1. **Role-Specific Queries & Real-Time State:**
   - A `MANAGER` queries all tasks and assignments across the team (`tasks` + `assignments` via `$lookup` / populate).
   - A `MEMBER` queries only their own assigned tasks (`assignments` filtered by `memberId` from the verified JWT payload).
2. **Avoids Unbounded Array Growth:**
   - Embedding tasks inside `users` would cause documents to grow unboundedly as managers create and members receive more tasks over time.
3. **Flexible Multi-Member Assignment:**
   - Separating `assignments` from `tasks` allows a single task to be assigned to one or more `MEMBER` users without duplicating core task details (`title`, `description`, `startDate`, `deadline`), while letting each member independently update `progressStatus`.
4. **Strict Referential & Business Rule Enforcement:**
   - Keeping `assignmentDate` in `assignments` and `startDate` / `deadline` in `tasks` cleanly supports validating the critical scheduling rule before persistence.

---

## 3. Collection Specifications

### 3.1 `users` Collection
Stores registered system users (`MANAGER` and `MEMBER`) for JWT authentication and role-based access control (RBAC).

| Field | BSON Type | Constraints | Description |
|---|---|---|---|
| `_id` | `ObjectId` | Primary Key, Auto-generated | Unique identifier for the user |
| `name` | `String` | Required, trimmed | User's display name |
| `email` | `String` | Required, Unique, lowercase | Login identifier |
| `passwordHash` | `String` | Required | Salted password hash (never returned in API responses) |
| `role` | `String` | Required, Enum: `MANAGER`, `MEMBER` | Controls API and frontend route permissions |
| `createdAt` | `Date` | Required, Default: `now()` | Record creation timestamp |
| `updatedAt` | `Date` | Required, Default: `now()` | Last update timestamp |

**Sample Document (`users`):**
```json
{
  "_id": { "$oid": "67591a10f1a2b3c4d5e60001" },
  "name": "Ananya Rao",
  "email": "ananya.manager@example.com",
  "passwordHash": "$2b$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW",
  "role": "MANAGER",
  "createdAt": { "$date": "2026-12-11T09:00:00Z" },
  "updatedAt": { "$date": "2026-12-11T09:00:00Z" }
}
```

---

### 3.2 `tasks` Collection
Stores tasks created by a `MANAGER`, including scheduling boundaries (`startDate`, `deadline`).

| Field | BSON Type | Constraints | Description |
|---|---|---|---|
| `_id` | `ObjectId` | Primary Key, Auto-generated | Unique identifier for the task |
| `title` | `String` | Required, trimmed | Task title |
| `description` | `String` | Optional, Default: `""` | Task details and acceptance notes |
| `startDate` | `Date` | Required | Planned start date of the task |
| `deadline` | `Date` | Required, Must satisfy `deadline >= startDate` & `deadline >= assignmentDate` | Due date for task completion |
| `status` | `String` | Required, Enum: `PENDING`, `IN_PROGRESS`, `COMPLETED` | Overall task lifecycle status |
| `createdBy` | `ObjectId` | Required, FK -> `users._id` | ID of the `MANAGER` who created the task |
| `createdAt` | `Date` | Required, Default: `now()` | Record creation timestamp |
| `updatedAt` | `Date` | Required, Default: `now()` | Last update timestamp |

**Sample Document (`tasks`):**
```json
{
  "_id": { "$oid": "67591b20f1a2b3c4d5e60101" },
  "title": "Implement JWT Auth Middleware",
  "description": "Protect all task and assignment endpoints using JWT and role checks.",
  "startDate": { "$date": "2026-12-11T00:00:00Z" },
  "deadline": { "$date": "2026-12-15T23:59:59Z" },
  "status": "IN_PROGRESS",
  "createdBy": { "$oid": "67591a10f1a2b3c4d5e60001" },
  "createdAt": { "$date": "2026-12-11T09:15:00Z" },
  "updatedAt": { "$date": "2026-12-11T09:15:00Z" }
}
```

---

### 3.3 `assignments` Collection
Links tasks to `MEMBER` users and tracks assignment dates and member task progress in real time.

| Field | BSON Type | Constraints | Description |
|---|---|---|---|
| `_id` | `ObjectId` | Primary Key, Auto-generated | Unique identifier for the assignment |
| `taskId` | `ObjectId` | Required, FK -> `tasks._id` | Assigned task reference |
| `memberId` | `ObjectId` | Required, FK -> `users._id` | Assignee user (`role === "MEMBER"`) |
| `assignedBy` | `ObjectId` | Required, FK -> `users._id` | Assigning user (`role === "MANAGER"`) |
| `assignmentDate` | `Date` | Required, Default: `now()`, Must satisfy `assignmentDate <= task.deadline` | Date the task was assigned |
| `progressStatus` | `String` | Required, Enum: `ASSIGNED`, `IN_PROGRESS`, `COMPLETED` | Member's current progress on the task |
| `progressNote` | `String` | Optional, Default: `""` | Optional note added by the member |
| `createdAt` | `Date` | Required, Default: `now()` | Record creation timestamp |
| `updatedAt` | `Date` | Required, Default: `now()` | Last progress update timestamp |

**Sample Document (`assignments`):**
```json
{
  "_id": { "$oid": "67591c30f1a2b3c4d5e60201" },
  "taskId": { "$oid": "67591b20f1a2b3c4d5e60101" },
  "memberId": { "$oid": "67591a10f1a2b3c4d5e60002" },
  "assignedBy": { "$oid": "67591a10f1a2b3c4d5e60001" },
  "assignmentDate": { "$date": "2026-12-11T09:20:00Z" },
  "progressStatus": "IN_PROGRESS",
  "progressNote": "JWT verification middleware implemented; adding role guards.",
  "createdAt": { "$date": "2026-12-11T09:20:00Z" },
  "updatedAt": { "$date": "2026-12-11T10:05:00Z" }
}
```

---

## 4. Critical Business Rule & Validation

> **Rule (Section 04 of FSD-18):**  
> *A task deadline must not be earlier than its assignment date. Tasks violating this rule must be rejected at creation time.*

### Enforcement Points
1. **At Task Creation (`POST /api/tasks`):**
   - Validate that `deadline >= startDate` and, when `assignmentDate` is provided (or defaulted to creation time `now()`), validate `deadline >= assignmentDate`.
   - Reject invalid payloads immediately with **HTTP `400 Bad Request`** before inserting into MongoDB.
2. **At Task Assignment (`POST /api/assignments`):**
   - Fetch the target task from `tasks`, verify `task.deadline >= assignmentDate` (and verify the assignee has `role === "MEMBER"`).
   - Reject invalid assignments with **HTTP `400 Bad Request`**.
3. **Database-Level Schema Validation (`$jsonSchema` + `$expr`):**
```js
db.createCollection("tasks", {
  validator: {
    $and: [
      {
        $jsonSchema: {
          bsonType: "object",
          required: ["title", "startDate", "deadline", "status", "createdBy"],
          properties: {
            title: { bsonType: "string" },
            startDate: { bsonType: "date" },
            deadline: { bsonType: "date" },
            status: { enum: ["PENDING", "IN_PROGRESS", "COMPLETED"] },
            createdBy: { bsonType: "objectId" }
          }
        }
      },
      { $expr: { $gte: ["$deadline", "$startDate"] } }
    ]
  }
});
```

---

## 5. Indexes Strategy

| Collection | Index Definition | Options | Purpose |
|---|---|---|---|
| `users` | `{ email: 1 }` | `{ unique: true }` | Fast login lookup & prevents duplicate accounts |
| `users` | `{ role: 1 }` | — | Quickly list all `MEMBER` users for assignment dropdowns |
| `tasks` | `{ createdBy: 1, deadline: 1 }` | — | Manager dashboard task listing sorted by deadline |
| `assignments` | `{ taskId: 1, memberId: 1 }` | `{ unique: true }` | Prevents assigning the same task twice to the same member |
| `assignments` | `{ memberId: 1, progressStatus: 1 }` | — | Fast lookup of assigned tasks for the logged-in `MEMBER` |

---

## 6. Role-Based Access Control (RBAC) Mapping

| Operation | `MANAGER` | `MEMBER` | Target Collection(s) |
|---|---|---|---|
| Register & Login (JWT issued) | Allowed | Allowed | `users` |
| Create Task (with date validation) | Allowed | Denied (`403`) | `tasks` |
| Assign Task to Member | Allowed | Denied (`403`) | `tasks`, `assignments`, `users` |
| View All Tasks & Assignments | Allowed | Denied (`403`) | `tasks`, `assignments` |
| View Own Assigned Tasks | Optional / Filtered | Allowed (own `memberId` only) | `assignments`, `tasks` |
| Update Task Progress | Allowed | Allowed (own assignments only) | `assignments` |
