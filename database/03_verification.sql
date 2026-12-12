-- Read-only verification queries for the ResolveIT initial schema.
-- Run in the target database and schema; each section returns a result set.

-- 1. Confirm that each expected base table exists in the current schema.
SELECT
    expected.table_name,
    (actual.table_name IS NOT NULL) AS table_exists
FROM (
    VALUES
        ('employees'),
        ('ticket_categories'),
        ('priorities'),
        ('ticket_statuses'),
        ('tickets'),
        ('ticket_status_history')
) AS expected(table_name)
LEFT JOIN information_schema.tables AS actual
    ON actual.table_schema = current_schema()
   AND actual.table_type = 'BASE TABLE'
   AND actual.table_name = expected.table_name
ORDER BY expected.table_name;

-- 2. Show all existing lookup records.
SELECT category_id, category_name
FROM ticket_categories
ORDER BY category_id;

SELECT priority_id, priority_name
FROM priorities
ORDER BY priority_id;

SELECT status_id, status_name
FROM ticket_statuses
ORDER BY status_id;

-- Show whether each required seed value is present.
SELECT
    'ticket_categories' AS lookup_table,
    expected.category_name AS expected_value,
    (actual.category_name IS NOT NULL) AS value_is_present
FROM (
    VALUES ('HARDWARE'), ('SOFTWARE'), ('NETWORK'), ('OTHER')
) AS expected(category_name)
LEFT JOIN ticket_categories AS actual
    ON actual.category_name = expected.category_name

UNION ALL

SELECT
    'priorities' AS lookup_table,
    expected.priority_name AS expected_value,
    (actual.priority_name IS NOT NULL) AS value_is_present
FROM (
    VALUES ('LOW'), ('MEDIUM'), ('HIGH')
) AS expected(priority_name)
LEFT JOIN priorities AS actual
    ON actual.priority_name = expected.priority_name

UNION ALL

SELECT
    'ticket_statuses' AS lookup_table,
    expected.status_name AS expected_value,
    (actual.status_name IS NOT NULL) AS value_is_present
FROM (
    VALUES ('OPEN'), ('IN_PROGRESS'), ('RESOLVED'), ('CLOSED')
) AS expected(status_name)
LEFT JOIN ticket_statuses AS actual
    ON actual.status_name = expected.status_name
ORDER BY lookup_table, expected_value;

-- 3. List foreign-key constraints on the six expected tables, including the
-- schema and table referenced by each constraint.
SELECT
    source_ns.nspname AS table_schema,
    source_table.relname AS table_name,
    fk.conname AS constraint_name,
    target_ns.nspname AS referenced_schema,
    target_table.relname AS referenced_table
FROM pg_constraint AS fk
JOIN pg_class AS source_table
    ON source_table.oid = fk.conrelid
JOIN pg_namespace AS source_ns
    ON source_ns.oid = source_table.relnamespace
JOIN pg_class AS target_table
    ON target_table.oid = fk.confrelid
JOIN pg_namespace AS target_ns
    ON target_ns.oid = target_table.relnamespace
WHERE fk.contype = 'f'
  AND source_ns.nspname = current_schema()
  AND source_table.relname IN (
      'employees',
      'ticket_categories',
      'priorities',
      'ticket_statuses',
      'tickets',
      'ticket_status_history'
  )
ORDER BY source_table.relname, fk.conname;

-- 4. List indexes on tickets and ticket_status_history.
SELECT
    schemaname AS table_schema,
    tablename AS table_name,
    indexname AS index_name,
    indexdef AS index_definition
FROM pg_indexes
WHERE schemaname = current_schema()
  AND tablename IN ('tickets', 'ticket_status_history')
ORDER BY tablename, indexname;

-- 5. Confirm the required columns are present in the current schema.
SELECT
    expected.table_name,
    expected.column_name,
    (actual.column_name IS NOT NULL) AS column_exists
FROM (
    VALUES
        ('employees', 'role'),
        ('employees', 'is_active'),
        ('tickets', 'assigned_to_employee_id'),
        ('ticket_status_history', 'previous_status_id'),
        ('ticket_status_history', 'new_status_id'),
        ('ticket_status_history', 'changed_by_employee_id')
) AS expected(table_name, column_name)
LEFT JOIN information_schema.columns AS actual
    ON actual.table_schema = current_schema()
   AND actual.table_name = expected.table_name
   AND actual.column_name = expected.column_name
ORDER BY expected.table_name, expected.column_name;

-- 6. Count orphaned references. A count of zero means that check passed.
SELECT
    'tickets.requester_employee_id' AS integrity_check,
    COUNT(*) AS orphan_count
FROM tickets AS ticket
LEFT JOIN employees AS requester
    ON requester.employee_id = ticket.employee_id
WHERE requester.employee_id IS NULL

UNION ALL

SELECT
    'tickets.assigned_to_employee_id' AS integrity_check,
    COUNT(*) AS orphan_count
FROM tickets AS ticket
LEFT JOIN employees AS assignee
    ON assignee.employee_id = ticket.assigned_to_employee_id
WHERE ticket.assigned_to_employee_id IS NOT NULL
  AND assignee.employee_id IS NULL

UNION ALL

SELECT
    'ticket_status_history.ticket_id' AS integrity_check,
    COUNT(*) AS orphan_count
FROM ticket_status_history AS history
LEFT JOIN tickets AS ticket
    ON ticket.ticket_id = history.ticket_id
WHERE ticket.ticket_id IS NULL

UNION ALL

SELECT
    'ticket_status_history.changed_by_employee_id' AS integrity_check,
    COUNT(*) AS orphan_count
FROM ticket_status_history AS history
LEFT JOIN employees AS employee
    ON employee.employee_id = history.changed_by_employee_id
WHERE employee.employee_id IS NULL
ORDER BY integrity_check;

-- List the specific orphaned records, if any.
SELECT
    'tickets.requester_employee_id' AS integrity_check,
    ticket.ticket_id AS record_id,
    ticket.employee_id AS missing_reference_id
FROM tickets AS ticket
LEFT JOIN employees AS requester
    ON requester.employee_id = ticket.employee_id
WHERE requester.employee_id IS NULL

UNION ALL

SELECT
    'tickets.assigned_to_employee_id' AS integrity_check,
    ticket.ticket_id AS record_id,
    ticket.assigned_to_employee_id AS missing_reference_id
FROM tickets AS ticket
LEFT JOIN employees AS assignee
    ON assignee.employee_id = ticket.assigned_to_employee_id
WHERE ticket.assigned_to_employee_id IS NOT NULL
  AND assignee.employee_id IS NULL

UNION ALL

SELECT
    'ticket_status_history.ticket_id' AS integrity_check,
    history.history_id AS record_id,
    history.ticket_id AS missing_reference_id
FROM ticket_status_history AS history
LEFT JOIN tickets AS ticket
    ON ticket.ticket_id = history.ticket_id
WHERE ticket.ticket_id IS NULL

UNION ALL

SELECT
    'ticket_status_history.changed_by_employee_id' AS integrity_check,
    history.history_id AS record_id,
    history.changed_by_employee_id AS missing_reference_id
FROM ticket_status_history AS history
LEFT JOIN employees AS employee
    ON employee.employee_id = history.changed_by_employee_id
WHERE employee.employee_id IS NULL
ORDER BY integrity_check, record_id;