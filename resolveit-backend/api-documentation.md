# ResolveIT (WORKDESK) – Backend REST API Documentation

> **Status:** Phase 19 Complete (Springdoc OpenAPI / Swagger UI configured with JWT Bearer authentication). Updated incrementally as each controller phase is implemented.

## Base Conventions

- **Base URL (Local):** `http://localhost:8080`
- **API Prefix:** `/api/v1`
- **Content-Type:** `application/json`
- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **OpenAPI Spec:** `http://localhost:8080/v3/api-docs`
- **Authentication Header:** `Authorization: Bearer <access_token>`

## Standard Error Response Format

All error responses returned by `GlobalExceptionHandler` follow this JSON contract:

```json
{
  "timestamp": "2026-12-12T18:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid ticket information",
  "path": "/api/v1/tickets",
  "validationDetails": {}
}
```

## Standard Pagination Response Format

All paginated list endpoints return:

```json
{
  "content": [],
  "currentPage": 0,
  "pageSize": 10,
  "totalElements": 25,
  "totalPages": 3,
  "lastPage": false
}
```

---

## 1. Employee Management APIs (`/api/v1/employees`)

### 1.1 List Employees (`ADMIN` only)
- **Method & Path:** `GET /api/v1/employees`
- **Query Params (optional):** `role` (`EMPLOYEE` | `SUPPORT_AGENT` | `ADMIN`), `active` (`true` | `false`)
- **Success Response:** `200 OK`

```json
[
  {
    "employeeId": 1,
    "name": "Aarav Sharma",
    "email": "aarav.sharma@workdesk.com",
    "role": "ADMIN",
    "active": true
  },
  {
    "employeeId": 2,
    "name": "Priya Nair",
    "email": "priya.nair@workdesk.com",
    "role": "SUPPORT_AGENT",
    "active": true
  }
]
```

### 1.2 Get Employee By ID (`ADMIN` or Self)
- **Method & Path:** `GET /api/v1/employees/{id}`
- **Success Response:** `200 OK`

```json
{
  "employeeId": 2,
  "name": "Priya Nair",
  "email": "priya.nair@workdesk.com",
  "role": "SUPPORT_AGENT",
  "active": true
}
```

### 1.3 Create Employee (`ADMIN` only)
- **Method & Path:** `POST /api/v1/employees`
- **Request Body:**

```json
{
  "name": "Rohan Verma",
  "email": "rohan.verma@workdesk.com",
  "role": "EMPLOYEE",
  "active": true,
  "password": "TempPassword123!"
}
```

- **Success Response:** `201 Created`

```json
{
  "employeeId": 3,
  "name": "Rohan Verma",
  "email": "rohan.verma@workdesk.com",
  "role": "EMPLOYEE",
  "active": true
}
```

### 1.4 Update Employee (`ADMIN` only)
- **Method & Path:** `PUT /api/v1/employees/{id}`
- **Request Body:**

```json
{
  "name": "Rohan Verma",
  "email": "rohan.verma@workdesk.com",
  "role": "SUPPORT_AGENT",
  "active": true
}
```

- **Success Response:** `200 OK`

```json
{
  "employeeId": 3,
  "name": "Rohan Verma",
  "email": "rohan.verma@workdesk.com",
  "role": "SUPPORT_AGENT",
  "active": true
}
```

### 1.5 Update Employee Role (`ADMIN` only)
- **Method & Path:** `PATCH /api/v1/employees/{id}/role`
- **Request Body:**

```json
{
  "role": "SUPPORT_AGENT"
}
```

- **Success Response:** `200 OK`

```json
{
  "employeeId": 3,
  "name": "Rohan Verma",
  "email": "rohan.verma@workdesk.com",
  "role": "SUPPORT_AGENT",
  "active": true
}
```

### 1.6 Activate / Deactivate Employee (`ADMIN` only)
- **Method & Path:** `PATCH /api/v1/employees/{id}/status`
- **Request Body:**

