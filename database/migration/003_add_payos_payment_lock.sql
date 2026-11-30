-- ====================================================================
-- MIGRATION 003 - PayOS Payment Lock (15 minutes) & Payment Link Fields
-- ====================================================================

ALTER TABLE bookings ADD COLUMN IF NOT EXISTS payment_locked BOOLEAN DEFAULT FALSE;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS hold_expires_at TIMESTAMP NULL;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS payos_order_code BIGINT NULL;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS payos_payment_link_id VARCHAR(120) NULL;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS payos_checkout_url VARCHAR(500) NULL;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS payos_qr_code TEXT NULL;
