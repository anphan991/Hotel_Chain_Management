-- ====================================================================
-- SEED_DATA.SQL - DỮ LIỆU MẪU HỆ THỐNG QUẢN LÝ CHUỖI KHÁCH SẠN
-- Mật khẩu mặc định của tất cả tài khoản: 123456
-- BCrypt Hash: $2a$10$ddn3EFgJXWaKylZlAvLsT.rIDVMzKZbH1ZDRxypA9WG.cEXRdZxOK
-- Script này dùng cú pháp MySQL. Profile PostgreSQL dùng DatabaseSeeder.java;
-- với PostgreSQL đã có dữ liệu, xem các script trong database/demo/.
-- ====================================================================

USE hotel_chain_db;

-- 1. CHI NHÁNH CHUỖI KHÁCH SẠN
INSERT INTO hotel_branches (id, branch_code, branch_name, address, city, phone, email, star_rating, description, is_active) VALUES
(1, 'CN-HANOI', 'UTEHotel Collection - Hà Nội', '12 Ngô Quyền, Hoàn Kiếm', 'Hà Nội', '024-38221133', 'hanoi@utehotel.vn', 5, 'Khách sạn 5 sao trung tâm phố cổ Hà Nội, tầm nhìn Hồ Gươm.', TRUE),
(2, 'CN-DANANG', 'UTEHotel Collection - Đà Nẵng', '88 Võ Nguyên Giáp, Sơn Trà', 'Đà Nẵng', '0236-3988776', 'danang@utehotel.vn', 5, 'Resort nghỉ dưỡng mặt biển Mỹ Khê với hồ bơi vô cực.', TRUE),
(3, 'CN-SAIGON', 'UTEHotel Collection - TP.HCM', '45 Lê Duẩn, Quận 1', 'TP. Hồ Chí Minh', '028-38299888', 'saigon@utehotel.vn', 5, 'Vị trí đắc địa trung tâm Quận 1, chuẩn thương gia.', TRUE)
ON DUPLICATE KEY UPDATE branch_name=VALUES(branch_name);

-- 2. TÀI KHOẢN MẪU (ĐỦ CÁC VAI TRÒ)
INSERT INTO accounts (id, username, password_hash, full_name, email, phone, role, branch_id, is_active, confirmation_token, confirmation_token_expires_at) VALUES
(1, 'admin', '$2a$10$ddn3EFgJXWaKylZlAvLsT.rIDVMzKZbH1ZDRxypA9WG.cEXRdZxOK', 'Quản Trị Toàn Chuỗi', 'admin@hotelchain.vn', '0901111111', 'ROLE_ADMIN', NULL, TRUE, NULL, NULL),
(2, 'manager_hn', '$2a$10$ddn3EFgJXWaKylZlAvLsT.rIDVMzKZbH1ZDRxypA9WG.cEXRdZxOK', 'Trần Văn Quản Lý (HN)', 'manager.hn@hotelchain.vn', '0902222221', 'ROLE_MANAGER', 1, TRUE, NULL, NULL),
(3, 'reception_hn', '$2a$10$ddn3EFgJXWaKylZlAvLsT.rIDVMzKZbH1ZDRxypA9WG.cEXRdZxOK', 'Lê Thị Lễ Tân (HN)', 'reception.hn@hotelchain.vn', '0903333331', 'ROLE_RECEPTIONIST', 1, TRUE, NULL, NULL),
(4, 'housekeeper_hn', '$2a$10$ddn3EFgJXWaKylZlAvLsT.rIDVMzKZbH1ZDRxypA9WG.cEXRdZxOK', 'Nguyễn Thị Dọn Phòng (HN)', 'hk.hn@hotelchain.vn', '0904444441', 'ROLE_HOUSEKEEPER', 1, TRUE, NULL, NULL),
(5, 'manager_dn', '$2a$10$ddn3EFgJXWaKylZlAvLsT.rIDVMzKZbH1ZDRxypA9WG.cEXRdZxOK', 'Phạm Minh Quản Lý (ĐN)', 'manager.dn@hotelchain.vn', '0902222222', 'ROLE_MANAGER', 2, TRUE, NULL, NULL),
(6, 'reception_dn', '$2a$10$ddn3EFgJXWaKylZlAvLsT.rIDVMzKZbH1ZDRxypA9WG.cEXRdZxOK', 'Võ Thị Lễ Tân (ĐN)', 'reception.dn@hotelchain.vn', '0903333332', 'ROLE_RECEPTIONIST', 2, TRUE, NULL, NULL),
(7, 'customer1', '$2a$10$ddn3EFgJXWaKylZlAvLsT.rIDVMzKZbH1ZDRxypA9WG.cEXRdZxOK', 'Hoàng Văn Khách', 'khach1@gmail.com', '0912345678', 'ROLE_CUSTOMER', NULL, TRUE, NULL, NULL)
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name);

