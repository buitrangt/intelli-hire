CREATE TABLE resume_experiences (
    id          VARCHAR(36)              PRIMARY KEY,
    resume_id   VARCHAR(36)              NOT NULL,
    company     VARCHAR(255)             NOT NULL,
    title       VARCHAR(255)             NOT NULL,
    start_date  DATE,
    end_date    DATE,
    is_current  BOOLEAN                  NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by  VARCHAR(64),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by  VARCHAR(64),
    CONSTRAINT fk_resume_experiences_resume FOREIGN KEY (resume_id) REFERENCES resumes (id)
);

CREATE INDEX idx_resume_experiences_resume ON resume_experiences (resume_id);