```json
{
  "active": false
}
```

- **Success Response:** `200 OK`

```json
{
  "employeeId": 3,
  "name": "Rohan Verma",
  "email": "rohan.verma@workdesk.com",
  "role": "SUPPORT_AGENT",
  "active": false
}
```

### 1.7 Delete Employee (`ADMIN` only; blocked with `409 Conflict` if historical references exist)
- **Method & Path:** `DELETE /api/v1/employees/{id}`
- **Success Response:** `204 No Content`
- **Conflict Response (`409 Conflict`):**

```json
{
  "timestamp": "2026-12-12T19:08:00",
  "status": 409,
  "error": "Conflict",
  "message": "Employee cannot be deleted because historical ticket or audit records reference this employee. Deactivate the employee instead.",
  "path": "/api/v1/employees/3",
  "validationDetails": {}
}
```

---

## 2. Ticket Creation & Retrieval APIs (`/api/v1/tickets`)

### 2.1 Create Ticket (`EMPLOYEE`, `SUPPORT_AGENT`, `ADMIN`)
- **Method & Path:** `POST /api/v1/tickets`
- **Notes:** Creator identity (`createdBy`) is derived strictly from the authenticated employee principal. Initial status is set automatically to `OPEN`, and an initial `ticket_status_history` entry with remarks `"Ticket created"` is persisted in the same transaction.
- **Request Body:**

```json
{
  "title": "Laptop VPN disconnects every 10 minutes",
  "description": "Corporate VPN drops repeatedly when switching between Wi-Fi access points on floor 3.",
  "categoryId": 3,
  "priorityId": 3
}
```

- **Success Response:** `201 Created`

```json
{
  "ticketId": 101,
  "title": "Laptop VPN disconnects every 10 minutes",
  "description": "Corporate VPN drops repeatedly when switching between Wi-Fi access points on floor 3.",
  "createdBy": {
    "employeeId": 4,
    "name": "Meera Kulkarni",
    "email": "meera.kulkarni@workdesk.com",
    "role": "EMPLOYEE"
  },
  "assignedTo": null,
  "category": {
    "categoryId": 3,
    "categoryName": "NETWORK"
  },
  "priority": {
    "priorityId": 3,
    "priorityName": "HIGH"
  },
  "status": {
    "statusId": 1,
    "statusName": "OPEN"
  },
  "createdAt": "2026-12-12T16:00:00",
  "updatedAt": "2026-12-12T16:00:00"
}
```

### 2.2 List, Search & Filter Tickets (Role-Scoped & Paginated)
- **Method & Path:** `GET /api/v1/tickets`
- **Query Params (optional):**
  - `search`: case-insensitive substring match against `title` or `description`
  - `status`: status name (e.g., `OPEN`) or numeric `statusId`
  - `priority`: priority name (e.g., `HIGH`) or numeric `priorityId`
  - `category`: category name (e.g., `NETWORK`) or numeric `categoryId`
  - `employeeId`: filter by creator `employeeId`
  - `assignedTo`: filter by assigned agent `employeeId`
  - `fromDate` / `toDate`: ISO-8601 date (`YYYY-MM-DD`) or date-time (`YYYY-MM-DDTHH:mm:ss`) filtering `createdAt`
  - `sortBy`: `ticketId` | `title` | `createdAt` (default) | `updatedAt` | `status` | `priority` | `category`
  - `sortDirection`: `ASC` | `DESC` (default)
  - `page` (default `0`), `size` (default `10`, clamped to `1..100`)
- **Example:** `GET /api/v1/tickets?status=OPEN&priority=HIGH&page=0&size=10&sortBy=createdAt&sortDirection=DESC`
- **Role Scoping:**
  - `EMPLOYEE`: only tickets created by the authenticated employee.
  - `SUPPORT_AGENT`: tickets assigned to the authenticated agent or created by them.
  - `ADMIN`: all tickets.
