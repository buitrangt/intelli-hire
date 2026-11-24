ALTER TABLE accounts ADD COLUMN email_verified_at TIMESTAMP;

UPDATE accounts AS account
SET email_verified_at = verification.verified_at
FROM (
    SELECT account_id, LOWER(email) AS email, MAX(verified_at) AS verified_at
    FROM email_verification_tokens
    WHERE verified_at IS NOT NULL
    GROUP BY account_id, LOWER(email)
) AS verification
WHERE verification.account_id = account.id
  AND verification.email = LOWER(account.email);
