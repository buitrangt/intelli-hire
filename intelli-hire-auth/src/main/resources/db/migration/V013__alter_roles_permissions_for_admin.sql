-- V013: Align roles/permissions schema with admin role & permission APIs
ALTER TABLE roles
    ADD COLUMN IF NOT EXISTS description VARCHAR(255);

ALTER TABLE permissions
    ADD COLUMN IF NOT EXISTS description VARCHAR(500);

ALTER TABLE permissions
    ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE permissions
    ALTER COLUMN name TYPE VARCHAR(200);