-- 3. HỒ SƠ KHÁCH HÀNG
INSERT INTO customers (id, account_id, full_name, identity_card, phone, email, address, vip_rank) VALUES
(1, 7, 'Hoàng Văn Khách', '001200000123', '0912345678', 'khach1@gmail.com', 'Ba Đình, Hà Nội', 'GOLD'),
(2, NULL, 'Nguyễn Văn Vãng Lai', '079200000456', '0988776655', 'khachvanglai@gmail.com', 'Quận 7, TP.HCM', 'STANDARD')
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name);

-- 4. TIỆN NGHI
INSERT INTO amenities (id, amenity_code, amenity_name, icon_class, description) VALUES
(1, 'WIFI', 'Wifi tốc độ cao', 'bi-wifi', 'Internet cáp quang miễn phí'),
(2, 'TV', 'Smart TV 55 inch', 'bi-tv', 'Truyền hình vệ tinh & Netflix'),
(3, 'AIR_CON', 'Điều hòa 2 chiều', 'bi-snow', 'Hệ thống điều hòa trung tâm'),
(4, 'BATHTUB', 'Bồn tắm nằm cao cấp', 'bi-droplet', 'Bồn tắm massage Jacuzzi'),
(5, 'MINIBAR', 'Minibar & Tủ lạnh', 'bi-cup-straw', 'Đồ uống nhẹ và đồ ăn vặt'),
(6, 'BALCONY', 'Ban công ngắm cảnh', 'bi-binoculars', 'Tầm nhìn trực diện biển/thành phố')
ON DUPLICATE KEY UPDATE amenity_name=VALUES(amenity_name);

-- 5. LOẠI PHÒNG
INSERT INTO room_types (id, branch_id, type_code, type_name, max_capacity, num_beds, base_price, area_m2, description) VALUES
(1, 1, 'HN-STD', 'Standard Double (Hà Nội)', 2, 1, 800000.00, 25, 'Phòng tiêu chuẩn ấm cúng, phù hợp công tác.'),
(2, 1, 'HN-DLX', 'Deluxe City View (Hà Nội)', 2, 1, 1400000.00, 35, 'Phòng ban công nhìn toàn cảnh phố cổ.'),
(3, 1, 'HN-SUI', 'Executive Suite (Hà Nội)', 4, 2, 2800000.00, 60, 'Căn hộ cao cấp gồm phòng khách riêng.'),
(4, 2, 'DN-SUP', 'Superior Sea View (Đà Nẵng)', 2, 1, 1200000.00, 30, 'Phòng hướng biển Mỹ Khê đón bình minh.'),
(5, 2, 'DN-VIL', 'Oceanfront Villa (Đà Nẵng)', 6, 3, 5500000.00, 120, 'Biệt thự biển có hồ bơi riêng biệt.')
ON DUPLICATE KEY UPDATE type_name=VALUES(type_name);

-- 6. PHÒNG CỤ THỂ
INSERT INTO rooms (id, branch_id, room_type_id, room_number, floor_num, status, cleaning_status) VALUES
(1, 1, 1, '101', 1, 'AVAILABLE', 'CLEAN'),
(2, 1, 1, '102', 1, 'AVAILABLE', 'CLEAN'),
(3, 1, 2, '201', 2, 'RESERVED', 'CLEAN'),
(4, 1, 2, '202', 2, 'OCCUPIED', 'CLEAN'),
(5, 1, 3, '301', 3, 'AVAILABLE', 'CLEAN'),
(6, 2, 4, '101', 1, 'AVAILABLE', 'CLEAN'),
(7, 2, 4, '102', 1, 'AVAILABLE', 'DIRTY'),
(8, 2, 5, 'V01', 1, 'AVAILABLE', 'CLEAN')
ON DUPLICATE KEY UPDATE id=id;

