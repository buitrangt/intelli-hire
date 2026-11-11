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

-- Grant permissions to public/postgres
GRANT ALL ON SCHEMA auth TO postgres;
GRANT ALL ON SCHEMA report TO postgres;
GRANT ALL ON SCHEMA question TO postgres;
GRANT ALL ON SCHEMA resume TO postgres;
GRANT ALL ON SCHEMA interviews TO postgres;
GRANT ALL ON SCHEMA grading TO postgres;
