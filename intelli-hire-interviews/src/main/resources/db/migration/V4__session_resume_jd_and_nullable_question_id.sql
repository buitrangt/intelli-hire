ALTER TABLE interview_sessions
    ADD COLUMN IF NOT EXISTS resume_id      VARCHAR(36),
    ADD COLUMN IF NOT EXISTS jd_analysis_id VARCHAR(36);

-- AI-generated questions are not in the question bank, so they have no bank id.
ALTER TABLE question_logs
    ALTER COLUMN question_id DROP NOT NULL;