- **Success Response:** `200 OK`

```json
{
  "content": [
    {
      "ticketId": 101,
      "title": "Laptop VPN disconnects every 10 minutes",
      "description": "Corporate VPN drops repeatedly when switching between Wi-Fi access points on floor 3.",
      "createdBy": {
        "employeeId": 4,
        "name": "Meera Kulkarni",
        "email": "meera.kulkarni@workdesk.com",
        "role": "EMPLOYEE"
      },
      "assignedTo": null,
      "category": {
        "categoryId": 3,
        "categoryName": "NETWORK"
      },
      "priority": {
        "priorityId": 3,
        "priorityName": "HIGH"
      },
      "status": {
        "statusId": 1,
        "statusName": "OPEN"
      },
      "createdAt": "2026-12-12T16:00:00",
      "updatedAt": "2026-12-12T16:00:00"
    }
  ],
  "currentPage": 0,
  "pageSize": 10,
  "totalElements": 1,
  "totalPages": 1,
  "lastPage": true
}
```

### 2.3 Get Ticket By ID (Role-Scoped)
- **Method & Path:** `GET /api/v1/tickets/{id}`
- **Access Rules:** `ADMIN` can view any ticket; `SUPPORT_AGENT` can view assigned or self-created tickets; `EMPLOYEE` can view only self-created tickets (`403 Forbidden` otherwise).
- **Success Response:** `200 OK`

### 2.4 Update Ticket (Policy-Enforced)
- **Method & Path:** `PUT /api/v1/tickets/{id}`
- **Access & Policy Rules:**
  - `ADMIN`: can update any non-`CLOSED` ticket (`400 Bad Request` if `CLOSED`).
  - `EMPLOYEE` / `SUPPORT_AGENT`: can update only their own created ticket while status is `OPEN` (`403 Forbidden` if not creator; `400 Bad Request` if status is no longer `OPEN`).
- **Request Body:**

```json
{
  "title": "Laptop VPN disconnects every 5 minutes",
  "description": "Updated diagnostics: occurs on both Wi-Fi and docked Ethernet.",
  "categoryId": 3,
  "priorityId": 3
}
```

- **Success Response:** `200 OK` (returns updated `TicketResponse`)

### 2.5 Delete Ticket (`ADMIN` only; blocked with `409 Conflict` if history exists)
- **Method & Path:** `DELETE /api/v1/tickets/{id}`
- **Policy:** `ON DELETE RESTRICT` protects immutable `ticket_status_history` audit trails; tickets with status history cannot be physically deleted (`409 Conflict`). Close the ticket instead.
- **Success Response:** `204 No Content`

---

## 3. Ticket Status & History APIs

### 3.1 Update Ticket Status (`SUPPORT_AGENT` assigned or `ADMIN`)
- **Method & Path:** `PATCH /api/v1/tickets/{id}/status`
- **Transition Rules:**
  - Standard transitions (`ADMIN` or assigned `SUPPORT_AGENT`): `OPEN` → `IN_PROGRESS` → `RESOLVED` → `CLOSED`
  - Admin reopening (`ADMIN` only): `RESOLVED` / `CLOSED` → `OPEN` or `IN_PROGRESS`
  - Rejects same-status updates and invalid workflow jumps; updates `tickets.status_id`, `tickets.updated_at`, and appends a new immutable `ticket_status_history` record in one transaction.
- **Request Body:**

```json
{
  "statusId": 2,
  "remarks": "Work has started"
}
```

- **Success Response:** `200 OK` (returns updated `TicketResponse`)

### 3.2 Get Ticket Status History (Role-Scoped)
- **Method & Path:** `GET /api/v1/tickets/{id}/history`
- **Success Response:** `200 OK`

