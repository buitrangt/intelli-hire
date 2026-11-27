ALTER TABLE interview_reports
    ADD COLUMN generation_status VARCHAR(16) NOT NULL DEFAULT 'NOT_REQUESTED',
    ADD COLUMN generation_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN generation_due_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN generation_token VARCHAR(36);

UPDATE interview_reports
SET generation_status = 'COMPLETED'
WHERE NULLIF(BTRIM(summary), '') IS NOT NULL
  AND roadmap_json IS NOT NULL AND roadmap_json <> 'null'::jsonb;

CREATE INDEX idx_report_content_due ON interview_reports (generation_due_at, id)
    WHERE generation_status IN ('PENDING', 'RUNNING');