-- 7. DANH MỤC DỊCH VỤ & DỊCH VỤ
INSERT INTO service_categories (id, category_name, description) VALUES
(1, 'Ăn uống & Minibar', 'Nước uống, đồ ăn nhẹ trong phòng'),
(2, 'Giặt ủi', 'Dịch vụ giặt ủi lấy nhanh'),
(3, 'Spa & Massage', 'Thư giãn cao cấp tại khách sạn'),
(4, 'Đưa đón', 'Xe ô tô đưa đón sân bay')
ON DUPLICATE KEY UPDATE category_name=VALUES(category_name);

INSERT INTO hotel_services (id, branch_id, category_id, service_code, service_name, unit, unit_price) VALUES
(1, 1, 1, 'BEER-HN', 'Bia Heineken (lon)', 'lon', 35000.00),
(2, 1, 1, 'WATER-HN', 'Nước suối Lavie 500ml', 'chai', 15000.00),
(3, 1, 2, 'LAUNDRY-HN', 'Giặt ủi quần áo', 'lần', 80000.00),
(4, 1, 4, 'AIRPORT-HN', 'Xe đón sân bay Nội Bài', 'lượt', 350000.00),
(5, 2, 3, 'SPA-DN', 'Massage toàn thân 60p', 'suất', 450000.00),
(6, 1, 1, 'COCA', 'Coca-cola', 'lon', 35000.00)
ON DUPLICATE KEY UPDATE service_name=VALUES(service_name);

-- 8. PHIẾU ĐẶT PHÒNG MẪU (BOOKINGS)
-- Đơn thứ hai luôn có ngày nhận phòng hiện tại để demo FO03; phòng 201 được giữ sẵn.
INSERT INTO bookings (id, booking_code, branch_id, customer_id, created_by_staff_id, booking_channel, check_in_date, check_out_date, total_amount, deposit_amount, status) VALUES
(1, 'BK-DEMO-STAYING', 1, 1, 3, 'WEBSITE', DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 1 DAY), 2800000.00, 1000000.00, 'CHECKED_IN'),
(2, 'BK-DEMO-CHECKIN', 1, 2, 3, 'DIRECT', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 2 DAY), 2800000.00, 1400000.00, 'CONFIRMED')
ON DUPLICATE KEY UPDATE id=id;

INSERT INTO booking_details (id, booking_id, room_id, actual_check_in, price_per_night, num_guests, status) VALUES
(1, 1, 4, NOW(), 1400000.00, 2, 'CHECKED_IN'),
(2, 2, 3, NULL, 1400000.00, 1, 'BOOKED')
ON DUPLICATE KEY UPDATE id=id;

-- Ghi nhận cọc đã thu tại quầy cho đơn demo, để check-out trừ đúng số tiền thực nhận.
INSERT INTO invoices (invoice_number, booking_id, room_charge, deposit_deducted, total_amount, remaining_amount, status)
SELECT 'INV-BK-DEMO-CHECKIN', b.id, 2800000.00, 1400000.00, 2800000.00, 1400000.00, 'PARTIALLY_PAID'
FROM bookings b
WHERE b.booking_code = 'BK-DEMO-CHECKIN'
  AND NOT EXISTS (SELECT 1 FROM invoices i WHERE i.booking_id = b.id);

INSERT INTO payments (invoice_id, amount, payment_method, transaction_type, transaction_code, payment_status)
SELECT i.id, 1400000.00, 'CASH', 'DEPOSIT', 'SEED-BK-DEMO-CHECKIN', 'SUCCESS'
FROM invoices i JOIN bookings b ON b.id = i.booking_id
WHERE b.booking_code = 'BK-DEMO-CHECKIN'
  AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.invoice_id = i.id AND p.transaction_type = 'DEPOSIT');
