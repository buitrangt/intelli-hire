-- datastore-class: raw reason="self-hosted Postgres; small shared catalogue, not an event stream"
CREATE TABLE skills (
    id          VARCHAR(36)              PRIMARY KEY,
    name        VARCHAR(100)             NOT NULL,
    category    VARCHAR(50),
    type        VARCHAR(20)              NOT NULL,
    aliases     JSONB,
    is_active   BOOLEAN                  NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by  VARCHAR(64),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by  VARCHAR(64),
    CONSTRAINT ck_skills_type CHECK (type IN ('TECHNICAL', 'TOOL', 'SOFT'))
);

-- Users can add skills by name, so "unity" and "Unity" must be the same skill.
CREATE UNIQUE INDEX uq_skills_name_lower ON skills (lower(name));

-- datastore-class: raw reason="self-hosted Postgres; user-entered CRUD rows, not an event stream"
CREATE TABLE resume_skills (
    id                 VARCHAR(36)              PRIMARY KEY,
    resume_id          VARCHAR(36)              NOT NULL,
    skill_id           VARCHAR(36)              NOT NULL,
    proficiency_level  VARCHAR(20),
    years_experience   NUMERIC(4, 1),
    confidence_score   NUMERIC(3, 2),
    evidence_text      VARCHAR(500),
    is_primary         BOOLEAN                  NOT NULL DEFAULT FALSE,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by         VARCHAR(64),
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by         VARCHAR(64),
    CONSTRAINT fk_resume_skills_resume FOREIGN KEY (resume_id) REFERENCES resumes (id),
    CONSTRAINT fk_resume_skills_skill FOREIGN KEY (skill_id) REFERENCES skills (id),
    CONSTRAINT uq_resume_skills_resume_skill UNIQUE (resume_id, skill_id)
);

CREATE INDEX idx_resume_skills_skill ON resume_skills (skill_id);
