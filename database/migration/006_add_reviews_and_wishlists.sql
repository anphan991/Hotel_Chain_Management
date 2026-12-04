-- ====================================================================
-- MIGRATION 006 - UC15/UC16: Bảng Đánh giá (reviews) & Wishlist (wishlists)
-- ====================================================================

CREATE TABLE IF NOT EXISTS reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT UNIQUE,
    customer_id BIGINT NOT NULL,
    room_type_id BIGINT NOT NULL,
    rating_stars INT NOT NULL,
    comment_text TEXT,
    image_urls TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'APPROVED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
    CONSTRAINT fk_review_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    CONSTRAINT fk_review_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS wishlists (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    room_type_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wishlist_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    CONSTRAINT fk_wishlist_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id) ON DELETE CASCADE,
    CONSTRAINT uq_customer_room_type UNIQUE (customer_id, room_type_id)
);

CREATE INDEX IF NOT EXISTS idx_reviews_room_status ON reviews(room_type_id, status);
CREATE INDEX IF NOT EXISTS idx_wishlists_customer ON wishlists(customer_id);
