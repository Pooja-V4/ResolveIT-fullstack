# ResolveIT (WORKDESK) – Backend REST API Documentation

> **Status:** Phase 9 Complete (Employee Management APIs added). Updated incrementally as each controller phase is implemented.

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

## Upcoming Endpoint Groups

- **Tickets & Categories/Priorities** — Phases 10, 11, 14
- **Ticket Status & History** — Phase 12
- **Ticket Assignment & History** — Phase 13
- **Dashboard Analytics** — Phase 15
- **Authentication (`/api/v1/auth/*`)** — Phase 16