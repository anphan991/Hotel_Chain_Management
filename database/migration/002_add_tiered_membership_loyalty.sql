-- ====================================================================
-- MIGRATION 002 - Tiered Membership Pricing, Loyalty Points & Perks
-- ====================================================================

ALTER TABLE customers ADD COLUMN IF NOT EXISTS total_spent DECIMAL(14, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE customers ADD COLUMN IF NOT EXISTS loyalty_points INT NOT NULL DEFAULT 0;

ALTER TABLE bookings ADD COLUMN IF NOT EXISTS applied_vip_rank VARCHAR(20) NULL;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS tier_discount_percent DECIMAL(5, 2) DEFAULT 0.00;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS tier_discount_amount DECIMAL(12, 2) DEFAULT 0.00;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS points_used INT DEFAULT 0;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS points_discount_amount DECIMAL(12, 2) DEFAULT 0.00;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS seasonal_discount_blocked BOOLEAN DEFAULT FALSE;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS seasonal_bonus_points INT DEFAULT 0;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS service_credit_granted DECIMAL(12, 2) DEFAULT 0.00;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS flexible_hours_granted INT DEFAULT 0;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS upgrade_eligible BOOLEAN DEFAULT FALSE;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS requested_perks VARCHAR(500) NULL;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS points_reserved BOOLEAN DEFAULT FALSE;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS loyalty_rewarded BOOLEAN DEFAULT FALSE;

ALTER TABLE invoices ADD COLUMN IF NOT EXISTS service_credit_applied DECIMAL(12, 2) DEFAULT 0.00;

CREATE TABLE IF NOT EXISTS membership_tier_policies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    policy_scope_key VARCHAR(80) NOT NULL UNIQUE,
    branch_id BIGINT NULL,
    vip_rank VARCHAR(20) NOT NULL,
    tier_name VARCHAR(60) NOT NULL,
    min_total_spent DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    discount_percent DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    points_multiplier DECIMAL(4, 2) NOT NULL DEFAULT 1.00,
    point_redeem_value_vnd INT NOT NULL DEFAULT 1000,
    redeem_max_percent INT NOT NULL DEFAULT 20,
    service_credit_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    flexible_hours INT NOT NULL DEFAULT 0,
    allow_free_upgrade BOOLEAN NOT NULL DEFAULT FALSE,
    block_discount_on_seasonal BOOLEAN NOT NULL DEFAULT TRUE,
    seasonal_bonus_points INT NOT NULL DEFAULT 0,
    seasonal_bonus_credit DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    perk_summary VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_mtp_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS loyalty_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    booking_id BIGINT NULL,
    branch_id BIGINT NULL,
    transaction_type VARCHAR(30) NOT NULL,
    points_delta INT NOT NULL,
    balance_after INT NOT NULL,
    amount_reference_vnd DECIMAL(12, 2) DEFAULT 0.00,
    description VARCHAR(300),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_lt_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    CONSTRAINT fk_lt_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
    CONSTRAINT fk_lt_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE SET NULL
);
