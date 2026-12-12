# ResolveIT (WORKDESK) – Full-Stack Support Ticket Management System

**WORKDESK** is an enterprise-style employee support ticket management system built with **Java 21**, **Spring Boot 3.5.16**, **PostgreSQL**, and a **React + TypeScript + Vite** frontend.

---

## Repository Structure

```text
ResolveIT-fullstack/
├── database/                    # PostgreSQL DDL, seed, and verification SQL scripts
│   ├── 01_create_tables.sql
│   ├── 02_seed_data.sql
│   ├── 03_verification.sql
│   ├── 04_add_assignment_history.sql
│   ├── 05_add_employee_password_hash.sql
│   └── 06_seed_sample_employees.sql
├── resolveit-backend/           # Spring Boot 3.5.16 REST API + tests + Postman collection
│   ├── pom.xml
│   ├── README.md                # Backend & React/TypeScript integration guide
│   ├── api-documentation.md     # Full REST API request/response reference
│   ├── WORKDESK.postman_collection.json
│   └── WORKDESK.postman_environment.json
└── frontend/                    # React 19 + TypeScript + Axios + Vite web application
    ├── .env.example
    └── src/
```

---

## User Roles & Capabilities

| Role | Capabilities |
|---|---|
| **`EMPLOYEE`** | Sign in, view own profile, create support tickets (`OPEN`), edit own `OPEN` tickets, search/filter/paginate own tickets, view ticket status & assignment history, view personal dashboard metrics. |
| **`SUPPORT_AGENT`** | View assigned ticket queue (`/api/v1/agents/tickets` and `/api/v1/tickets`), transition assigned ticket statuses (`OPEN` → `IN_PROGRESS` → `RESOLVED` → `CLOSED`), view history, monitor assigned workload metrics. |
| **`ADMIN`** | View all tickets, assign/reassign/unassign tickets to active `SUPPORT_AGENT`s, reopen `RESOLVED`/`CLOSED` tickets, manage employees/roles/activation status, manage categories, view global dashboard analytics and audit trails. |

---

## Quick Start (Full Stack)

### 1. Initialize PostgreSQL (`workdesk_db`)
Create a database named `workdesk_db`, then run the SQL scripts in order:

```powershell
Set-Location "d:\ResolveIT-fullstack\database"
psql -U postgres -d workdesk_db -f 01_create_tables.sql
psql -U postgres -d workdesk_db -f 02_seed_data.sql
psql -U postgres -d workdesk_db -f 04_add_assignment_history.sql
psql -U postgres -d workdesk_db -f 05_add_employee_password_hash.sql
psql -U postgres -d workdesk_db -f 06_seed_sample_employees.sql
psql -U postgres -d workdesk_db -f 03_verification.sql
```

### 2. Configure & Run Backend (`http://localhost:8081`)
Copy `resolveit-backend/src/main/resources/application.properties.example` to `application.properties` (if not already present) and supply secrets via environment variables:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/workdesk_db"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_postgres_password"
$env:JWT_SECRET="workdesk-local-dev-jwt-secret-key-minimum-32-bytes"

Set-Location "d:\ResolveIT-fullstack\resolveit-backend"
mvn spring-boot:run
```

- **Swagger UI:** `http://localhost:8081/swagger-ui/index.html`
- **OpenAPI JSON:** `http://localhost:8081/v3/api-docs`

### 3. Configure & Run Frontend (`http://localhost:8443`)
```powershell
Set-Location "d:\ResolveIT-fullstack\frontend"
Copy-Item .env.example .env   # Uses VITE_APP_MODE=API and http://localhost:8081/api/v1
npm install
npm run dev
```

Open **`http://localhost:8443`** and sign in with any seeded account from `06_seed_sample_employees.sql`:
- **Employee:** `employee@workdesk.com` / `Employee@123`
- **Support Agent:** `agent@workdesk.com` / `Agent@123`
- **Administrator:** `admin@workdesk.com` / `Admin@123`

---

## Documentation & Tooling
- **Backend & React Integration Guide:** [resolveit-backend/README.md](resolveit-backend/README.md)
- **REST API Contracts:** [resolveit-backend/api-documentation.md](resolveit-backend/api-documentation.md)
- **Postman Collection:** [resolveit-backend/WORKDESK.postman_collection.json](resolveit-backend/WORKDESK.postman_collection.json) & [resolveit-backend/WORKDESK.postman_environment.json](resolveit-backend/WORKDESK.postman_environment.json)
