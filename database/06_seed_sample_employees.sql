-- Optional local development / testing seed for pre-existing employee login accounts.
-- Credentials match the portal presets on the frontend LoginPage:
--   EMPLOYEE      : employee@workdesk.com / Employee@123
--   SUPPORT_AGENT : agent@workdesk.com    / Agent@123
--   ADMIN         : admin@workdesk.com    / Admin@123
-- Conflict handling makes this script safe to run multiple times.

BEGIN;

INSERT INTO employees (name, email, role, is_active, password_hash)
VALUES
    ('Meera Kulkarni', 'employee@workdesk.com', 'EMPLOYEE', TRUE, '$2a$10$C6Rr2KnbWrFeZ9DMZzp/7uasCiX/yxuhKySRBYSAbQ.r1t5wqR.US'),
    ('Priya Nair', 'agent@workdesk.com', 'SUPPORT_AGENT', TRUE, '$2a$10$l3tz7hqeFkE3aG47kWb8HugPbwvLk7ISqYEkYt/3.l/lMGKaQsnFC'),
    ('Aarav Sharma', 'admin@workdesk.com', 'ADMIN', TRUE, '$2a$10$uwQBrtp04vtPtqTmsY3XyOjv1ccCu6GwOnsK4gVw.KlF2uz/QnDW.')
ON CONFLICT (email) DO UPDATE
SET password_hash = COALESCE(employees.password_hash, EXCLUDED.password_hash);

COMMIT;
