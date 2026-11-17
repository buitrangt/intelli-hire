-- datastore-class: aggregate reason="one AI review per resume, overwritten on each generate"
CREATE TABLE resume_reviews (
    id               VARCHAR(36)              PRIMARY KEY,
    resume_id        VARCHAR(36)              NOT NULL,
    overall_score    NUMERIC(3, 1)            NOT NULL,
    sections         JSONB                    NOT NULL,
    strengths        JSONB                    NOT NULL DEFAULT '[]',
    weaknesses       JSONB                    NOT NULL DEFAULT '[]',
    priority_actions JSONB                    NOT NULL DEFAULT '[]',
    claim_checks     JSONB                    NOT NULL DEFAULT '[]',
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by       VARCHAR(64),
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by       VARCHAR(64),
    CONSTRAINT fk_resume_reviews_resume FOREIGN KEY (resume_id) REFERENCES resumes (id),
    CONSTRAINT uq_resume_reviews_resume UNIQUE (resume_id),
    CONSTRAINT ck_resume_reviews_score CHECK (overall_score BETWEEN 0 AND 10)
);
