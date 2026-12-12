-- Seed the lookup values required to classify and track support tickets.
-- Conflict handling makes this script safe to execute more than once.

BEGIN;

INSERT INTO ticket_categories (category_name)
VALUES
    ('HARDWARE'),
    ('SOFTWARE'),
    ('NETWORK'),
    ('OTHER')
ON CONFLICT (category_name) DO NOTHING;

INSERT INTO priorities (priority_name)
VALUES
    ('LOW'),
    ('MEDIUM'),
    ('HIGH')
ON CONFLICT (priority_name) DO NOTHING;

INSERT INTO ticket_statuses (status_name)
VALUES
    ('OPEN'),
    ('IN_PROGRESS'),
    ('RESOLVED'),
    ('CLOSED')
ON CONFLICT (status_name) DO NOTHING;

COMMIT;