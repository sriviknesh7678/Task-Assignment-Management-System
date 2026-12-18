# Task Assignment Management System (FSD-18)

## 1. Project Overview
A full-stack **Task Assignment Management System** built for **Assignment FSD-18**. It enables **MANAGER** users to create tasks with start dates and deadlines and assign them to team **MEMBER** users, while **MEMBER** users view their assigned tasks and update progress in real time. The system enforces JWT authentication, strict role-based access control (RBAC), persistent MongoDB storage, and the critical scheduling rule: **a task deadline must not be earlier than its assignment date**.

---

## 2. Tech Stack Used
- **Backend:** Java 21, Spring Boot 3.5.7, Spring Web, Spring Security, Spring Data MongoDB, Bean Validation, JJWT 0.12.6, Springdoc OpenAPI (Swagger UI)
- **Database:** MongoDB (`users`, `tasks`, and `assignments` collections)
- **Frontend:** HTML5, CSS3, Vanilla ES6+ JavaScript (Fetch API with Bearer JWT)
- **Deployment Ready:** Docker (`backend/Dockerfile`), Docker Compose (`docker-compose.yml`), Vercel (`frontend/vercel.json`)

---

## 3. User Roles and Permissions

| Operation | `MANAGER` | `MEMBER` | Notes |
|---|---|---|---|
| Register & Login | Allowed | Allowed | Returns JWT Bearer token |
| List Members (`GET /api/users/members`) | Allowed | Denied (`403`) | Used to populate assignment dropdown |
| Create Task (`POST /api/tasks`) | Allowed | Denied (`403`) | Rejects `deadline < assignmentDate` or `deadline < startDate` |
| Assign Task (`POST /api/assignments`) | Allowed | Denied (`403`) | Rejects `deadline < assignmentDate` & duplicate assignments |
| View All Tasks (`GET /api/tasks`) | Allowed | Denied (`403`) | Returns tasks with nested assignments |
| View All Assignments (`GET /api/assignments`) | Allowed | Denied (`403`) | Full team assignment overview |
| View Own Assigned Tasks (`GET /api/assignments/my`, `GET /api/tasks/my`) | Denied (`403`) | Allowed | Scoped strictly to `memberId` from JWT |
| Update Task Progress (`PATCH /api/assignments/{id}/progress`) | Denied (`403`) | Allowed* | *Only for the owning member's own assignments |

### Critical Business Rule Enforcement
- **Deadline vs. Assignment Date Rule:** Both `POST /api/tasks` (at creation time) and `POST /api/assignments` (at assignment time) validate that `deadline >= assignmentDate` and `deadline >= startDate`. Any violating request is immediately rejected with `400 Bad Request` before persistence.

---

## 4. API Endpoints

### Public Endpoints
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/health` | Service health check |
| `POST` | `/api/auth/register` | Register a `MANAGER` or `MEMBER` account |
| `POST` | `/api/auth/login` | Authenticate user and receive JWT Bearer token |

### Protected Endpoints (Require `Authorization: Bearer <JWT>`)
| Method | Endpoint | Allowed Role(s) | Description |
|---|---|---|---|
| `GET` | `/api/auth/me` | `MANAGER`, `MEMBER` | Get current authenticated user profile |
| `GET` | `/api/users/members` | `MANAGER` | List all registered `MEMBER` users |
| `POST` | `/api/tasks` | `MANAGER` | Create task (and optionally assign to a member) with date validation |
| `GET` | `/api/tasks` | `MANAGER` | List all tasks and their assignments |
| `GET` | `/api/tasks/my` | `MEMBER` | Alias to list logged-in member's assigned tasks |
| `POST` | `/api/assignments` | `MANAGER` | Assign an existing task to a `MEMBER` |
| `GET` | `/api/assignments` | `MANAGER` | List all team assignments |
| `GET` | `/api/assignments/my` | `MEMBER` | List tasks assigned to the logged-in `MEMBER` |
| `PATCH` | `/api/assignments/{id}/progress` | `MEMBER` | Update own assignment progress (`ASSIGNED`, `IN_PROGRESS`, `COMPLETED`) |

Swagger UI is available locally at `http://localhost:8081/swagger-ui.html`.

