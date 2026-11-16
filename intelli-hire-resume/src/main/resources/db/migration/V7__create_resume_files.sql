CREATE TABLE resume_files (
    id               VARCHAR(36)              PRIMARY KEY,
    resume_id        VARCHAR(36)              NOT NULL,
    original_name    VARCHAR(255)             NOT NULL,
    file_type        VARCHAR(10)              NOT NULL,
    file_size_bytes  BIGINT                   NOT NULL,
    object_bucket    VARCHAR(100)             NOT NULL,
    object_key       TEXT                     NOT NULL,
    object_etag      VARCHAR(100),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by       VARCHAR(64),
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by       VARCHAR(64),
    CONSTRAINT fk_resume_files_resume FOREIGN KEY (resume_id) REFERENCES resumes (id),
    CONSTRAINT uq_resume_files_resume UNIQUE (resume_id),
    CONSTRAINT ck_resume_files_type CHECK (file_type IN ('PDF', 'DOCX'))
);