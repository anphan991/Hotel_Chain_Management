-- VAT tách từ giá đã gồm thuế tại thời điểm hoàn tất trả phòng.
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS vat_percent DECIMAL(5, 2) DEFAULT 0.00;
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS vat_amount DECIMAL(12, 2) DEFAULT 0.00;
