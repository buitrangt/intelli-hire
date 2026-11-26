-- Language of the interview ("en" / "vi"): the grading feedback is written in it. NULL = Vietnamese.
ALTER TABLE interview_sessions ADD COLUMN IF NOT EXISTS language VARCHAR(5);
