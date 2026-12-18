-- datastore-class: aggregate reason="one AI analysis result per (JD, CV) run; reduced from the two texts"
CREATE TABLE jd_analyses (
    id                  VARCHAR(36)              PRIMARY KEY,
    user_id             VARCHAR(64)              NOT NULL,
    job_description_id  VARCHAR(36)              NOT NULL,
    resume_id           VARCHAR(36)              NOT NULL,
    status              VARCHAR(20)              NOT NULL,
    match_score         NUMERIC(4, 1),
    matched_skills      JSONB                    NOT NULL DEFAULT '[]',
    missing_skills      JSONB                    NOT NULL DEFAULT '[]',
    weak_skills         JSONB                    NOT NULL DEFAULT '[]',
    practice_plan       JSONB                    NOT NULL DEFAULT '[]',
    summary             TEXT,
    ai_model            VARCHAR(100),
    error_message       VARCHAR(1000),
    started_at          TIMESTAMP WITH TIME ZONE,
    finished_at         TIMESTAMP WITH TIME ZONE,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by          VARCHAR(64),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by          VARCHAR(64),
    CONSTRAINT fk_jd_analyses_jd FOREIGN KEY (job_description_id) REFERENCES job_descriptions (id),
    CONSTRAINT fk_jd_analyses_resume FOREIGN KEY (resume_id) REFERENCES resumes (id),
    CONSTRAINT ck_jd_analyses_status CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED')),
    CONSTRAINT ck_jd_analyses_score CHECK (match_score IS NULL OR match_score BETWEEN 0 AND 100)
);

-- No UNIQUE(job_description_id, resume_id): a CV can be analysed again after it changes; lists show the newest.
CREATE INDEX idx_jd_analyses_jd ON jd_analyses (job_description_id, created_at DESC);
CREATE INDEX idx_jd_analyses_status ON jd_analyses (status);
