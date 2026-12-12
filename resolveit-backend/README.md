# WORKDESK Backend (`resolveit-backend`)

Spring Boot 3.5.16 + Java 21 + PostgreSQL backend for the **ResolveIT (WORKDESK)** Support Ticket Management System.

---

## 1. Technology Stack & Dependencies

| Technology / Dependency | Purpose |
|---|---|
| **Java 21 LTS** | Core language runtime (`record` DTOs, pattern matching). |
| **Spring Boot 3.5.16** (`spring-boot-starter-parent`) | Dependency management and auto-configuration. |
| `spring-boot-starter-web` | Spring MVC REST controllers, embedded Tomcat, Jackson JSON serialization. |
| `spring-boot-starter-data-jpa` | Hibernate ORM, repositories, `@EntityGraph`, JPA `Specification`, and auditing. |
| `spring-boot-starter-security` | Stateless filter chain, RBAC, CORS integration, and `BCryptPasswordEncoder`. |
| `spring-boot-starter-validation` | Jakarta Bean Validation (`@NotBlank`, `@NotNull`, `@Email`, `@Size`, `@Positive`). |
| `org.postgresql:postgresql` | PostgreSQL JDBC driver. |
| `io.jsonwebtoken:jjwt-*` (`0.13.0`) | HMAC-SHA256 JWT access and refresh token generation/verification. |
| `springdoc-openapi-starter-webmvc-ui` (`2.10.1`) | OpenAPI 3 specification (`/v3/api-docs`) and Swagger UI (`/swagger-ui/index.html`). |
| `spring-boot-starter-test` & `spring-security-test` | JUnit 5, Mockito, AssertJ, `@SpringBootTest`, and `@WebMvcTest` MockMvc tests. |

---

## 2. Layered Architecture (`com.workdesk`)

```text
Controller  ──►  Service  ──►  Repository  ──►  PostgreSQL (workdesk_db)
   (DTOs)      (Business +     (JPA / Specs /
               Auth Rules)     JPQL Counts)
```

- **Entities (`entity/`):** `Employee`, `Ticket`, `TicketCategory`, `Priority`, `TicketStatus`, `TicketStatusHistory`, `TicketAssignmentHistory`.
- **No Exposed Entities:** Controllers accept and return immutable Java `record` DTOs mapped via `EmployeeMapper`, `LookupMapper`, and `TicketMapper`.
- **Immutable Audit Trails:** Every ticket creation inserts `"Ticket created"` in `ticket_status_history`; every status change inserts a new status history row; every assignment/reassignment/unassignment inserts a row in `ticket_assignment_history`. Foreign keys use `ON DELETE RESTRICT`.
- **Centralized Error Contract:** `GlobalExceptionHandler` (`@RestControllerAdvice`) and `SecurityConfig` return a uniform `ErrorResponse` JSON (`timestamp`, `status`, `error`, `message`, `path`, `validationDetails`).

---

## 3. Environment Configuration

Required environment variables (see `src/main/resources/application.properties.example`):

| Variable | Default | Description |
|---|---|---|
| `SERVER_PORT` | `8081` | HTTP server port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/workdesk_db` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | PostgreSQL user |
| `DB_PASSWORD` | *(required)* | PostgreSQL password |
| `JWT_SECRET` | *(required, >= 32 bytes)* | HMAC-SHA256 signing secret |
| `JWT_ACCESS_EXPIRATION_MS` | `900000` (15 min) | Access token lifetime |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` (7 days) | Refresh token lifetime |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000,http://localhost:8443` | Allowed frontend origins |
| `JPA_DDL_AUTO` | `validate` (`update` in local dev) | Hibernate schema mode |

---

## 4. API Overview

Detailed payloads and sample responses are in [api-documentation.md](api-documentation.md).

