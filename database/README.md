# ResolveIT PostgreSQL Database

This directory contains the initial PostgreSQL schema, lookup seed data, and verification script for ResolveIT-fullstack, an IT support ticket management system.

## Database Overview

The database contains six tables:

- **`employees`** stores users who create tickets or handle support work. It includes their name, email, role, and active status.
- **`ticket_categories`** stores categories used to classify tickets, such as hardware or software.
- **`priorities`** stores ticket priority values.
- **`ticket_statuses`** stores the allowed ticket status values.
- **`tickets`** stores support requests, including the requester, optional assignee, category, priority, and current status.
- **`ticket_status_history`** stores every status change, including the previous status, new status, employee who made the change, time, and optional remarks.

## Prerequisites

Before initializing the database, ensure that:

- PostgreSQL is installed and running.
- A PostgreSQL database has been created for ResolveIT.
- A PostgreSQL client such as `psql` or pgAdmin is available.

Each developer may use a separate local database name. The scripts do not assume or create a specific database name.

## Initialization Order

Run the SQL files in this order:

1. `01_create_tables.sql` creates the six tables, constraints, and indexes.
2. `02_seed_data.sql` inserts the initial ticket categories, priorities, and statuses.
3. `03_verification.sql` checks the setup and reports missing data or integrity problems.

The seed and verification scripts require the schema created by the first script.

## Running the Scripts

The database must already exist before running these scripts. From this `database` directory, run:

```bash
psql -U postgres -d your_database_name -f 01_create_tables.sql
psql -U postgres -d your_database_name -f 02_seed_data.sql
psql -U postgres -d your_database_name -f 03_verification.sql
```

Replace `your_database_name` with the name of your local ResolveIT database and use the PostgreSQL credentials configured for your local environment.

When using `psql` from another directory, provide the correct path to each SQL file.

## Important Design Decisions

- Employee records are pre-existing and are not created by the seed script.
- Employees may have the `EMPLOYEE`, `SUPPORT_AGENT`, or `ADMIN` role.
- The `is_active` column allows employees to be deactivated without deleting their records.
- Every ticket has a requester and may have an optional assigned employee.
- New tickets begin with the `OPEN` status.
- The current status is stored in `tickets`, while `ticket_status_history` records the complete status transition history.
- Ticket creation and initial history insertion must use a database transaction so both operations complete together.
- Status updates and history insertion must use a transaction to keep the current status and history consistent.
- Foreign keys use `ON DELETE RESTRICT`, preventing referenced lookup or employee records from being deleted while still in use.
- The backend must validate employee assignment permissions and maintain consistency between the current status in `tickets` and transitions in `ticket_status_history`.

## Database Collaboration

Every developer should initialize an independent local PostgreSQL database using these committed scripts. Do not rely on shared local database state.

If a database schema change is needed, communicate it to the team and commit the schema update to Git. Team members should apply updated initialization or migration scripts consistently.

## Scope Limitations

The initial schema does not include authentication or password storage, ticket comments, attachments, notifications, SLA rules, or full assignment history.