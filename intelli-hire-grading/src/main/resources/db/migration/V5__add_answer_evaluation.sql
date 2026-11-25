-- Structured evaluation of one answer (headline, three sub-scores, improvements, tips, sectioned model answer) as JSON.
ALTER TABLE grading_results ADD COLUMN IF NOT EXISTS evaluation TEXT;