```json
[
  {
    "historyId": 1,
    "ticketId": 101,
    "previousStatus": null,
    "newStatus": {
      "statusId": 1,
      "statusName": "OPEN"
    },
    "changedBy": {
      "employeeId": 4,
      "name": "Meera Kulkarni",
      "email": "meera.kulkarni@workdesk.com",
      "role": "EMPLOYEE"
    },
    "changedAt": "2026-12-12T16:00:00",
    "remarks": "Ticket created"
  },
  {
    "historyId": 2,
    "ticketId": 101,
    "previousStatus": {
      "statusId": 1,
      "statusName": "OPEN"
    },
    "newStatus": {
      "statusId": 2,
      "statusName": "IN_PROGRESS"
    },
    "changedBy": {
      "employeeId": 2,
      "name": "Priya Nair",
      "email": "priya.nair@workdesk.com",
      "role": "SUPPORT_AGENT"
    },
    "changedAt": "2026-12-12T16:15:00",
    "remarks": "Work has started"
  }
]
```

### 3.3 List Ticket Statuses (Authenticated Users)
- **Method & Path:** `GET /api/v1/ticket-statuses`
- **Success Response:** `200 OK`

```json
[
  { "statusId": 1, "statusName": "OPEN" },
  { "statusId": 2, "statusName": "IN_PROGRESS" },
  { "statusId": 3, "statusName": "RESOLVED" },
  { "statusId": 4, "statusName": "CLOSED" }
]
```

---

## 4. Ticket Assignment & History APIs

### 4.1 Assign / Reassign Ticket (`ADMIN` only)
- **Method & Path:** `PATCH /api/v1/tickets/{id}/assign`
- **Rules:** Target employee must exist, have `SUPPORT_AGENT` role, and be active. Rejects `CLOSED` tickets and redundant same-agent assignments. Updates `tickets.assigned_to_employee_id` and appends an immutable `ticket_assignment_history` record in one transaction.
- **Request Body:**

```json
{
  "agentId": 2,
  "remarks": "Assigned to network specialist"
}
```

- **Success Response:** `200 OK` (returns updated `TicketResponse`)

### 4.2 Unassign Ticket (`ADMIN` only)
- **Method & Path:** `PATCH /api/v1/tickets/{id}/unassign`
- **Request Body (optional):**

```json
{
  "remarks": "Rebalancing agent workload"
}
```

- **Success Response:** `200 OK` (returns updated `TicketResponse` with `assignedTo: null`)

### 4.3 Get Agent Assigned Queue (`SUPPORT_AGENT` or `ADMIN`)
- **Method & Path:** `GET /api/v1/agents/tickets`
- **Query Params (optional):** `page` (default `0`), `size` (default `10`, clamped to `1..100`)
- **Success Response:** `200 OK` (returns `PagedResponse<TicketResponse>` of tickets assigned to the authenticated user)

### 4.4 Get Ticket Assignment History (Role-Scoped)
- **Method & Path:** `GET /api/v1/tickets/{id}/assignment-history`
- **Success Response:** `200 OK`

```json
[
  {
    "assignmentHistoryId": 1,
    "ticketId": 101,
    "previousAgent": null,
    "newAgent": {
      "employeeId": 2,
      "name": "Priya Nair",
      "email": "priya.nair@workdesk.com",
      "role": "SUPPORT_AGENT"
    },
    "changedBy": {
      "employeeId": 1,
      "name": "Aarav Sharma",
      "email": "aarav.sharma@workdesk.com",
      "role": "ADMIN"
    },
    "changedAt": "2026-12-12T16:10:00",
    "remarks": "Assigned to network specialist"
  }
]
```

---

## 5. Lookup Management APIs (`/api/v1/categories`, `/api/v1/priorities`)

### 5.1 List Categories (Authenticated Users)
- **Method & Path:** `GET /api/v1/categories`
- **Success Response:** `200 OK`

### 5.2 Create Category (`ADMIN` only)
- **Method & Path:** `POST /api/v1/categories`
- **Request Body:** `{ "categoryName": "SECURITY" }`
- **Success Response:** `201 Created` (`409 Conflict` if duplicate)

