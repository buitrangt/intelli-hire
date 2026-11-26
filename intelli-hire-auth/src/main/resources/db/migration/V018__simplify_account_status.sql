UPDATE accounts
SET status = 'LOCKED',
    locked_at = COALESCE(locked_at, CURRENT_TIMESTAMP),
    locked_reason = COALESCE(locked_reason, 'Tài khoản đã được chuyển từ trạng thái ngừng hoạt động'),
    updated_at = CURRENT_TIMESTAMP
WHERE status = 'INACTIVE';

ALTER TABLE accounts
    ADD CONSTRAINT chk_accounts_status CHECK (status IN ('ACTIVE', 'LOCKED'));
