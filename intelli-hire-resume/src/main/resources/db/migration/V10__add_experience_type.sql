-- Personal / school projects were stored as jobs and counted in years of experience.
-- Existing rows keep WORK; a reparse classifies them again.
ALTER TABLE resume_experiences
    ADD COLUMN experience_type VARCHAR(20) NOT NULL DEFAULT 'WORK',
    ADD CONSTRAINT ck_resume_experiences_type CHECK (experience_type IN ('WORK', 'INTERNSHIP', 'PERSONAL_PROJECT'));