| Area | Endpoints |
|---|---|
| **Auth** | `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout`, `GET /api/v1/auth/me` |
| **Employees** | `GET /api/v1/employees`, `GET /api/v1/employees/{id}`, `POST /api/v1/employees`, `PUT /api/v1/employees/{id}`, `PATCH /api/v1/employees/{id}/role`, `PATCH /api/v1/employees/{id}/status`, `DELETE /api/v1/employees/{id}` |
| **Tickets** | `POST /api/v1/tickets`, `GET /api/v1/tickets` (search/filter/sort/paginate), `GET /api/v1/tickets/{id}`, `PUT /api/v1/tickets/{id}`, `DELETE /api/v1/tickets/{id}` |
| **Status & History** | `PATCH /api/v1/tickets/{id}/status`, `GET /api/v1/tickets/{id}/history`, `GET /api/v1/ticket-statuses` |
| **Assignment** | `PATCH /api/v1/tickets/{id}/assign`, `PATCH /api/v1/tickets/{id}/unassign`, `GET /api/v1/agents/tickets`, `GET /api/v1/tickets/{id}/assignment-history` |
| **Lookups** | `GET / POST /api/v1/categories`, `PUT / DELETE /api/v1/categories/{id}`, `GET /api/v1/priorities` |
| **Dashboard** | `GET /api/v1/dashboard/summary`, `status-counts`, `priority-counts`, `category-counts` |

---

## 5. Running Tests

### Unit & MockMvc Tests (no DB required)
```powershell
Set-Location "d:\ResolveIT-fullstack\resolveit-backend"
mvn test
```
*(If running on JDK 21 in a restricted environment where Mockito cannot self-attach, pass `-DargLine="-javaagent:<path-to-byte-buddy-agent>.jar"`.)*

### Including Live PostgreSQL Integration Tests
```powershell
$env:DB_PASSWORD="your_postgres_password"
Set-Location "d:\ResolveIT-fullstack\resolveit-backend"
mvn test
```
`DatabaseConnectionTest` and `WorkdeskPostgresIntegrationTest` activate automatically when `DB_PASSWORD` is set and roll back test transactions after completion.

---

## 6. React + TypeScript Frontend Integration Guide

The live integration is implemented in `frontend/src/services/` (`api.ts`, `mappers.ts`, `authApi.ts`, `ticketsApi.ts`, `employeesApi.ts`, `referenceApi.ts`).

### API Base URL & Axios Instance (`frontend/src/services/api.ts`)
```ts
import axios from "axios";

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8081/api/v1",
  timeout: 12000,
  headers: { "Content-Type": "application/json" },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("workdesk_api_token");
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});
```

### TypeScript Request, Response & Error Contracts
```ts
export type Role = "EMPLOYEE" | "SUPPORT_AGENT" | "ADMIN";

export interface ErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  validationDetails: Record<string, string>;
}

export interface PagedResponse<T> {
  content: T[];
  currentPage: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  lastPage: boolean;
}

export interface CreateTicketRequest {
  title: string;
  description: string;
  categoryId: number;
  priorityId: number;
}

export interface TicketResponse {
  ticketId: number;
  title: string;
  description: string;
  createdBy: { employeeId: number; name: string; email: string; role: Role };
  assignedTo: { employeeId: number; name: string; email: string; role: Role } | null;
  category: { categoryId: number; categoryName: string };
  priority: { priorityId: number; priorityName: string };
  status: { statusId: number; statusName: string };
  createdAt: string;
  updatedAt: string;
}
```

### Example API Calls
```ts
// 1. Login and store JWT tokens
const { data: auth } = await api.post("/auth/login", {
  email: "employee@workdesk.com",
  password: "Employee@123",
});
localStorage.setItem("workdesk_api_token", auth.accessToken);

// 2. Create a support ticket (status is automatically set to OPEN)
const { data: created } = await api.post<TicketResponse>("/tickets", {
  title: "Laptop VPN disconnects every 10 minutes",
  description: "Corporate VPN drops repeatedly on floor 3.",
  categoryId: 3,
  priorityId: 3,
});

// 3. Retrieve paginated, filtered tickets
const { data: page } = await api.get<PagedResponse<TicketResponse>>("/tickets", {
  params: { status: "OPEN", priority: "HIGH", page: 0, size: 10, sortBy: "createdAt", sortDirection: "DESC" },
});

// 4. Assign ticket to an active SUPPORT_AGENT (ADMIN only)
await api.patch<TicketResponse>(`/tickets/${created.ticketId}/assign`, {
  agentId: 2,
  remarks: "Assigned to network specialist",
});

// 5. Update ticket status (assigned SUPPORT_AGENT or ADMIN)
await api.patch<TicketResponse>(`/tickets/${created.ticketId}/status`, {
  statusId: 2, // IN_PROGRESS
  remarks: "Work has started",
});

// 6. Dashboard summary
const { data: summary } = await api.get("/dashboard/summary");
```