---

## 5. Database Schema (MongoDB Collections)
Detailed ER diagram and specifications are also documented in [`docs/collections-diagram.md`](./docs/collections-diagram.md).

### `users` Collection
| Field | Type | Constraints | Description |
|---|---|---|---|
| `_id` | `ObjectId` | Primary Key | Unique user ID |
| `name` | `String` | Required | Display name |
| `email` | `String` | Required, Unique Index | Login email (lowercased) |
| `passwordHash` | `String` | Required | BCrypt password hash |
| `role` | `String` | Required, Indexed (`MANAGER` \| `MEMBER`) | RBAC role |
| `createdAt` | `Date` | Required | Account creation timestamp |
| `updatedAt` | `Date` | Required | Last update timestamp |

### `tasks` Collection
| Field | Type | Constraints | Description |
|---|---|---|---|
| `_id` | `ObjectId` | Primary Key | Unique task ID |
| `title` | `String` | Required | Task title |
| `description` | `String` | Optional | Task instructions |
| `startDate` | `LocalDate` | Required | Planned start date |
| `deadline` | `LocalDate` | Required (`>= assignmentDate`, `>= startDate`) | Task due date |
| `status` | `String` | Required, Indexed (`PENDING`, `IN_PROGRESS`, `COMPLETED`) | Overall task status |
| `createdBy` | `String` | Required, Indexed | Manager's `users._id` |
| `createdAt` | `Date` | Required | Creation timestamp |
| `updatedAt` | `Date` | Required | Last update timestamp |

### `assignments` Collection
| Field | Type | Constraints | Description |
|---|---|---|---|
| `_id` | `ObjectId` | Primary Key | Unique assignment ID |
| `taskId` | `String` | Required, Indexed, Unique `(taskId, memberId)` | References `tasks._id` |
| `memberId` | `String` | Required, Indexed, Unique `(taskId, memberId)` | References `users._id` (`MEMBER`) |
| `assignedBy` | `String` | Required | References `users._id` (`MANAGER`) |
| `assignmentDate` | `LocalDate` | Required (`<= task.deadline`) | Date task was assigned |
| `progressStatus` | `String` | Required (`ASSIGNED`, `IN_PROGRESS`, `COMPLETED`) | Member progress status |
| `progressNote` | `String` | Optional | Progress note |
| `createdAt` | `Date` | Required | Creation timestamp |
| `updatedAt` | `Date` | Required | Last update timestamp |

---

## 6. Steps to Run Locally

### Prerequisites
- Java 21+ (or JDK 21/24)
- Python 3 (or any static file server) for serving `frontend/`
- MongoDB Atlas access (`MONGODB_URI` defaults in `backend/src/main/resources/application.properties`; optional env override supported)

### 1. Run the Backend (2 lines)
Windows (PowerShell / CMD):
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
macOS / Linux:
```bash
cd backend
./mvnw spring-boot:run
```
*(Optional: run `.\mvnw.cmd test` or `./mvnw test` to execute unit/integration tests.)*  
Backend runs at `http://localhost:8081`.

### 2. Run the Frontend (2 lines)
```powershell
cd frontend
python -m http.server 5501
```
Open `http://localhost:5501` in your browser.

### Optional: Custom Environment Variables / Local Docker MongoDB
```powershell
$env:MONGODB_URI = "mongodb://localhost:27017/task_assignment_db"
$env:JWT_SECRET = "replace-with-a-base64-encoded-256-bit-secret-key-before-deploying"
$env:ALLOWED_ORIGINS = "http://localhost:5501,http://127.0.0.1:5501"
docker compose up -d
```

---

## 7. Live Deployment Links
- **Live Frontend URL:** https://fsd18-task-assignment-ui.onrender.com/
- **Live Backend API URL:** https://fsd18-task-assignment-api.onrender.com
- **Live Swagger / OpenAPI Docs:** https://fsd18-task-assignment-api.onrender.com/swagger-ui.html
- **Live Health Check:** https://fsd18-task-assignment-api.onrender.com/api/health
