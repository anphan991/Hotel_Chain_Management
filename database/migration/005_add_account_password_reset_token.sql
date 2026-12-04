-- ====================================================================
-- MIGRATION 005 - UC25: Admin-issued temporary password reset link
-- ====================================================================

ALTER TABLE accounts ADD COLUMN IF NOT EXISTS password_reset_token VARCHAR(64) NULL;
ALTER TABLE accounts ADD COLUMN IF NOT EXISTS password_reset_token_expires_at TIMESTAMP NULL;

CREATE INDEX IF NOT EXISTS idx_accounts_password_reset_token ON accounts(password_reset_token);
