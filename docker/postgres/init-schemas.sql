-- =========================================================================
-- IntelliHire Database Initialization Script
-- Automatically executed by PostgreSQL container upon initial database creation
-- Creates separate schemas for each microservice in the intellihire database
-- =========================================================================

CREATE SCHEMA IF NOT EXISTS auth;
CREATE SCHEMA IF NOT EXISTS report;
CREATE SCHEMA IF NOT EXISTS question;
CREATE SCHEMA IF NOT EXISTS resume;
CREATE SCHEMA IF NOT EXISTS interviews;
CREATE SCHEMA IF NOT EXISTS grading;

-- The connection user (POSTGRES_USER / DB_USERNAME) owns the schemas it creates.
-- Do not assume a role named postgres exists when a custom DB_USERNAME is used.
