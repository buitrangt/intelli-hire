-- datastore-class: raw reason="self-hosted Postgres; one profile row per resume, rebuilt on each parse"
CREATE TABLE resume_skill_profiles (
    id               VARCHAR(36)              PRIMARY KEY,
    resume_id        VARCHAR(36)              NOT NULL,
    top_skills       JSONB                    NOT NULL DEFAULT '[]',
    years_estimated  NUMERIC(4, 1)            NOT NULL DEFAULT 0,
    seniority        VARCHAR(20)              NOT NULL,
    summary          TEXT,
    signals          JSONB                    NOT NULL DEFAULT '{}',
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by       VARCHAR(64),
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by       VARCHAR(64),
    CONSTRAINT fk_resume_skill_profiles_resume FOREIGN KEY (resume_id) REFERENCES resumes (id),
    CONSTRAINT uq_resume_skill_profiles_resume UNIQUE (resume_id),
    CONSTRAINT ck_resume_skill_profiles_seniority CHECK (seniority IN ('JUNIOR', 'MID', 'SENIOR', 'LEAD', 'PRINCIPAL')),
    CONSTRAINT ck_resume_skill_profiles_years CHECK (years_estimated >= 0)
);
