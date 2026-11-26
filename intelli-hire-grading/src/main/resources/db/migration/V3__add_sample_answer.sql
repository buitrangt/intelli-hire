-- Short model answer produced by the LLM next to the score and feedback.
ALTER TABLE grading_results ADD COLUMN IF NOT EXISTS sample_answer TEXT;
