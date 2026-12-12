-- Phase 13: Add ticket_assignment_history table for immutable assignment auditing.
-- Safe to run after 01_create_tables.sql.

CREATE TABLE IF NOT EXISTS ticket_assignment_history (
    assignment_history_id BIGINT GENERATED ALWAYS AS IDENTITY,
    ticket_id BIGINT NOT NULL,
    previous_agent_id BIGINT,
    new_agent_id BIGINT,
    changed_by_employee_id BIGINT NOT NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remarks TEXT,
    CONSTRAINT ticket_assignment_history_pkey PRIMARY KEY (assignment_history_id),
    CONSTRAINT ticket_assignment_history_ticket_id_fkey
        FOREIGN KEY (ticket_id)
        REFERENCES tickets (ticket_id)
        ON DELETE RESTRICT,
    CONSTRAINT ticket_assignment_history_previous_agent_id_fkey
        FOREIGN KEY (previous_agent_id)
        REFERENCES employees (employee_id)
        ON DELETE RESTRICT,
    CONSTRAINT ticket_assignment_history_new_agent_id_fkey
        FOREIGN KEY (new_agent_id)
        REFERENCES employees (employee_id)
        ON DELETE RESTRICT,
    CONSTRAINT ticket_assignment_history_changed_by_employee_id_fkey
        FOREIGN KEY (changed_by_employee_id)
        REFERENCES employees (employee_id)
        ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS ticket_assignment_history_ticket_id_idx
    ON ticket_assignment_history (ticket_id);
CREATE INDEX IF NOT EXISTS ticket_assignment_history_changed_at_idx
    ON ticket_assignment_history (changed_at);
CREATE INDEX IF NOT EXISTS ticket_assignment_history_previous_agent_id_idx
    ON ticket_assignment_history (previous_agent_id);
CREATE INDEX IF NOT EXISTS ticket_assignment_history_new_agent_id_idx
    ON ticket_assignment_history (new_agent_id);

COMMENT ON TABLE ticket_assignment_history IS
    'Immutable audit trail recording every ticket assignment, reassignment, and unassignment.';
