-- datastore-class: raw reason="self-hosted Postgres; one row per job description a user pastes or uploads"
CREATE TABLE job_descriptions (
    id                 VARCHAR(36)              PRIMARY KEY,
    user_id            VARCHAR(64)              NOT NULL,
    title              VARCHAR(255)             NOT NULL,
    company_name       VARCHAR(255),
    source_type        VARCHAR(10)              NOT NULL,
    raw_text           TEXT                     NOT NULL,
    text_truncated     BOOLEAN                  NOT NULL DEFAULT FALSE,
    file_type          VARCHAR(10),
    original_name      VARCHAR(255),
    object_bucket      VARCHAR(100),
    object_key         TEXT,
    status             VARCHAR(20)              NOT NULL,
    requirements       JSONB,
    error_message      VARCHAR(1000),
    parse_started_at   TIMESTAMP WITH TIME ZONE,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by         VARCHAR(64),
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by         VARCHAR(64),
    CONSTRAINT ck_job_descriptions_source CHECK (source_type IN ('TEXT', 'FILE')),
    CONSTRAINT ck_job_descriptions_file_type CHECK (file_type IS NULL OR file_type IN ('PDF', 'DOCX')),
    CONSTRAINT ck_job_descriptions_status CHECK (status IN ('UPLOADED', 'PARSING', 'PARSED', 'FAILED', 'DELETED'))
);

CREATE INDEX idx_job_descriptions_user ON job_descriptions (user_id, created_at DESC);
-- The recovery sweep looks for UPLOADED/PARSING rows that have been stuck for a while.
CREATE INDEX idx_job_descriptions_status ON job_descriptions (status);
