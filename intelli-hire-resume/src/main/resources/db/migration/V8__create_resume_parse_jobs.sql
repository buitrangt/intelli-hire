-- datastore-class: raw reason="self-hosted Postgres; one status row per resume, reset on each parse"
CREATE TABLE resume_parse_jobs (
    id             VARCHAR(36)              PRIMARY KEY,
    resume_id      VARCHAR(36)              NOT NULL,
    status         VARCHAR(20)              NOT NULL,
    job_type       VARCHAR(20)              NOT NULL,
    progress       INTEGER                  NOT NULL DEFAULT 0,
    retry_count    INTEGER                  NOT NULL DEFAULT 0,
    error_message  VARCHAR(1000),
    started_at     TIMESTAMP WITH TIME ZONE,
    finished_at    TIMESTAMP WITH TIME ZONE,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by     VARCHAR(64),
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by     VARCHAR(64),
    CONSTRAINT fk_resume_parse_jobs_resume FOREIGN KEY (resume_id) REFERENCES resumes (id),
    CONSTRAINT uq_resume_parse_jobs_resume UNIQUE (resume_id),
    CONSTRAINT ck_resume_parse_jobs_status CHECK (status IN ('QUEUED', 'RUNNING', 'SUCCEEDED', 'FAILED', 'CANCELED')),
    CONSTRAINT ck_resume_parse_jobs_progress CHECK (progress BETWEEN 0 AND 100)
);

-- The recovery sweep looks for QUEUED/RUNNING jobs that have been stuck for a while.
CREATE INDEX idx_resume_parse_jobs_status ON resume_parse_jobs (status);
