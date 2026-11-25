-- A session graded answer by answer while the interview is still running (instead of in one batch at the end).
ALTER TABLE grading_sessions ADD COLUMN IF NOT EXISTS incremental BOOLEAN NOT NULL DEFAULT FALSE;
