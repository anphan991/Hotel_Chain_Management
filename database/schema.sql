-- ====================================================================
-- SCHEMA.SQL - HỆ THỐNG QUẢN LÝ CHUỖI KHÁCH SẠN (UTEHOTEL COLLECTION)
-- Dialect script: MySQL 8.x / MariaDB
-- (Lưu ý: Profile PostgreSQL/Supabase và SQL Server tự động khởi tạo
-- schema qua Hibernate JPA ddl-auto=update và DatabaseSeeder.java)
-- ====================================================================

CREATE DATABASE IF NOT EXISTS hotel_chain_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE hotel_chain_db;

-- 1. BẢNG CHI NHÁNH KHÁCH SẠN (HOTEL BRANCH)
CREATE TABLE IF NOT EXISTS hotel_branches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    branch_code VARCHAR(30) NOT NULL UNIQUE,
    branch_name VARCHAR(150) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(100),
    image_url VARCHAR(500),
    star_rating INT DEFAULT 4,
    description TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. BẢNG TÀI KHOẢN NGƯỜI DÙNG (ACCOUNTS)
CREATE TABLE IF NOT EXISTS accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20),
    role VARCHAR(30) NOT NULL, -- ROLE_ADMIN, ROLE_MANAGER, ROLE_RECEPTIONIST, ROLE_HOUSEKEEPER, ROLE_CUSTOMER
    branch_id BIGINT NULL,     -- NULL nếu là ROLE_ADMIN hoặc ROLE_CUSTOMER; có giá trị nếu là nhân sự chi nhánh
    avatar_url VARCHAR(500),
    is_active BOOLEAN DEFAULT TRUE,
    confirmation_token VARCHAR(64) NULL,           -- UC01: token xác nhận kích hoạt tài khoản
    confirmation_token_expires_at TIMESTAMP NULL,   -- UC01: hạn hiệu lực của token xác nhận
    password_reset_token VARCHAR(64) NULL,          -- UC25: token đổi mật khẩu do Admin cấp
    password_reset_token_expires_at TIMESTAMP NULL, -- UC25: hạn hiệu lực của liên kết đổi mật khẩu
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_account_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. BẢNG THÔNG TIN KHÁCH HÀNG (CUSTOMERS)
CREATE TABLE IF NOT EXISTS customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_id BIGINT UNIQUE NULL,
    full_name VARCHAR(100) NOT NULL,
    identity_card VARCHAR(25) UNIQUE, -- CCCD / Hộ chiếu
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(100) NOT NULL,
    address VARCHAR(255),
    vip_rank VARCHAR(20) DEFAULT 'STANDARD', -- STANDARD, SILVER, GOLD, PLATINUM
    total_spent DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    loyalty_points INT NOT NULL DEFAULT 0,
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_customer_account FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. BẢNG TIỆN NGHI PHÒNG (AMENITIES)
CREATE TABLE IF NOT EXISTS amenities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    amenity_code VARCHAR(50) NOT NULL UNIQUE,
    amenity_name VARCHAR(100) NOT NULL,
    icon_class VARCHAR(50), -- Bootstrap icons, vd: bi-wifi, bi-tv, bi-snow
    description VARCHAR(255),
    is_active BOOLEAN DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. BẢNG HẠNG / LOẠI PHÒNG (ROOM TYPES)
