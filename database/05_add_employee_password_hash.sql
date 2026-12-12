-- Phase 16: Add password_hash column to employees for local BCrypt JWT authentication.
-- Safe to execute multiple times.

ALTER TABLE employees
    ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255);
