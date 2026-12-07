# ERD Mapping - Website Quản Lý Chuỗi Khách Sạn UTEHotel (Spring Boot & Multi-DB)

Chuyển đổi **Class Diagram** (`ENTITY.md`) sang **ERD (Entity–Relationship Diagram)** theo các bước chuẩn kỹ nghệ phần mềm và thiết kế hệ cơ sở dữ liệu quan hệ (RDBMS). Mô hình hỗ trợ đa cơ sở dữ liệu (PostgreSQL / MySQL / SQL Server) phục vụ kiến trúc backend Spring Boot 3.3.

---

## Bước 1: Xác định các thực thể cần lưu trữ (Entity)

Rà soát mô hình miền từ `ENTITY.md` (**20 Java `@Entity` classes** + **1 bảng nối thuần `@ManyToMany` là `room_type_amenities`**), giữ lại toàn bộ các thực thể cần lưu trữ lâu dài trong cơ sở dữ liệu:

| Class (ENTITY.md) | Có lưu trữ? | Entity trong ERD | Ghi chú |
|---|:---:|---|---|
| **HotelBranch** | ✔ | `hotel_branches` | Bảng quản lý thông tin các chi nhánh trong chuỗi khách sạn |
| **Account** | ✔ | `accounts` | Bảng tài khoản người dùng, nhân sự các cấp và quản trị viên |
| **Customer** | ✔ | `customers` | Bảng hồ sơ khách hàng (hỗ trợ cả khách online và khách vãng lai, điểm VIP) |
| **Amenity** | ✔ | `amenities` | Danh mục tiện nghi phòng (Wifi, Bồn tắm, Minibar, Smart TV...) |
| **RoomType** | ✔ | `room_types` | Hạng/loại phòng kinh doanh theo từng chi nhánh |
| **RoomTypeAmenity** *(join table)* | ✔ | `room_type_amenities` | Bảng nối quan hệ N–M giữa loại phòng và tiện nghi (không tạo class `@Entity` riêng) |
| **Room** | ✔ | `rooms` | Phòng vật lý cụ thể gắn với tầng và trạng thái realtime |
| **RoomImage** | ✔ | `room_images` | Bộ sưu tập hình ảnh phòng (Cloudinary / `/uploads/**`) |
| **PriceList** | ✔ | `price_lists` | Bảng giá phòng theo mùa vụ, ngày lễ và thời điểm linh hoạt |
| **ServiceCategory** | ✔ | `service_categories` | Nhóm danh mục dịch vụ (Ẩm thực, Spa, Giặt ủi, Phương tiện...) |
| **HotelService** | ✔ | `hotel_services` | Dịch vụ khách sạn tính phí theo từng chi nhánh |
| **Booking** | ✔ | `bookings` | Phiếu đặt phòng tổng quát (kèm thông tin ưu đãi VIP, giữ chỗ 15p & PayOS) |
| **BookingDetail** | ✔ | `booking_details` | Chi tiết từng phòng được phân bổ trong đơn đặt |
| **ServiceUsage** | ✔ | `service_usages` | Ghi nhận chi tiêu dịch vụ phát sinh theo từng phòng lưu trú |
| **Invoice** | ✔ | `invoices` | Hóa đơn tài chính quyết toán đơn đặt phòng (kèm VAT & service credit) |
| **Payment** | ✔ | `payments` | Lịch sử giao dịch thanh toán (tiền cọc, thanh toán check-out, hoàn tiền) |
| **MembershipTierPolicy** | ✔ | `membership_tier_policies` | Cấu hình chính sách phân tầng hạng VIP toàn chuỗi và ghi đè theo chi nhánh |
| **LoyaltyTransaction** | ✔ | `loyalty_transactions` | Nhật ký giao dịch tích điểm, quy đổi điểm và hoàn điểm hội viên |
| **Review** | ✔ | `reviews` | Đánh giá, xếp hạng sao và nhận xét sau lưu trú của khách |
| **Wishlist** | ✔ | `wishlists` | Bảng nối N–M lưu danh sách phòng yêu thích của khách hàng |
| **NewsletterSubscriber** | ✔ | `newsletter_subscribers` | Danh sách email đăng ký nhận bản tin ưu đãi (độc lập tài khoản) |

➜ **21 bảng (20 Java `@Entity` + 1 bảng nối thuần `room_type_amenities`)** trong cơ sở dữ liệu quan hệ, khớp 100% với `database/schema.sql`.

---

## Bước 2: Mapping Attribute → Column (kiểu dữ liệu SQL)

> **Quy ước:**
> - `PK` = Primary Key (Khóa chính)
> - `FK` = Foreign Key (Khóa ngoại)
> - `UK` = Unique Key (Ràng buộc duy nhất)
> - `NN` = Not Null (Bắt buộc nhập)
> - `DF` = Default Value (Giá trị mặc định)

---

