-- ====================================================================
-- MIGRATION 001 - UC01: Bổ sung cột xác nhận tài khoản vào bảng accounts
-- Dùng cho cơ sở dữ liệu đã tồn tại (đăng ký nay cần xác nhận email mới kích hoạt).
-- ====================================================================

ALTER TABLE accounts ADD COLUMN confirmation_token VARCHAR(64) NULL;
ALTER TABLE accounts ADD COLUMN confirmation_token_expires_at TIMESTAMP NULL;