### 5.3 Update Category (`ADMIN` only)
- **Method & Path:** `PUT /api/v1/categories/{id}`
- **Request Body:** `{ "categoryName": "IT_SECURITY" }`
- **Success Response:** `200 OK`

### 5.4 Delete Category (`ADMIN` only; blocked with `409 Conflict` if referenced by tickets)
- **Method & Path:** `DELETE /api/v1/categories/{id}`
- **Success Response:** `204 No Content`

### 5.5 List Priorities (Authenticated Users)
- **Method & Path:** `GET /api/v1/priorities`
- **Success Response:** `200 OK`

---

## 6. Dashboard Analytics APIs (`/api/v1/dashboard`)

All dashboard endpoints execute PostgreSQL `COUNT` and `GROUP BY` aggregations scoped to the authenticated user's role (`ADMIN`: global, `SUPPORT_AGENT`: assigned queue, `EMPLOYEE`: own created tickets).

### 6.1 Dashboard Summary
- **Method & Path:** `GET /api/v1/dashboard/summary`
- **Success Response:** `200 OK`

```json
{
  "totalTickets": 25,
  "openTickets": 8,
  "inProgressTickets": 6,
  "resolvedTickets": 7,
  "closedTickets": 4,
  "highPriorityTickets": 5,
  "assignedToMeTickets": 3
}
```

### 6.2 Status Counts
- **Method & Path:** `GET /api/v1/dashboard/status-counts`
- **Success Response:** `200 OK`

```json
[
  { "label": "OPEN", "count": 8 },
  { "label": "IN_PROGRESS", "count": 6 },
  { "label": "RESOLVED", "count": 7 },
  { "label": "CLOSED", "count": 4 }
]
```

### 6.3 Priority Counts
- **Method & Path:** `GET /api/v1/dashboard/priority-counts`
- **Success Response:** `200 OK`

### 6.4 Category Counts
- **Method & Path:** `GET /api/v1/dashboard/category-counts`
- **Success Response:** `200 OK`

---

## 7. Authentication & Security APIs (`/api/v1/auth`)

### 7.1 Login (Public)
- **Method & Path:** `POST /api/v1/auth/login`
- **Request Body:**

```json
{
  "email": "aarav.sharma@workdesk.com",
  "password": "Password123!"
}
```

- **Success Response:** `200 OK`

```json
{
  "accessToken": "<jwt-access-token>",
  "refreshToken": "<jwt-refresh-token>",
  "tokenType": "Bearer",
  "expiresInMs": 900000,
  "employee": {
    "employeeId": 1,
    "name": "Aarav Sharma",
    "email": "aarav.sharma@workdesk.com",
    "role": "ADMIN",
    "active": true
  }
}
```

### 7.2 Refresh Token (Public; rotates refresh token)
- **Method & Path:** `POST /api/v1/auth/refresh`
- **Request Body:**

```json
{
  "refreshToken": "<jwt-refresh-token>"
}
```

- **Success Response:** `200 OK` (returns a new `AuthResponse` and revokes the previous refresh token)

### 7.3 Logout (Authenticated)
- **Method & Path:** `POST /api/v1/auth/logout`
- **Headers:** `Authorization: Bearer <access_token>`
- **Request Body (optional):** `{ "refreshToken": "<jwt-refresh-token>" }`
- **Success Response:** `204 No Content` (revokes supplied access and refresh tokens)

### 7.4 Current Employee Profile (Authenticated)
- **Method & Path:** `GET /api/v1/auth/me`
- **Headers:** `Authorization: Bearer <access_token>`
- **Success Response:** `200 OK` (returns `EmployeeResponse`)

---

All core REST endpoint groups are now documented and exposed via Swagger UI at `/swagger-ui/index.html` and `/v3/api-docs`.