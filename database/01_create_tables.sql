-- Core ResolveIT ticketing schema. Lookup tables are created before their
-- dependents so every foreign key can be declared inline.

CREATE TABLE employees (
    employee_id BIGINT GENERATED ALWAYS AS IDENTITY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'EMPLOYEE',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT employees_pkey PRIMARY KEY (employee_id),
    CONSTRAINT employees_email_key UNIQUE (email),
    CONSTRAINT employees_role_check
        CHECK (role IN ('EMPLOYEE', 'SUPPORT_AGENT', 'ADMIN'))
);

CREATE TABLE ticket_categories (
    category_id BIGINT GENERATED ALWAYS AS IDENTITY,
    category_name VARCHAR(50) NOT NULL,
    CONSTRAINT ticket_categories_pkey PRIMARY KEY (category_id),
    CONSTRAINT ticket_categories_category_name_key UNIQUE (category_name)
);

CREATE TABLE priorities (
    priority_id BIGINT GENERATED ALWAYS AS IDENTITY,
    priority_name VARCHAR(20) NOT NULL,
    CONSTRAINT priorities_pkey PRIMARY KEY (priority_id),
    CONSTRAINT priorities_priority_name_key UNIQUE (priority_name)
);

CREATE TABLE ticket_statuses (
    status_id BIGINT GENERATED ALWAYS AS IDENTITY,
    status_name VARCHAR(30) NOT NULL,
    CONSTRAINT ticket_statuses_pkey PRIMARY KEY (status_id),
    CONSTRAINT ticket_statuses_status_name_key UNIQUE (status_name)
);

CREATE TABLE tickets (
    ticket_id BIGINT GENERATED ALWAYS AS IDENTITY,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    employee_id BIGINT NOT NULL,
    assigned_to_employee_id BIGINT,
    category_id BIGINT NOT NULL,
    priority_id BIGINT NOT NULL,
    status_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT tickets_pkey PRIMARY KEY (ticket_id),
    CONSTRAINT tickets_employee_id_fkey
        FOREIGN KEY (employee_id)
        REFERENCES employees (employee_id)
        ON DELETE RESTRICT,
    CONSTRAINT tickets_assigned_to_employee_id_fkey
        FOREIGN KEY (assigned_to_employee_id)
        REFERENCES employees (employee_id)
        ON DELETE RESTRICT,
    CONSTRAINT tickets_category_id_fkey
        FOREIGN KEY (category_id)
        REFERENCES ticket_categories (category_id)
        ON DELETE RESTRICT,
    CONSTRAINT tickets_priority_id_fkey
        FOREIGN KEY (priority_id)
        REFERENCES priorities (priority_id)
        ON DELETE RESTRICT,
    CONSTRAINT tickets_status_id_fkey
        FOREIGN KEY (status_id)
        REFERENCES ticket_statuses (status_id)
        ON DELETE RESTRICT
);

CREATE TABLE ticket_status_history (
    history_id BIGINT GENERATED ALWAYS AS IDENTITY,
    ticket_id BIGINT NOT NULL,
    previous_status_id BIGINT,
    new_status_id BIGINT NOT NULL,
    changed_by_employee_id BIGINT NOT NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remarks TEXT,
    CONSTRAINT ticket_status_history_pkey PRIMARY KEY (history_id),
    CONSTRAINT ticket_status_history_ticket_id_fkey
        FOREIGN KEY (ticket_id)
        REFERENCES tickets (ticket_id)
        ON DELETE RESTRICT,
    CONSTRAINT ticket_status_history_previous_status_id_fkey
        FOREIGN KEY (previous_status_id)
        REFERENCES ticket_statuses (status_id)
        ON DELETE RESTRICT,
    CONSTRAINT ticket_status_history_new_status_id_fkey
        FOREIGN KEY (new_status_id)
        REFERENCES ticket_statuses (status_id)
        ON DELETE RESTRICT,
    CONSTRAINT ticket_status_history_changed_by_employee_id_fkey
        FOREIGN KEY (changed_by_employee_id)
        REFERENCES employees (employee_id)
        ON DELETE RESTRICT,
    CONSTRAINT ticket_status_history_status_changed_check
        CHECK (previous_status_id IS NULL OR previous_status_id <> new_status_id)
);

-- Foreign-key indexes support ticket lookups by requester, assignee, and
-- classification. PostgreSQL does not automatically index referencing columns.
CREATE INDEX tickets_employee_id_idx ON tickets (employee_id);
CREATE INDEX tickets_assigned_to_employee_id_idx ON tickets (assigned_to_employee_id);
CREATE INDEX tickets_category_id_idx ON tickets (category_id);
CREATE INDEX tickets_priority_id_idx ON tickets (priority_id);
CREATE INDEX tickets_status_id_idx ON tickets (status_id);
CREATE INDEX tickets_created_at_idx ON tickets (created_at);

-- History indexes support loading a ticket's timeline and chronological audits.
CREATE INDEX ticket_status_history_ticket_id_idx ON ticket_status_history (ticket_id);
CREATE INDEX ticket_status_history_changed_at_idx ON ticket_status_history (changed_at);

COMMENT ON TABLE tickets IS
    'Each ticket records its requester, optional assigned employee, classification, priority, and current status.';
COMMENT ON COLUMN tickets.assigned_to_employee_id IS
    'Nullable until the ticket is assigned; references the employee handling the ticket.';
COMMENT ON TABLE ticket_status_history IS
    'Status transition records preserve who changed a ticket and when.';
COMMENT ON COLUMN ticket_status_history.previous_status_id IS
    'Nullable for the initial status event; otherwise must differ from the new status.';