### 1. `hotel_branches` (Chi nhánh khách sạn)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính tự tăng |
| `branch_code` | VARCHAR(30) | UK, NN | `branchCode` | Mã chi nhánh (vd: `HCM01`, `DN01`) |
| `branch_name` | VARCHAR(150) | NN | `branchName` | Tên chi nhánh |
| `address` | VARCHAR(255) | NN | `address` | Địa chỉ cụ thể |
| `city` | VARCHAR(100) | NN | `city` | Tỉnh / Thành phố |
| `phone` | VARCHAR(20) | NN | `phone` | Số điện thoại liên hệ chi nhánh |
| `email` | VARCHAR(100) | NULL | `email` | Hòm thư liên hệ |
| `image_url` | VARCHAR(500) | NULL | `imageUrl` | Ảnh đại diện mặt tiền chi nhánh |
| `star_rating` | INT | DF 4 | `starRating` | Hạng sao khách sạn (1–5) |
| `description` | TEXT | NULL | `description` | Mô tả giới thiệu chi nhánh |
| `is_active` | BOOLEAN | NN, DF TRUE | `isActive` | Trạng thái hoạt động |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Thời điểm tạo |
| `updated_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `updatedAt` | Thời điểm cập nhật cuối |

---

### 2. `accounts` (Tài khoản người dùng & Nhân sự)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính tự tăng |
| `username` | VARCHAR(50) | UK, NN | `username` | Tên đăng nhập |
| `password_hash` | VARCHAR(255) | NN | `passwordHash` | Mật khẩu băm (BCrypt) |
| `full_name` | VARCHAR(100) | NN | `fullName` | Họ tên người dùng / nhân viên |
| `email` | VARCHAR(100) | UK, NN | `email` | Email liên hệ & nhận OTP/thông báo |
| `phone` | VARCHAR(20) | NULL | `phone` | Số điện thoại cá nhân |
| `role` | VARCHAR(30) | NN | `role` | `ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_RECEPTIONIST`, `ROLE_HOUSEKEEPER`, `ROLE_CUSTOMER` |
| `branch_id` | BIGINT | FK→hotel_branches.id, NULL | `branchId` | NULL nếu là Admin hoặc Customer; có giá trị nếu là nhân sự chi nhánh |
| `avatar_url` | VARCHAR(500) | NULL | `avatarUrl` | Ảnh đại diện (Cloudinary / `/uploads/**`) |
| `is_active` | BOOLEAN | NN, DF TRUE | `isActive` | Kích hoạt hoặc khóa tài khoản |
| `confirmation_token` | VARCHAR(64) | NULL | `confirmationToken` | Token xác nhận kích hoạt tài khoản gửi qua email (UC01) |
| `confirmation_token_expires_at` | TIMESTAMP | NULL | `confirmationTokenExpiresAt` | Hạn hiệu lực của token xác nhận (UC01) |
| `password_reset_token` | VARCHAR(64) | NULL | `passwordResetToken` | Token đổi/đặt lại mật khẩu (UC04, UC25) |
| `password_reset_token_expires_at` | TIMESTAMP | NULL | `passwordResetTokenExpiresAt` | Hạn hiệu lực của token đặt lại mật khẩu |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Thời điểm đăng ký/tạo |
| `updated_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `updatedAt` | Thời điểm cập nhật |

---

### 3. `customers` (Hồ sơ khách hàng)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính hồ sơ khách hàng |
| `account_id` | BIGINT | FK→accounts.id, UK, NULL | `accountId` | NULL nếu là khách vãng lai (walk-in); có giá trị nếu liên kết tài khoản web |
| `full_name` | VARCHAR(100) | NN | `fullName` | Họ tên khách hàng |
| `identity_card` | VARCHAR(25) | UK, NULL | `identityCard` | CCCD / Hộ chiếu (phục vụ check-in lưu trú) |
| `phone` | VARCHAR(20) | NN | `phone` | Số điện thoại liên hệ |
| `email` | VARCHAR(100) | NN | `email` | Email nhận xác nhận đặt phòng |
| `address` | VARCHAR(255) | NULL | `address` | Địa chỉ thường trú |
| `vip_rank` | VARCHAR(20) | NN, DF 'STANDARD' | `vipRank` | `STANDARD`, `SILVER`, `GOLD`, `PLATINUM` |
| `total_spent` | DECIMAL(14, 2) | NN, DF 0.00 | `totalSpent` | Tổng chi tiêu tích lũy xét nâng hạng VIP |
| `loyalty_points` | INT | NN, DF 0 | `loyaltyPoints` | Số điểm thưởng hội viên hiện có |
| `notes` | TEXT | NULL | `notes` | Ghi chú đặc biệt (dị ứng, sở thích...) |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Ngày tạo hồ sơ |
| `updated_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `updatedAt` | Ngày cập nhật |

---

### 4. `amenities` (Tiện nghi phòng)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính |
| `amenity_code` | VARCHAR(50) | UK, NN | `amenityCode` | Mã tiện nghi (vd: `WIFI`, `AC`, `BATHTUB`) |
| `amenity_name` | VARCHAR(100) | NN | `amenityName` | Tên tiện nghi hiển thị |
| `icon_class` | VARCHAR(50) | NULL | `iconClass` | Tên icon Bootstrap / FontAwesome |
| `description` | VARCHAR(255) | NULL | `description` | Diễn giải tiện nghi |
| `is_active` | BOOLEAN | NN, DF TRUE | `isActive` | Trạng thái hiển thị |

---

### 5. `room_types` (Hạng / Loại phòng kinh doanh)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính |
| `branch_id` | BIGINT | FK→hotel_branches.id, NN | `branchId` | Thuộc chi nhánh nào |
| `type_code` | VARCHAR(50) | NN | `typeCode` | Mã loại phòng (vd: `DELUXE_SEA`) |
| `type_name` | VARCHAR(100) | NN | `typeName` | Tên loại phòng (vd: `Deluxe Hướng Biển`) |
| `max_capacity` | INT | NN, DF 2 | `maxCapacity` | Sức chứa tối đa (người lớn) |
| `num_beds` | INT | NN, DF 1 | `numBeds` | Số lượng giường |
| `base_price` | DECIMAL(12, 2) | NN, DF 0.00 | `basePrice` | Đơn giá gốc niêm yết (VNĐ/đêm) |
| `area_m2` | INT | NULL | `areaM2` | Diện tích phòng (m²) |
| `description` | TEXT | NULL | `description` | Giới thiệu chi tiết hạng phòng |
| `is_active` | BOOLEAN | NN, DF TRUE | `isActive` | Mở/đóng kinh doanh |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Thời điểm tạo |
| `updated_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `updatedAt` | Thời điểm cập nhật |
| - | - | UK(`branch_id`, `type_code`) | - | Mỗi chi nhánh không trùng mã loại phòng |

---

### 6. `room_type_amenities` (Bảng nối Loại phòng – Tiện nghi)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `room_type_id` | BIGINT | FK→room_types.id, NN | `roomTypeId` | Khóa ngoại trỏ hạng phòng |
| `amenity_id` | BIGINT | FK→amenities.id, NN | `amenityId` | Khóa ngoại trỏ tiện nghi |
| - | - | PK(`room_type_id`, `amenity_id`) | - | Khóa chính phức hợp (Composite PK) |

---

### 7. `rooms` (Phòng vật lý)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính phòng vật lý |
| `branch_id` | BIGINT | FK→hotel_branches.id, NN | `branchId` | Thuộc chi nhánh nào |
| `room_type_id` | BIGINT | FK→room_types.id, NN | `roomTypeId` | Thuộc hạng phòng nào |
| `room_number` | VARCHAR(20) | NN | `roomNumber` | Số phòng (vd: `P101`, `P205`) |
| `floor_num` | INT | NN, DF 1 | `floorNum` | Vị trí tầng |
| `status` | VARCHAR(30) | NN, DF 'AVAILABLE' | `status` | `AVAILABLE`, `OCCUPIED`, `RESERVED`, `MAINTENANCE` |
| `cleaning_status` | VARCHAR(30) | NN, DF 'CLEAN' | `cleaningStatus` | `CLEAN`, `DIRTY`, `CLEANING` |
| `description` | VARCHAR(255) | NULL | `description` | Ghi chú đặc điểm phòng |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Ngày tạo |
| `updated_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `updatedAt` | Ngày cập nhật |
| - | - | UK(`branch_id`, `room_number`) | - | Số phòng là duy nhất trong cùng 1 chi nhánh |

---

### 8. `room_images` (Bộ sưu tập ảnh phòng)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính ảnh |
| `room_type_id` | BIGINT | FK→room_types.id, NN | `roomTypeId` | Thuộc loại phòng nào |
| `image_url` | VARCHAR(500) | NN | `imageUrl` | Đường dẫn CDN Cloudinary |
| `cloudinary_public_id` | VARCHAR(150) | NULL | `cloudinaryPublicId` | Public ID để quản lý và xóa ảnh Cloudinary |
| `is_primary` | BOOLEAN | NN, DF FALSE | `isPrimary` | Ảnh đại diện chính hiển thị danh sách |
| `caption` | VARCHAR(150) | NULL | `caption` | Chú thích ảnh |
| `display_order` | INT | NN, DF 0 | `displayOrder` | Thứ tự hiển thị trong slider/gallery |

---

### 9. `price_lists` (Bảng giá theo mùa vụ / thời điểm)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính bảng giá |
| `branch_id` | BIGINT | FK→hotel_branches.id, NN | `branchId` | Áp dụng cho chi nhánh nào |
| `room_type_id` | BIGINT | FK→room_types.id, NN | `roomTypeId` | Áp dụng cho loại phòng nào |
| `price_name` | VARCHAR(100) | NN | `priceName` | Tên đợt giá (vd: `Mùa hè 2026`, `Tết Dương Lịch`) |
| `start_date` | DATE | NN | `startDate` | Ngày bắt đầu áp dụng |
| `end_date` | DATE | NN | `endDate` | Ngày kết thúc áp dụng |
| `price` | DECIMAL(12, 2) | NN | `price` | Mức giá áp dụng trong khoảng thời gian (VNĐ) |
| `is_active` | BOOLEAN | NN, DF TRUE | `isActive` | Bật/tắt đợt giá |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Thời điểm thiết lập |

---

### 10. `service_categories` (Danh mục dịch vụ)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính danh mục |
| `category_name` | VARCHAR(100) | NN | `categoryName` | Tên danh mục (Ẩm thực, Giặt ủi, Spa...) |
| `description` | VARCHAR(255) | NULL | `description` | Mô tả nhóm dịch vụ |

---

### 11. `hotel_services` (Dịch vụ khách sạn tính phí)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính dịch vụ |
| `branch_id` | BIGINT | FK→hotel_branches.id, NN | `branchId` | Cung cấp tại chi nhánh nào |
| `category_id` | BIGINT | FK→service_categories.id, NN | `categoryId` | Thuộc danh mục nào |
| `service_code` | VARCHAR(30) | NN | `serviceCode` | Mã dịch vụ (vd: `LDR_01`, `MINI_COKE`) |
| `service_name` | VARCHAR(150) | NN | `serviceName` | Tên dịch vụ |
| `unit` | VARCHAR(30) | NN | `unit` | Đơn vị tính (`lon`, `bộ`, `lượt`, `giờ`) |
| `unit_price` | DECIMAL(12, 2) | NN, DF 0.00 | `unitPrice` | Đơn giá dịch vụ (VNĐ) |
| `is_active` | BOOLEAN | NN, DF TRUE | `isActive` | Trạng thái cung cấp dịch vụ |
| - | - | UK(`branch_id`, `service_code`) | - | Mã dịch vụ là duy nhất trong cùng chi nhánh |

---

### 12. `bookings` (Phiếu đặt phòng)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính phiếu đặt |
| `booking_code` | VARCHAR(30) | UK, NN | `bookingCode` | Mã tra cứu đơn đặt (vd: `BK20261113-0001`) |
| `branch_id` | BIGINT | FK→hotel_branches.id, NN | `branchId` | Đặt tại chi nhánh nào |
| `customer_id` | BIGINT | FK→customers.id, NN | `customerId` | Khách hàng thực hiện đặt |
| `created_by_staff_id`| BIGINT | FK→accounts.id, NULL | `createdByStaffId` | Nhân viên lễ tân tạo đơn (nếu walk-in); NULL nếu khách tự đặt |
| `booking_channel` | VARCHAR(30) | NN, DF 'WEBSITE' | `bookingChannel` | `WEBSITE`, `DIRECT`, `PHONE`, `OTA` |
| `check_in_date` | DATE | NN | `checkInDate` | Ngày nhận phòng dự kiến |
| `check_out_date` | DATE | NN | `checkOutDate` | Ngày trả phòng dự kiến |
| `total_amount` | DECIMAL(12, 2) | NN, DF 0.00 | `totalAmount` | Tổng tiền dự kiến ban đầu (VNĐ) |
| `deposit_amount` | DECIMAL(12, 2) | DF 0.00 | `depositAmount` | Số tiền cọc (mặc định 50% với đơn online) |
| `applied_vip_rank` | VARCHAR(20) | NULL | `appliedVipRank` | Hạng VIP áp dụng tại thời điểm đặt |
| `tier_discount_percent` | DECIMAL(5, 2) | DF 0.00 | `tierDiscountPercent` | % chiết khấu theo hạng VIP |
| `tier_discount_amount` | DECIMAL(12, 2) | DF 0.00 | `tierDiscountAmount` | Số tiền giảm theo hạng VIP |
| `points_used` | INT | DF 0 | `pointsUsed` | Số điểm thưởng quy đổi trên đơn |
| `points_discount_amount` | DECIMAL(12, 2) | DF 0.00 | `pointsDiscountAmount` | Số tiền giảm từ điểm thưởng |
| `seasonal_discount_blocked` | BOOLEAN | DF FALSE | `seasonalDiscountBlocked` | Có chặn giảm giá VIP do trùng bảng giá mùa vụ không |
| `seasonal_bonus_points` | INT | DF 0 | `seasonalBonusPoints` | Điểm thưởng bù khi trùng mùa cao điểm |
| `service_credit_granted` | DECIMAL(12, 2) | DF 0.00 | `serviceCreditGranted` | Tín dụng dịch vụ được cấp theo hạng VIP |
| `flexible_hours_granted` | INT | DF 0 | `flexibleHoursGranted` | Số giờ nhận/trả phòng linh hoạt theo hạng VIP |
| `upgrade_eligible` | BOOLEAN | DF FALSE | `upgradeEligible` | Đủ điều kiện ưu tiên nâng hạng phòng |
| `requested_perks` | VARCHAR(500) | NULL | `requestedPerks` | Các quyền lợi khách chọn khi đặt |
| `points_reserved` | BOOLEAN | DF FALSE | `pointsReserved` | Điểm đã được tạm giữ (hoàn nếu quá hạn 15p) |
| `loyalty_rewarded` | BOOLEAN | DF FALSE | `loyaltyRewarded` | Đã cộng điểm thưởng sau lưu trú chưa |
| `status` | VARCHAR(30) | NN, DF 'PENDING' | `status` | `PENDING`, `CONFIRMED`, `CHECKED_IN`, `CHECKED_OUT`, `CANCELLED` |
| `payment_locked` | BOOLEAN | DF FALSE | `paymentLocked` | Cờ khóa phòng tạm trong 15 phút chờ thanh toán PayOS |
| `hold_expires_at` | TIMESTAMP | NULL | `holdExpiresAt` | Mốc hết hạn giữ chỗ 15 phút |
| `payos_order_code` | BIGINT | NULL | `payosOrderCode` | Mã đơn thanh toán gửi sang PayOS |
| `payos_payment_link_id` | VARCHAR(120) | NULL | `payosPaymentLinkId` | ID liên kết thanh toán PayOS |
| `payos_checkout_url` | VARCHAR(500) | NULL | `payosCheckoutUrl` | URL cổng thanh toán PayOS |
| `payos_qr_code` | TEXT | NULL | `payosQrCode` | Chuỗi dữ liệu mã VietQR từ PayOS |
| `notes` | TEXT | NULL | `notes` | Yêu cầu đặc biệt của khách hàng |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Thời điểm tạo phiếu |
| `updated_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `updatedAt` | Thời điểm cập nhật cuối |

---

### 13. `booking_details` (Chi tiết phân bổ phòng đặt)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính chi tiết đặt |
| `booking_id` | BIGINT | FK→bookings.id, NN | `bookingId` | Thuộc phiếu đặt phòng nào |
| `room_id` | BIGINT | FK→rooms.id, NN | `roomId` | Gán cho phòng vật lý cụ thể nào |
| `actual_check_in` | TIMESTAMP | NULL | `actualCheckIn` | Thời điểm thực tế làm thủ tục nhận phòng |
| `actual_check_out`| TIMESTAMP | NULL | `actualCheckOut` | Thời điểm thực tế làm thủ tục trả phòng |
| `price_per_night` | DECIMAL(12, 2) | NN | `pricePerNight` | Giá chốt phòng theo đêm tại thời điểm đặt |
| `num_guests` | INT | NN, DF 1 | `numGuests` | Số lượng khách thực tế ở phòng này |
| `status` | VARCHAR(30) | NN, DF 'BOOKED' | `status` | `BOOKED`, `CHECKED_IN`, `CHECKED_OUT`, `CANCELLED` |

---

### 14. `service_usages` (Ghi nhận sử dụng dịch vụ)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính lượt sử dụng dịch vụ |
| `booking_detail_id`| BIGINT | FK→booking_details.id, NN | `bookingDetailId` | Phát sinh tại phòng lưu trú nào |
| `service_id` | BIGINT | FK→hotel_services.id, NN | `serviceId` | Sử dụng dịch vụ nào |
| `recorded_by_staff_id`| BIGINT | FK→accounts.id, NULL | `recordedByStaffId` | Nhân viên lễ tân/buồng phòng ghi nhận |
| `quantity` | INT | NN, DF 1 | `quantity` | Số lượng sử dụng |
| `unit_price` | DECIMAL(12, 2) | NN | `unitPrice` | Đơn giá tại thời điểm sử dụng |
| `total_price` | DECIMAL(12, 2) | NN | `totalPrice` | Thành tiền = `quantity` × `unit_price` |
| `used_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `usedAt` | Thời điểm sử dụng dịch vụ |

---

### 15. `invoices` (Hóa đơn thanh toán)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính hóa đơn |
| `invoice_number` | VARCHAR(30) | UK, NN | `invoiceNumber` | Số hóa đơn duy nhất (vd: `INV-202611-0012`) |
| `booking_id` | BIGINT | FK→bookings.id, UK, NN | `bookingId` | Mỗi booking gắn với đúng 1 hóa đơn tổng |
| `room_charge` | DECIMAL(12, 2) | NN, DF 0.00 | `roomCharge` | Tổng tiền phòng |
| `service_charge` | DECIMAL(12, 2) | NN, DF 0.00 | `serviceCharge` | Tổng tiền dịch vụ phát sinh |
| `discount_amount`| DECIMAL(12, 2) | DF 0.00 | `discountAmount` | Số tiền giảm trừ khuyến mãi / VIP |
| `service_credit_applied`| DECIMAL(12, 2) | DF 0.00 | `serviceCreditApplied` | Số tiền tín dụng dịch vụ VIP đã khấu trừ |
| `deposit_deducted`| DECIMAL(12, 2) | DF 0.00 | `depositDeducted` | Tiền cọc đã khấu trừ |
| `total_amount` | DECIMAL(12, 2) | NN | `totalAmount` | Tổng cộng phải thanh toán sau giảm trừ |
| `vat_percent` | DECIMAL(5, 2) | DF 0.00 | `vatPercent` | Tỷ lệ thuế VAT cấu hình (`app.invoice.vat-percent`) |
| `vat_amount` | DECIMAL(12, 2) | DF 0.00 | `vatAmount` | Tiền thuế VAT tương ứng |
| `remaining_amount`| DECIMAL(12, 2) | NN | `remainingAmount` | Số tiền còn lại cần thanh toán khi check-out |
| `status` | VARCHAR(30) | NN, DF 'UNPAID' | `status` | `UNPAID`, `PARTIALLY_PAID`, `PAID`, `CANCELLED` |
| `issued_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `issuedAt` | Thời điểm xuất hóa đơn |
| `closed_at` | TIMESTAMP | NULL | `closedAt` | Thời điểm thanh toán hoàn tất và đóng hóa đơn |
| `created_by_staff_id`| BIGINT | FK→accounts.id, NULL | `createdByStaffId` | Nhân viên thu ngân xuất hóa đơn |

---

### 16. `payments` (Lịch sử giao dịch thanh toán)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính giao dịch |
| `invoice_id` | BIGINT | FK→invoices.id, NN | `invoiceId` | Thuộc hóa đơn nào |
| `amount` | DECIMAL(12, 2) | NN | `amount` | Số tiền giao dịch (VNĐ) |
| `payment_method` | VARCHAR(30) | NN | `paymentMethod` | `CASH`, `BANK_TRANSFER`, `CREDIT_CARD`, `PAYOS` |
| `transaction_type` | VARCHAR(30) | NN | `transactionType` | `DEPOSIT` (đặt cọc), `FINAL_PAYMENT` (tất toán), `REFUND` (hoàn cọc) |
| `transaction_code` | VARCHAR(100) | NULL | `transactionCode` | Mã giao dịch cổng thanh toán / ngân hàng |
| `payment_status` | VARCHAR(30) | NN, DF 'SUCCESS' | `paymentStatus` | `SUCCESS`, `FAILED`, `PENDING` |
| `payment_time` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `paymentTime` | Thời điểm giao dịch thành công |
| `received_by_staff_id`| BIGINT | FK→accounts.id, NULL | `receivedByStaffId` | Thu ngân nhận tiền mặt / kiểm tra chuyển khoản |

---

### 17. `reviews` (Đánh giá sau lưu trú)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính đánh giá |
| `booking_id` | BIGINT | FK→bookings.id, UK, NN | `bookingId` | Mỗi booking hoàn tất chỉ được đánh giá 1 lần duy nhất |
| `customer_id` | BIGINT | FK→customers.id, NN | `customerId` | Khách hàng thực hiện đánh giá |
| `room_type_id` | BIGINT | FK→room_types.id, NN | `roomTypeId` | Hạng phòng được đánh giá |
| `rating_stars` | INT | NN | `ratingStars` | Số sao đánh giá (1 đến 5 sao) |
| `comment_text` | TEXT | NULL | `commentText` | Nội dung nhận xét, góp ý |
| `image_urls` | TEXT | NULL | `imageUrls` | Danh sách URL ảnh thực tế đính kèm (Cloudinary) |
| `status` | VARCHAR(30) | NN, DF 'APPROVED' | `status` | `PENDING`, `APPROVED`, `HIDDEN` |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Thời điểm gửi đánh giá |

---

### 18. `wishlists` (Danh sách phòng yêu thích)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính bản ghi lưu yêu thích |
| `customer_id` | BIGINT | FK→customers.id, NN | `customerId` | Khách hàng yêu thích |
| `room_type_id` | BIGINT | FK→room_types.id, NN | `roomTypeId` | Hạng phòng được yêu thích |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Ngày thêm vào danh sách yêu thích |
| - | - | UK(`customer_id`, `room_type_id`) | - | Một khách hàng không thể thêm trùng lặp cùng 1 hạng phòng |

---

### 19. `membership_tier_policies` (Chính sách hạng thành viên VIP — Chuỗi & Chi nhánh)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính chính sách |
| `policy_scope_key` | VARCHAR(80) | UK, NN | `policyScopeKey` | Khóa định danh phạm vi (vd: `CHAIN:GOLD` hoặc `BRANCH:1:GOLD`) |
| `branch_id` | BIGINT | FK→hotel_branches.id, NULL | `branchId` | NULL nếu là chính sách mặc định toàn chuỗi; có giá trị nếu chi nhánh ghi đè |
| `vip_rank` | VARCHAR(20) | NN | `vipRank` | `STANDARD`, `SILVER`, `GOLD`, `PLATINUM` |
| `tier_name` | VARCHAR(60) | NN | `tierName` | Tên hiển thị hạng thành viên |
| `min_total_spent` | DECIMAL(14, 2) | NN, DF 0.00 | `minTotalSpent` | Mức tổng chi tiêu tối thiểu đạt hạng |
| `discount_percent` | DECIMAL(5, 2) | NN, DF 0.00 | `discountPercent` | % giảm giá phòng tự động |
| `points_multiplier` | DECIMAL(4, 2) | NN, DF 1.00 | `pointsMultiplier` | Hệ số nhân điểm thưởng |
| `point_redeem_value_vnd` | INT | NN, DF 1000 | `pointRedeemValueVnd` | Giá trị quy đổi 1 điểm thưởng (VNĐ) |
| `redeem_max_percent` | INT | NN, DF 20 | `redeemMaxPercent` | Tỷ lệ tối đa tổng đơn được thanh toán bằng điểm (%) |
| `service_credit_amount` | DECIMAL(12, 2) | NN, DF 0.00 | `serviceCreditAmount` | Tín dụng dịch vụ tặng kèm mỗi lần lưu trú |
| `flexible_hours` | INT | NN, DF 0 | `flexibleHours` | Số giờ check-in sớm / check-out muộn linh hoạt |
| `allow_free_upgrade` | BOOLEAN | NN, DF FALSE | `allowFreeUpgrade` | Quyền ưu tiên nâng hạng phòng miễn phí nếu còn trống |
| `block_discount_on_seasonal` | BOOLEAN | NN, DF TRUE | `blockDiscountOnSeasonal` | Chặn chồng chiết khấu VIP khi áp dụng bảng giá mùa vụ |
| `seasonal_bonus_points` | INT | NN, DF 0 | `seasonalBonusPoints` | Điểm thưởng cộng thêm khi bị chặn giảm giá mùa vụ |
| `seasonal_bonus_credit` | DECIMAL(12, 2) | NN, DF 0.00 | `seasonalBonusCredit` | Tín dụng dịch vụ cộng thêm trong mùa cao điểm |
| `perk_summary` | VARCHAR(500) | NULL | `perkSummary` | Tóm tắt quyền lợi hiển thị trên giao diện |
| `is_active` | BOOLEAN | NN, DF TRUE | `isActive` | Trạng thái áp dụng chính sách |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Thời điểm tạo |
| `updated_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `updatedAt` | Thời điểm cập nhật |

---

### 20. `loyalty_transactions` (Lịch sử giao dịch điểm thưởng hội viên)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính giao dịch điểm |
| `customer_id` | BIGINT | FK→customers.id, NN | `customerId` | Khách hàng phát sinh giao dịch điểm |
| `booking_id` | BIGINT | FK→bookings.id, NULL | `bookingId` | Đơn đặt phòng liên quan (nếu có) |
| `branch_id` | BIGINT | FK→hotel_branches.id, NULL | `branchId` | Chi nhánh phát sinh |
| `transaction_type` | VARCHAR(30) | NN | `transactionType` | `EARN`, `REDEEM`, `REFUND`, `BONUS`, `ADJUST` |
| `points_delta` | INT | NN | `pointsDelta` | Biến động điểm (+/-) |
| `balance_after` | INT | NN | `balanceAfter` | Số dư điểm sau giao dịch |
| `amount_reference_vnd` | DECIMAL(12, 2) | DF 0.00 | `amountReferenceVnd` | Giá trị tiền quy chiếu (VNĐ) |
| `description` | VARCHAR(300) | NULL | `description` | Diễn giải giao dịch điểm |
| `created_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `createdAt` | Thời điểm phát sinh |

---

### 21. `newsletter_subscribers` (Đăng ký nhận bản tin ưu đãi)
| Column | Kiểu | Ràng buộc | Từ thuộc tính | Ghi chú |
|---|---|---|---|---|
| `id` | BIGINT | PK, AUTO_INCREMENT | `id` | Khóa chính |
| `email` | VARCHAR(150) | UK, NN | `email` | Địa chỉ email đăng ký nhận tin khuyến mãi |
| `is_active` | BOOLEAN | NN, DF TRUE | `isActive` | Trạng thái đang nhận bản tin |
| `subscribed_at` | TIMESTAMP | NN, DF CURRENT_TIMESTAMP | `subscribedAt` | Thời điểm đăng ký |

---

## Bước 3: Mapping Relationships (theo bội số)

| Class Diagram Relationship | Bội số | ERD Relationship | Cách ánh xạ khóa ngoại (FK) |
|---|:---:|---|---|
| **HotelBranch → Account** (`quản lý nhân sự`) | 1 – 0..* | `hotel_branches` 1:N `accounts` | FK `accounts.branch_id` trỏ `hotel_branches.id` (NULL đối với Admin và Customer) |
| **HotelBranch → RoomType** (`sở hữu`) | 1 – 1..* | `hotel_branches` 1:N `room_types` | FK `room_types.branch_id` trỏ `hotel_branches.id` |
| **HotelBranch → Room** (`quản lý phòng`) | 1 – 1..* | `hotel_branches` 1:N `rooms` | FK `rooms.branch_id` trỏ `hotel_branches.id` |
| **HotelBranch → PriceList** (`áp dụng giá`) | 1 – 0..* | `hotel_branches` 1:N `price_lists` | FK `price_lists.branch_id` trỏ `hotel_branches.id` |
| **HotelBranch → HotelService** (`cung cấp dịch vụ`) | 1 – 0..* | `hotel_branches` 1:N `hotel_services` | FK `hotel_services.branch_id` trỏ `hotel_branches.id` |
| **HotelBranch → Booking** (`tiếp nhận đơn`) | 1 – 0..* | `hotel_branches` 1:N `bookings` | FK `bookings.branch_id` trỏ `hotel_branches.id` |
| **Account → Customer** (`liên kết tài khoản`) | 1 – 0..1 | `accounts` 1:1 `customers` (optional) | FK `customers.account_id` trỏ `accounts.id` (UK trên `account_id`) |
| **RoomType → Room** (`phân loại phòng`) | 1 – 1..* | `room_types` 1:N `rooms` | FK `rooms.room_type_id` trỏ `room_types.id` |
| **RoomType → RoomImage** (`có bộ sưu tập ảnh`) | 1 – 0..* | `room_types` 1:N `room_images` | FK `room_images.room_type_id` trỏ `room_types.id` |
| **RoomType ↔ Amenity** (`gán tiện nghi`) | N – M | `room_types` N:M `amenities` | Bảng nối `room_type_amenities` (Composite PK: `room_type_id`, `amenity_id`) |
| **RoomType → PriceList** (`thiết lập giá mùa vụ`) | 1 – 0..* | `room_types` 1:N `price_lists` | FK `price_lists.room_type_id` trỏ `room_types.id` |
| **ServiceCategory → HotelService** (`phân nhóm`) | 1 – 0..* | `service_categories` 1:N `hotel_services` | FK `hotel_services.category_id` trỏ `service_categories.id` |
| **Customer → Booking** (`thực hiện đặt phòng`) | 1 – 0..* | `customers` 1:N `bookings` | FK `bookings.customer_id` trỏ `customers.id` |
| **Customer ↔ RoomType** (`lưu yêu thích`) | N – M | `customers` N:M `room_types` | Bảng nối `wishlists` (Surrogate PK `id`, UK trên `customer_id`, `room_type_id`) |
| **Customer → Review** (`viết nhận xét`) | 1 – 0..* | `customers` 1:N `reviews` | FK `reviews.customer_id` trỏ `customers.id` |
| **RoomType → Review** (`được đánh giá`) | 1 – 0..* | `room_types` 1:N `reviews` | FK `reviews.room_type_id` trỏ `room_types.id` |
| **Booking → BookingDetail** (`bao gồm phòng cụ thể`) | 1 – 1..* | `bookings` 1:N `booking_details` | FK `booking_details.booking_id` trỏ `bookings.id` |
| **Room → BookingDetail** (`phục vụ lượt lưu trú`) | 1 – 0..* | `rooms` 1:N `booking_details` | FK `booking_details.room_id` trỏ `rooms.id` |
| **BookingDetail → ServiceUsage** (`sử dụng dịch vụ`) | 1 – 0..* | `booking_details` 1:N `service_usages` | FK `service_usages.booking_detail_id` trỏ `booking_details.id` |
| **HotelService → ServiceUsage** (`được tiêu dùng`) | 1 – 0..* | `hotel_services` 1:N `service_usages` | FK `service_usages.service_id` trỏ `hotel_services.id` |
| **Booking → Invoice** (`xuất hóa đơn tài chính`) | 1 – 1 | `bookings` 1:1 `invoices` | FK `invoices.booking_id` trỏ `bookings.id` (UK trên `booking_id`) |
| **Invoice → Payment** (`giao dịch thanh toán`) | 1 – 0..* | `invoices` 1:N `payments` | FK `payments.invoice_id` trỏ `invoices.id` |
| **Booking → Review** (`đánh giá sau khi ở`) | 1 – 0..1 | `bookings` 1:1 `reviews` (optional) | FK `reviews.booking_id` trỏ `bookings.id` (UK trên `booking_id`) |
| **Audit: Account → Booking** (`lễ tân tạo đơn`) | 1 – 0..* | `accounts` 1:N `bookings` | FK `bookings.created_by_staff_id` trỏ `accounts.id` (nullable) |
| **Audit: Account → ServiceUsage** (`ghi nhận dịch vụ`) | 1 – 0..* | `accounts` 1:N `service_usages` | FK `service_usages.recorded_by_staff_id` trỏ `accounts.id` (nullable) |
| **Audit: Account → Invoice** (`lập hóa đơn`) | 1 – 0..* | `accounts` 1:N `invoices` | FK `invoices.created_by_staff_id` trỏ `accounts.id` (nullable) |
| **Audit: Account → Payment** (`thu ngân nhận tiền`) | 1 – 0..* | `accounts` 1:N `payments` | FK `payments.received_by_staff_id` trỏ `accounts.id` (nullable) |
| **HotelBranch → MembershipTierPolicy** (`ghi đè chính sách VIP`) | 0..1 – 0..* | `hotel_branches` 1:N `membership_tier_policies` (optional) | FK `membership_tier_policies.branch_id` trỏ `hotel_branches.id` (NULL với chính sách toàn chuỗi) |
| **Customer → LoyaltyTransaction** (`tích/đổi điểm`) | 1 – 0..* | `customers` 1:N `loyalty_transactions` | FK `loyalty_transactions.customer_id` trỏ `customers.id` |
| **Booking → LoyaltyTransaction** (`giao dịch điểm theo đơn`) | 0..1 – 0..* | `bookings` 1:N `loyalty_transactions` (optional) | FK `loyalty_transactions.booking_id` trỏ `bookings.id` (nullable) |
| **HotelBranch → LoyaltyTransaction** (`chi nhánh phát sinh điểm`) | 0..1 – 0..* | `hotel_branches` 1:N `loyalty_transactions` (optional) | FK `loyalty_transactions.branch_id` trỏ `hotel_branches.id` (nullable) |
| **NewsletterSubscriber** (`bản tin độc lập`) | - | bảng độc lập | Không gắn FK vào `accounts`/`customers` |

### Nguyên tắc ánh xạ chuẩn:
1. **Quan hệ 1 – N:** Luôn đặt thuộc tính Khóa ngoại (FK) tại bảng nằm ở phía **N (nhiều)**.
2. **Quan hệ 1 – 1:** Đặt thuộc tính Khóa ngoại (FK) tại bảng phụ thuộc nghiệp vụ và bắt buộc gán ràng buộc **`UNIQUE`** (vd: `invoices.booking_id` trỏ về `bookings.id`, `reviews.booking_id` trỏ về `bookings.id`).
3. **Quan hệ 1 – 0..1 (Optional 1–1):** Đặt thuộc tính Khóa ngoại nullable kèm ràng buộc **`UNIQUE`** (vd: `customers.account_id` trỏ về `accounts.id`).
4. **Quan hệ N – M:** Phải tạo một **bảng nối (associative/junction table)** chứa 2 FK tham chiếu về 2 bảng gốc:
   - Với `room_type_amenities`: Sử dụng Khóa chính phức hợp `PRIMARY KEY (room_type_id, amenity_id)`.
   - Với `wishlists`: Sử dụng Khóa chính đơn surrogate `id BIGINT` kết hợp ràng buộc duy nhất `UNIQUE (customer_id, room_type_id)` để dễ dàng truy vấn JPA/Hibernate.

---

## Bước 4: Xử lý các trường hợp đặc biệt

| Trường hợp | Giải pháp thiết kế & Xử lý kỹ thuật |
|---|---|
| **Mô hình chuỗi đa chi nhánh (Multi-Branch Partitioning)** | Cột `branch_id` xuất hiện xuyên suốt các bảng vận hành (`room_types`, `rooms`, `price_lists`, `hotel_services`, `bookings`). Tài khoản cấp chuỗi (Super Admin) có `accounts.branch_id = NULL` để quản trị toàn hệ thống; nhân sự chi nhánh (Manager, Receptionist, Housekeeper) có `branch_id` cố định để phân quyền giới hạn dữ liệu. |
| **Tách biệt Khách vãng lai và Thành viên Web** | Cho phép khách vãng lai đặt phòng trực tiếp tại quầy mà không cần tài khoản online bằng cách để cột `customers.account_id` là `NULL`. Khi khách tự đăng ký tài khoản qua website, một bản ghi `accounts` được tạo đồng thời liên kết với `customers` thông qua `account_id` (ràng buộc `UNIQUE`). |
| **Ràng buộc duy nhất theo phạm vi chi nhánh (Scoped Uniqueness)** | Tránh xung đột mã định danh nội bộ bằng các ràng buộc phức hợp: `UNIQUE(branch_id, type_code)` trên loại phòng; `UNIQUE(branch_id, room_number)` trên phòng vật lý; `UNIQUE(branch_id, service_code)` trên dịch vụ khách sạn. |
| **Khóa chính phức hợp (Composite PK)** | Áp dụng cho bảng nối danh mục tĩnh `room_type_amenities(room_type_id, amenity_id)` giúp tối ưu dung lượng index và loại bỏ hoàn toàn khả năng trùng lặp tiện nghi của loại phòng. |
| **Quan hệ hóa đơn duy nhất (Strict 1–1 Booking–Invoice)** | Mỗi đơn đặt phòng chỉ có đúng một hóa đơn tài chính duy nhất trong suốt chu kỳ sống. Đảm bảo bằng `UNIQUE(booking_id)` trên bảng `invoices`. Toàn bộ các lần đóng tiền (cọc, tất toán, phụ phí) được lưu theo quan hệ 1–N giữa `invoices` và `payments`. |
| **Khống chế đánh giá đơn lẻ (One-Review-Per-Stay)** | Khách hàng chỉ được phép đánh giá một lần duy nhất cho mỗi đơn đặt phòng đã hoàn tất (`status = 'CHECKED_OUT'`). Được bảo đảm ở tầng cơ sở dữ liệu qua ràng buộc `UNIQUE(booking_id)` trên bảng `reviews`. |
| **Chính sách toàn vẹn dữ liệu khóa ngoại (ON DELETE Rules)** | - `CASCADE`: Tự động dọn dẹp các bảng phụ thuộc khi dữ liệu cha bị xóa (`booking_details` theo `bookings`, `service_usages` theo `booking_details`, `room_images` và `room_type_amenities` theo `room_types`).<br>- `RESTRICT`: Nghiêm cấm xóa dữ liệu quan trọng đã phát sinh liên kết nghiệp vụ (`bookings`, `invoices`, `payments`, `rooms` khi đã có đơn đặt).<br>- `SET NULL`: Giữ nguyên chứng từ lịch sử khi tài khoản nhân viên bị dọn dẹp (`created_by_staff_id`, `received_by_staff_id`, `recorded_by_staff_id`). |
| **Tối ưu hóa chỉ mục hiệu năng (Performance Indexes)** | - `idx_rooms_branch_status`: Tối ưu hóa truy vấn sơ đồ phòng trực quan (Realtime Room Grid) theo chi nhánh và trạng thái.<br>- `idx_bookings_branch_dates`: Tăng tốc kiểm tra xung đột phòng và kiểm tra phòng trống theo khoảng thời gian `check_in_date` → `check_out_date`.<br>- `idx_bookings_status`: Lọc danh sách đơn đặt theo trạng thái (`PENDING`, `CONFIRMED`, `CHECKED_IN`).<br>- `idx_invoices_status_date`: Tăng tốc xuất báo cáo doanh thu theo trạng thái thanh toán và ngày xuất hóa đơn. |

---

## Bước 5: ERD Diagram (Mermaid)

```mermaid
erDiagram
    HOTEL_BRANCHES ||--o{ ACCOUNTS : "thuộc chi nhánh"
    HOTEL_BRANCHES ||--|{ ROOM_TYPES : "sở hữu"
    HOTEL_BRANCHES ||--|{ ROOMS : "quản lý"
    HOTEL_BRANCHES ||--o{ PRICE_LISTS : "áp dụng giá"
    HOTEL_BRANCHES ||--o{ HOTEL_SERVICES : "cung cấp"
    HOTEL_BRANCHES ||--o{ BOOKINGS : "tiếp nhận"

    ACCOUNTS ||--o| CUSTOMERS : "liên kết hồ sơ"
    ACCOUNTS ||--o{ BOOKINGS : "lễ tân tạo đơn"
    ACCOUNTS ||--o{ SERVICE_USAGES : "nhân viên ghi nhận"
    ACCOUNTS ||--o{ INVOICES : "thu ngân xuất"
    ACCOUNTS ||--o{ PAYMENTS : "thu ngân nhận tiền"

    CUSTOMERS ||--o{ BOOKINGS : "đặt phòng"
    CUSTOMERS ||--o{ WISHLISTS : "lưu yêu thích"
    CUSTOMERS ||--o{ REVIEWS : "viết nhận xét"

    ROOM_TYPES ||--|{ ROOMS : "phân loại"
    ROOM_TYPES ||--o{ ROOM_IMAGES : "chứa ảnh"
    ROOM_TYPES ||--o{ PRICE_LISTS : "định giá"
    ROOM_TYPES ||--o{ ROOM_TYPE_AMENITIES : "gồm"
    AMENITIES ||--o{ ROOM_TYPE_AMENITIES : "gán vào"
    ROOM_TYPES ||--o{ WISHLISTS : "được yêu thích"
    ROOM_TYPES ||--o{ REVIEWS : "nhận đánh giá"

    SERVICE_CATEGORIES ||--o{ HOTEL_SERVICES : "phân loại"

    BOOKINGS ||--|{ BOOKING_DETAILS : "bao gồm"
    ROOMS ||--o{ BOOKING_DETAILS : "phục vụ"
    BOOKINGS ||--|| INVOICES : "quyết toán bằng"
    BOOKINGS ||--o| REVIEWS : "được đánh giá"

    BOOKING_DETAILS ||--o{ SERVICE_USAGES : "phát sinh dịch vụ"
    HOTEL_SERVICES ||--o{ SERVICE_USAGES : "được tiêu dùng"

    INVOICES ||--o{ PAYMENTS : "giao dịch thanh toán"

    HOTEL_BRANCHES |o--o{ MEMBERSHIP_TIER_POLICIES : "ghi đè chính sách VIP"
    CUSTOMERS ||--o{ LOYALTY_TRANSACTIONS : "tích và đổi điểm"
    BOOKINGS |o--o{ LOYALTY_TRANSACTIONS : "phát sinh điểm"
    HOTEL_BRANCHES |o--o{ LOYALTY_TRANSACTIONS : "tại chi nhánh"

    HOTEL_BRANCHES {
        bigint id PK
        varchar branch_code UK
        varchar branch_name
        varchar address
        varchar city
        varchar phone
        varchar email
        varchar image_url
        int star_rating
        text description
        boolean is_active
        timestamp created_at
        timestamp updated_at
    }

    ACCOUNTS {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar full_name
        varchar email UK
        varchar phone
        varchar role
        bigint branch_id FK
        varchar avatar_url
        boolean is_active
        varchar confirmation_token
        timestamp confirmation_token_expires_at
        timestamp created_at
        timestamp updated_at
    }

    CUSTOMERS {
        bigint id PK
        bigint account_id FK "UK"
        varchar full_name
        varchar identity_card UK
        varchar phone
        varchar email
        varchar address
        varchar vip_rank
        text notes
        timestamp created_at
        timestamp updated_at
    }

    AMENITIES {
        bigint id PK
        varchar amenity_code UK
        varchar amenity_name
        varchar icon_class
        varchar description
        boolean is_active
    }

    ROOM_TYPES {
        bigint id PK
        bigint branch_id FK
        varchar type_code
        varchar type_name
        int max_capacity
        int num_beds
        decimal base_price
        int area_m2
        text description
        boolean is_active
        timestamp created_at
        timestamp updated_at
    }

    ROOM_TYPE_AMENITIES {
        bigint room_type_id PK,FK
        bigint amenity_id PK,FK
    }

    ROOMS {
        bigint id PK
        bigint branch_id FK
        bigint room_type_id FK
        varchar room_number
        int floor_num
        varchar status
        varchar cleaning_status
        varchar description
        timestamp created_at
        timestamp updated_at
    }

    ROOM_IMAGES {
        bigint id PK
        bigint room_type_id FK
        varchar image_url
        varchar cloudinary_public_id
        boolean is_primary
        varchar caption
        int display_order
    }

    PRICE_LISTS {
        bigint id PK
        bigint branch_id FK
        bigint room_type_id FK
        varchar price_name
        date start_date
        date end_date
        decimal price
        boolean is_active
        timestamp created_at
    }

    SERVICE_CATEGORIES {
        bigint id PK
        varchar category_name
        varchar description
    }

    HOTEL_SERVICES {
        bigint id PK
        bigint branch_id FK
        bigint category_id FK
        varchar service_code
        varchar service_name
        varchar unit
        decimal unit_price
        boolean is_active
    }

    BOOKINGS {
        bigint id PK
        varchar booking_code UK
        bigint branch_id FK
        bigint customer_id FK
        bigint created_by_staff_id FK
        varchar booking_channel
        date check_in_date
        date check_out_date
        decimal total_amount
        decimal deposit_amount
        varchar status
        text notes
        timestamp created_at
        timestamp updated_at
    }

    BOOKING_DETAILS {
        bigint id PK
        bigint booking_id FK
        bigint room_id FK
        timestamp actual_check_in
        timestamp actual_check_out
        decimal price_per_night
        int num_guests
        varchar status
    }

    SERVICE_USAGES {
        bigint id PK
        bigint booking_detail_id FK
        bigint service_id FK
        bigint recorded_by_staff_id FK
        int quantity
        decimal unit_price
        decimal total_price
        timestamp used_at
    }

    INVOICES {
        bigint id PK
        varchar invoice_number UK
        bigint booking_id FK "UK"
        decimal room_charge
        decimal service_charge
        decimal discount_amount
        decimal deposit_deducted
        decimal total_amount
        decimal remaining_amount
        varchar status
        timestamp issued_at
        timestamp closed_at
        bigint created_by_staff_id FK
    }

    PAYMENTS {
        bigint id PK
        bigint invoice_id FK
        decimal amount
        varchar payment_method
        varchar transaction_type
        varchar transaction_code
        varchar payment_status
        timestamp payment_time
        bigint received_by_staff_id FK
    }

    REVIEWS {
        bigint id PK
        bigint booking_id FK "UK"
        bigint customer_id FK
        bigint room_type_id FK
        int rating_stars
        text comment_text
        text image_urls
        varchar status
        timestamp created_at
    }

    WISHLISTS {
        bigint id PK
        bigint customer_id FK
        bigint room_type_id FK
        timestamp created_at
    }

    MEMBERSHIP_TIER_POLICIES {
        bigint id PK
        varchar policy_scope_key UK
        bigint branch_id FK
        varchar vip_rank
        varchar tier_name
        decimal min_total_spent
        decimal discount_percent
        decimal points_multiplier
        int point_redeem_value_vnd
        int redeem_max_percent
        decimal service_credit_amount
        int flexible_hours
        boolean allow_free_upgrade
        boolean block_discount_on_seasonal
        boolean is_active
        timestamp created_at
        timestamp updated_at
    }

    LOYALTY_TRANSACTIONS {
        bigint id PK
        bigint customer_id FK
        bigint booking_id FK
        bigint branch_id FK
        varchar transaction_type
        int points_delta
        int balance_after
        decimal amount_reference_vnd
        varchar description
        timestamp created_at
    }

    NEWSLETTER_SUBSCRIBERS {
        bigint id PK
        varchar email UK
        boolean is_active
        timestamp subscribed_at
    }
```

> **Quy ước ký hiệu trong sơ đồ quan hệ Mermaid:**
> - `||--|{`: Quan hệ Một - Bắt buộc Có Nhiều (1 to 1..*)
> - `||--o{`: Quan hệ Một - Có Thể Có Nhiều (1 to 0..*)
> - `||--||`: Quan hệ Một - Đúng Một Bắt Buộc (1 to 1)
> - `||--o|`: Quan hệ Một - Có Thể Có Một (Optional 1 to 0..1)
> - `PK`: Primary Key (Khóa chính)
> - `FK`: Foreign Key (Khóa ngoại)
> - `UK`: Unique Key (Khóa duy nhất)