CREATE TABLE IF NOT EXISTS room_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    type_code VARCHAR(50) NOT NULL,
    type_name VARCHAR(100) NOT NULL,
    max_capacity INT NOT NULL DEFAULT 2,
    num_beds INT NOT NULL DEFAULT 1,
    base_price DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    area_m2 INT,
    description TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_room_type_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE CASCADE,
    CONSTRAINT uq_branch_type_code UNIQUE (branch_id, type_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. BẢNG QUAN HỆ LOẠI PHÒNG - TIỆN NGHI
CREATE TABLE IF NOT EXISTS room_type_amenities (
    room_type_id BIGINT NOT NULL,
    amenity_id BIGINT NOT NULL,
    PRIMARY KEY (room_type_id, amenity_id),
    CONSTRAINT fk_rta_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id) ON DELETE CASCADE,
    CONSTRAINT fk_rta_amenity FOREIGN KEY (amenity_id) REFERENCES amenities(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. BẢNG PHÒNG (ROOMS)
CREATE TABLE IF NOT EXISTS rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    room_type_id BIGINT NOT NULL,
    room_number VARCHAR(20) NOT NULL,
    floor_num INT NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',   -- AVAILABLE, OCCUPIED, RESERVED, MAINTENANCE
    cleaning_status VARCHAR(30) NOT NULL DEFAULT 'CLEAN', -- CLEAN, DIRTY, CLEANING
    description VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_room_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE CASCADE,
    CONSTRAINT fk_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id) ON DELETE RESTRICT,
    CONSTRAINT uq_branch_room_number UNIQUE (branch_id, room_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. BẢNG ẢNH PHÒNG / LOẠI PHÒNG (ROOM IMAGES - Cloudinary)
CREATE TABLE IF NOT EXISTS room_images (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_type_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    cloudinary_public_id VARCHAR(150),
    is_primary BOOLEAN DEFAULT FALSE,
    caption VARCHAR(150),
    display_order INT DEFAULT 0,
    CONSTRAINT fk_image_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. BẢNG BẢNG GIÁ THEO THỜI ĐIỂM (PRICE LISTS)
CREATE TABLE IF NOT EXISTS price_lists (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    room_type_id BIGINT NOT NULL,
    price_name VARCHAR(100) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    price DECIMAL(12, 2) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_price_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE CASCADE,
    CONSTRAINT fk_price_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. BẢNG DANH MỤC DỊCH VỤ (SERVICE CATEGORIES)
CREATE TABLE IF NOT EXISTS service_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL,
    description VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. BẢNG DỊCH VỤ KHÁCH SẠN (HOTEL SERVICES)
CREATE TABLE IF NOT EXISTS hotel_services (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    service_code VARCHAR(30) NOT NULL,
    service_name VARCHAR(150) NOT NULL,
    unit VARCHAR(30) NOT NULL, -- lượt, lon, suất, giờ
    unit_price DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    is_active BOOLEAN DEFAULT TRUE,
    CONSTRAINT fk_service_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE CASCADE,
    CONSTRAINT fk_service_category FOREIGN KEY (category_id) REFERENCES service_categories(id) ON DELETE RESTRICT,
    CONSTRAINT uq_branch_service_code UNIQUE (branch_id, service_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. BẢNG PHIẾU ĐẶT PHÒNG (BOOKINGS)
CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_code VARCHAR(30) NOT NULL UNIQUE,
    branch_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    created_by_staff_id BIGINT NULL,
    booking_channel VARCHAR(30) DEFAULT 'WEBSITE', -- WEBSITE, DIRECT, PHONE, OTA
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    total_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    deposit_amount DECIMAL(12, 2) DEFAULT 0.00,
    applied_vip_rank VARCHAR(20) NULL,
    tier_discount_percent DECIMAL(5, 2) DEFAULT 0.00,
    tier_discount_amount DECIMAL(12, 2) DEFAULT 0.00,
    points_used INT DEFAULT 0,
    points_discount_amount DECIMAL(12, 2) DEFAULT 0.00,
    seasonal_discount_blocked BOOLEAN DEFAULT FALSE,
    seasonal_bonus_points INT DEFAULT 0,
    service_credit_granted DECIMAL(12, 2) DEFAULT 0.00,
    flexible_hours_granted INT DEFAULT 0,
    upgrade_eligible BOOLEAN DEFAULT FALSE,
    requested_perks VARCHAR(500) NULL,
    points_reserved BOOLEAN DEFAULT FALSE,
    loyalty_rewarded BOOLEAN DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- PENDING, CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED
    payment_locked BOOLEAN DEFAULT FALSE,
    hold_expires_at TIMESTAMP NULL,
    payos_order_code BIGINT NULL,
    payos_payment_link_id VARCHAR(120) NULL,
    payos_checkout_url VARCHAR(500) NULL,
    payos_qr_code TEXT NULL,
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE RESTRICT,
    CONSTRAINT fk_booking_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_booking_staff FOREIGN KEY (created_by_staff_id) REFERENCES accounts(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. BẢNG CHI TIẾT ĐẶT PHÒNG (BOOKING DETAILS)
CREATE TABLE IF NOT EXISTS booking_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    actual_check_in TIMESTAMP NULL,
    actual_check_out TIMESTAMP NULL,
    price_per_night DECIMAL(12, 2) NOT NULL,
    num_guests INT DEFAULT 1,
    status VARCHAR(30) DEFAULT 'BOOKED', -- BOOKED, CHECKED_IN, CHECKED_OUT, CANCELLED
    CONSTRAINT fk_detail_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    CONSTRAINT fk_detail_room FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. BẢNG GHI NHẬN SỬ DỤNG DỊCH VỤ (SERVICE USAGES)
CREATE TABLE IF NOT EXISTS service_usages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_detail_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    recorded_by_staff_id BIGINT NULL,
    quantity INT NOT NULL DEFAULT 1,
    unit_price DECIMAL(12, 2) NOT NULL,
    total_price DECIMAL(12, 2) NOT NULL,
    used_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_su_detail FOREIGN KEY (booking_detail_id) REFERENCES booking_details(id) ON DELETE CASCADE,
    CONSTRAINT fk_su_service FOREIGN KEY (service_id) REFERENCES hotel_services(id) ON DELETE RESTRICT,
    CONSTRAINT fk_su_staff FOREIGN KEY (recorded_by_staff_id) REFERENCES accounts(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. BẢNG HÓA ĐƠN (INVOICES)
CREATE TABLE IF NOT EXISTS invoices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_number VARCHAR(30) NOT NULL UNIQUE,
    booking_id BIGINT NOT NULL UNIQUE,
    room_charge DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    service_charge DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(12, 2) DEFAULT 0.00,
    service_credit_applied DECIMAL(12, 2) DEFAULT 0.00,
    deposit_deducted DECIMAL(12, 2) DEFAULT 0.00,
    total_amount DECIMAL(12, 2) NOT NULL,
    vat_percent DECIMAL(5, 2) DEFAULT 0.00,
    vat_amount DECIMAL(12, 2) DEFAULT 0.00,
    remaining_amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'UNPAID', -- UNPAID, PARTIALLY_PAID, PAID, CANCELLED
    issued_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    closed_at TIMESTAMP NULL,
    created_by_staff_id BIGINT NULL,
    CONSTRAINT fk_invoice_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE RESTRICT,
    CONSTRAINT fk_invoice_staff FOREIGN KEY (created_by_staff_id) REFERENCES accounts(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. BẢNG THANH TOÁN (PAYMENTS)
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL, -- CASH, BANK_TRANSFER, CREDIT_CARD, PAYOS
    transaction_type VARCHAR(30) NOT NULL, -- DEPOSIT, FINAL_PAYMENT, REFUND
    transaction_code VARCHAR(100),
    payment_status VARCHAR(30) DEFAULT 'SUCCESS', -- SUCCESS, FAILED, PENDING
    payment_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    received_by_staff_id BIGINT NULL,
    CONSTRAINT fk_payment_invoice FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE RESTRICT,
    CONSTRAINT fk_payment_staff FOREIGN KEY (received_by_staff_id) REFERENCES accounts(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 17. BẢNG CHÍNH SÁCH PHÂN TẦNG HẠNG THÀNH VIÊN (CHUỖI VÀ CHI NHÁNH)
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
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_mtp_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 18. BẢNG LỊCH SỬ ĐIỂM THƯỞNG HỘI VIÊN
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
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_lt_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    CONSTRAINT fk_lt_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
    CONSTRAINT fk_lt_branch FOREIGN KEY (branch_id) REFERENCES hotel_branches(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 19. BẢNG ĐÁNH GIÁ SAU LƯU TRÚ (REVIEWS - CUST04 / UC15)
CREATE TABLE IF NOT EXISTS reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT UNIQUE,
    customer_id BIGINT NOT NULL,
    room_type_id BIGINT NOT NULL,
    rating_stars INT NOT NULL,
    comment_text TEXT,
    image_urls TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'APPROVED', -- PENDING, APPROVED, HIDDEN
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
    CONSTRAINT fk_review_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    CONSTRAINT fk_review_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 20. BẢNG PHÒNG YÊU THÍCH (WISHLISTS - CUST03 / UC16)
CREATE TABLE IF NOT EXISTS wishlists (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    room_type_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wishlist_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    CONSTRAINT fk_wishlist_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id) ON DELETE CASCADE,
    CONSTRAINT uq_customer_room_type UNIQUE (customer_id, room_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 21. BẢNG ĐĂNG KÝ NHẬN BẢN TIN ƯU ĐÃI (NEWSLETTER SUBSCRIBERS - PUB06)
CREATE TABLE IF NOT EXISTS newsletter_subscribers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(150) NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    subscribed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_newsletter_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- CHỈ MỤC TỐI ƯU TRUY VẤN
CREATE INDEX idx_rooms_branch_status ON rooms(branch_id, status);
CREATE INDEX idx_bookings_branch_dates ON bookings(branch_id, check_in_date, check_out_date);
CREATE INDEX idx_bookings_status ON bookings(status);
CREATE INDEX idx_invoices_status_date ON invoices(status, issued_at);
CREATE INDEX idx_reviews_room_status ON reviews(room_type_id, status);
CREATE INDEX idx_wishlists_customer ON wishlists(customer_id);
CREATE INDEX idx_newsletter_email ON newsletter_subscribers(email);
