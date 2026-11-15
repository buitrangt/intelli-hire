-- INTERN: no job yet (only projects or internships). practice_months: time on personal projects (shown, not used
-- for the level). code_level: AI judgement of the linked GitHub code (depth and variety, not quantity).
ALTER TABLE resume_skill_profiles
    DROP CONSTRAINT ck_resume_skill_profiles_seniority,
    ADD CONSTRAINT ck_resume_skill_profiles_seniority
        CHECK (seniority IN ('INTERN', 'JUNIOR', 'MID', 'SENIOR', 'LEAD', 'PRINCIPAL')),
    ADD COLUMN practice_months   INTEGER     NOT NULL DEFAULT 0,
    ADD COLUMN code_level        VARCHAR(20),
    ADD COLUMN code_level_reason TEXT,
    ADD CONSTRAINT ck_resume_skill_profiles_practice CHECK (practice_months >= 0),
    ADD CONSTRAINT ck_resume_skill_profiles_code_level
        CHECK (code_level IS NULL OR code_level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED'));
