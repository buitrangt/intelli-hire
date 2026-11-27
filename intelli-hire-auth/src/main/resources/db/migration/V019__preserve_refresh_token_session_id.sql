ALTER TABLE refresh_tokens ADD COLUMN session_id BIGINT;

CREATE INDEX idx_refresh_tokens_active_session
    ON refresh_tokens (account_id, (COALESCE(session_id, id)))
    WHERE revoked_at IS NULL;
