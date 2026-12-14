# REST API & WebSocket Specification - UTEHotel Management System

Tài liệu đặc tả toàn bộ hệ thống giao tiếp **REST API** (`/api/**`) và **WebSocket STOMP** (`/ws`) cho hệ thống website quản lý chuỗi khách sạn **UTEHotel** (Backend Spring Boot 3.3, Spring Security JWT, Thymeleaf AJAX, SockJS). 

Tài liệu này đóng vai trò là bản **"Hợp đồng Giao tiếp" (API Contract)** giữa đội ngũ phát triển Backend và Frontend, đồng thời làm cơ sở kiểm thử tự động (Postman / REST Assured / Integration Test).

---

## 1. Tiêu Chuẩn & Quy Ước Chung (General Conventions)

### 1.1 Base URL & Content-Type
- **Base URL:** `http://localhost:8080/api`
- **Content-Type:** `application/json; charset=UTF-8` (Trừ các endpoint upload file sử dụng `multipart/form-data`)

### 1.2 Cơ Chế Xác Thực (Authentication & Authorization)
- **Header xác thực:** `Authorization: Bearer <JWT_ACCESS_TOKEN>` (cho AJAX / REST API / Mobile).
- **Cookie dự phòng:** Trình duyệt web tự động đính kèm Cookie `ACCESS_TOKEN` (HttpOnly, Secure, SameSite=Lax) phục vụ các view Thymeleaf và server-rendered actions.
- **Phân quyền (RBAC):**
  - `ROLE_ADMIN`: Quản trị viên cấp chuỗi (toàn quyền hệ thống).
  - `ROLE_MANAGER`: Quản lý chi nhánh (dữ liệu gắn với `branch_id`).
  - `ROLE_RECEPTIONIST`: Lễ tân chi nhánh (sơ đồ phòng, check-in, check-out, hóa đơn).
  - `ROLE_HOUSEKEEPER`: Nhân viên buồng phòng (cập nhật trạng thái dọn dẹp).
  - `ROLE_CUSTOMER`: Khách hàng thành viên đã đăng ký.
  - `PermitAll`: Khách vãng lai (Guest) tra cứu công khai.

---

### 1.3 Cấu Trúc Dữ Liệu Phản Hồi Chuẩn (Response Envelope)

#### Phản hồi Thành Công (`ApiResponse<T>`):
```json
{
  "success": true,
  "message": "Xử lý thành công",
  "data": { ... },
  "timestamp": "2026-11-13T23:45:00"
}
```

#### Phản hồi Lỗi Nghiệp Vụ & Validation (`ApiErrorResponse`):
```json
{
  "success": false,
  "message": "Dữ liệu gửi lên không hợp lệ",
  "errorCode": "VALIDATION_FAILED",
  "errors": [
    {
      "field": "checkInDate",
      "rejectedValue": "2026-11-10",
      "message": "Ngày nhận phòng không được ở trong quá khứ"
    }
  ],
  "timestamp": "2026-11-13T23:45:00"
}
```

---

## 2. Danh Mục Các Endpoint REST API

---

### Group 1: Xác Thực & Tài Khoản (Authentication & Account - `AUTH`)
Base Path: `/api/auth`

#### 1.1 `POST /api/auth/register` - Đăng ký tài khoản thành viên
- **Quyền truy cập:** Public (`PermitAll`)
- **Nguồn truy vết:** `UC01`, `AUTH01`, `REQ-001`
- **Request Body:**
```json
{
  "fullName": "Nguyễn Văn Tuấn",
  "username": "tuannv",
  "email": "tuan.nguyen@gmail.com",
  "phone": "0912345678",
  "password": "123456",
  "confirmPassword": "123456"
}
```
- **Responses:**
  - `201 Created`: Tạo tài khoản và hồ sơ `Customer` thành công.
  - `400 Bad Request`: Validation lỗi hoặc mật khẩu xác nhận không khớp.
  - `409 Conflict`: `username` hoặc `email` đã tồn tại trong hệ thống.

---

#### 1.2 `POST /api/auth/login` - Đăng nhập hệ thống
- **Quyền truy cập:** Public (`PermitAll`)
- **Nguồn truy vết:** `UC02`, `AUTH02`, `REQ-002`
- **Request Body:**
```json
{
  "usernameOrEmail": "customer1",
  "password": "123456",
  "rememberMe": true
}
```
- **Responses:**
  - `200 OK`:
```json
{
  "success": true,
  "message": "Đăng nhập thành công",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "user": {
      "id": 10,
      "username": "tuannv",
      "fullName": "Nguyễn Văn Tuấn",
      "email": "tuan.nguyen@gmail.com",
      "role": "ROLE_CUSTOMER",
      "branchId": null
    }
  }
}
```
  - `401 Unauthorized`: Sai tên đăng nhập hoặc mật khẩu.
  - `403 Forbidden`: Tài khoản đang bị khóa (`isActive = false`).

---

#### 1.3 `POST /api/auth/logout` - Đăng xuất
- **Quyền truy cập:** Authenticated
- **Nguồn truy vết:** `UC03`, `REQ-003`
- **Responses:**
  - `200 OK`: Xóa cookie `ACCESS_TOKEN` và thu hồi phiên.

---

#### 1.4 `GET /api/auth/me` - Lấy thông tin tài khoản đang đăng nhập
- **Quyền truy cập:** Authenticated
- **Nguồn truy vết:** `UC11`, `AUTH04`, `REQ-012`
- **Responses:**
  - `200 OK`: Trả về chi tiết Account + thông tin Customer/Nhân sự đi kèm.

---

#### 1.5 `PUT /api/auth/profile` & `POST /api/auth/avatar` - Cập nhật hồ sơ cá nhân & Ảnh đại diện
- **Quyền truy cập:** Authenticated
- **Nguồn truy vết:** `UC11`, `UC30`, `AUTH04`, `REQ-012`
- **Request Body (`PUT /api/auth/profile`):**
```json
{
  "fullName": "Nguyễn Văn Tuấn",
  "phone": "0912345678",
  "identityCard": "079090001234",
  "address": "123 Võ Văn Ngân, TP. Thủ Đức, TP.HCM",
  "avatarUrl": "https://res.cloudinary.com/utehotel/avatar1.jpg"
}
```
- **Responses:**
  - `200 OK`: Cập nhật thành công (`POST /api/auth/avatar` nhận `multipart/form-data` tải ảnh lên Cloudinary / `/uploads/**`).
  - `400 Bad Request`: Dữ liệu hoặc CCCD không đúng định dạng.

---

#### 1.6 `PUT /api/auth/change-password` - Đổi mật khẩu
- **Quyền truy cập:** Authenticated
- **Nguồn truy vết:** `UC12`, `AUTH04`, `REQ-013`
- **Request Body:**
```json
{
  "currentPassword": "123456",
  "newPassword": "NewPassword@456",
  "confirmNewPassword": "NewPassword@456"
}
```
- **Responses:**
  - `200 OK`: Đổi mật khẩu thành công.
  - `400 Bad Request`: Mật khẩu hiện tại không đúng.

---

#### 1.7 `GET /api/auth/confirm`, `POST /api/auth/forgot-password` & `POST /api/auth/reset-password` - Xác nhận tài khoản & Khôi phục mật khẩu OTP
- **Quyền truy cập:** Public (`PermitAll`)
- **Nguồn truy vết:** `UC01`, `UC04`, `UC31`, `AUTH03`, `REQ-001`, `REQ-004`
- **Mô tả:**
  - `GET /api/auth/confirm?token=...`: Kích hoạt tài khoản qua token email đăng ký.
  - `POST /api/auth/forgot-password`: Gửi mã OTP đặt lại mật khẩu có hiệu lực 15 phút về email.
  - `POST /api/auth/reset-password`: Xác thực OTP và cập nhật mật khẩu mới đã mã hóa BCrypt.

---

### Group 2: Khám Phá & Tra Cứu Công Khai (Public & Catalog - `PUB`)
Base Path: `/api/public`

#### 2.1 `GET /api/public/branches` - Danh sách chi nhánh hoạt động
- **Quyền truy cập:** Public
- **Nguồn truy vết:** `UC06`, `PUB01`, `REQ-006`
- **Query Params:** `city` (tùy chọn)
- **Responses:**
  - `200 OK`: Mảng thông tin các chi nhánh (id, branchCode, branchName, city, address, starRating, imageUrl).

---

#### 2.2 `GET /api/public/branches/{id}` - Chi tiết một chi nhánh
- **Quyền truy cập:** Public
- **Nguồn truy vết:** `UC06`, `PUB04`, `REQ-006`
- **Responses:**
  - `200 OK`: Toàn bộ thông tin chi nhánh + danh sách các hạng phòng kinh doanh tại chi nhánh.
  - `404 Not Found`: Không tìm thấy chi nhánh.

---

#### 2.3 `GET /api/public/rooms/search` - Tìm kiếm & Lọc phòng trống
- **Quyền truy cập:** Public
- **Nguồn truy vết:** `UC05`, `PUB02`, `REQ-005`, `REQ-007`
- **Query Params:**
  - `branchId` (bắt buộc, Long)
  - `checkIn` (bắt buộc, YYYY-MM-DD)
  - `checkOut` (bắt buộc, YYYY-MM-DD)
  - `numGuests` (int, default 1)
  - `minPrice`, `maxPrice` (BigDecimal, tùy chọn)
  - `amenityIds` (danh sách ID tiện nghi phân tách bằng dấu phẩy)
  - `page` (int, default 0), `size` (int, default 10)
- **Responses:**
  - `200 OK`: Danh sách các hạng phòng (`RoomType`) còn phòng trống trong khoảng ngày, kèm giá thực tế theo mùa vụ (`effectivePrice`), số phòng khả dụng còn lại (`availableRoomCount`), bộ ảnh và tiện nghi.

---

#### 2.4 `GET /api/public/room-types/{id}` - Chi tiết một hạng phòng
- **Quyền truy cập:** Public
- **Nguồn truy vết:** `UC07`, `PUB03`, `REQ-007`
- **Responses:**
  - `200 OK`: Chi tiết hạng phòng, thông số diện tích, tiện nghi đầy đủ, slider ảnh, điểm đánh giá trung bình.

---

#### 2.5 `GET /api/public/room-types/{id}/reviews` - Danh sách đánh giá đã duyệt của hạng phòng
- **Quyền truy cập:** Public
- **Nguồn truy vết:** `UC08`, `PUB05`, `REQ-008`
- **Query Params:** `page` (default 0), `size` (default 5)
- **Responses:**
  - `200 OK`: Danh sách nhận xét có `status = 'APPROVED'`, số sao, bình luận, ảnh thực tế, ngày viết.

---

#### 2.6 `POST /api/public/newsletter/subscribe` - Đăng ký nhận tin khuyến mãi
- **Quyền truy cập:** Public
- **Nguồn truy vết:** `UC06`, `PUB06`, `REQ-044`
- **Request Body:** `{ "email": "khachhang@gmail.com" }`
- **Responses:**
  - `200 OK`: Ghi nhận thành công vào bảng `newsletter_subscribers`.

---

### Group 3: Đặt Phòng & Thanh Toán Trực Tuyến (Booking & Payment - `BK`)
Base Path: `/api/bookings` & `/api/payments`

#### 3.1 `POST /api/bookings/hold` - Giữ phòng tạm thời (Room Locking)
- **Quyền truy cập:** Public (Hỗ trợ cả khách đăng nhập và vãng lai)
- **Nguồn truy vết:** `UC09`, `BK01`, `REQ-010`, `REQ-038`
- **Mô tả:** Giữ phòng tạm thời trong 15 phút để khách tiến hành thanh toán, tránh người khác đặt trùng phòng (Overbooking).
- **Request Body:**
```json
{
  "branchId": 1,
  "roomTypeId": 2,
  "quantity": 1,
  "checkInDate": "2026-12-24",
  "checkOutDate": "2026-12-26"
}
```
- **Responses:**
  - `200 OK`:
```json
{
  "success": true,
  "message": "Đã giữ phòng tạm thời trong 15 phút",
  "data": {
    "holdSessionId": "HOLD-98a72b-20261113",
    "expiresAt": "2026-11-13T23:55:00",
    "totalAmount": 3000000.00,
    "requiredDeposit": 1500000.00
  }
}
```
  - `409 Conflict`: Hạng phòng đã hết phòng trống trong khoảng thời gian được chọn.

---

#### 3.2 `POST /api/bookings/create` - Tạo đơn đặt phòng chính thức
- **Quyền truy cập:** Public / Authenticated
- **Nguồn truy vết:** `UC09`, `BK01`, `REQ-010`
- **Request Body:**
```json
{
  "holdSessionId": "HOLD-98a72b-20261113",
  "branchId": 1,
  "roomTypeId": 2,
  "quantity": 1,
  "checkInDate": "2026-12-24",
  "checkOutDate": "2026-12-26",
  "customerName": "Lê Hoàng Nam",
  "customerEmail": "nam.le@gmail.com",
  "customerPhone": "0987654321",
  "customerIdentityCard": "079090005678",
  "notes": "Phòng tầng cao, không hút thuốc",
  "bookingChannel": "WEBSITE"
}
```
- **Responses:**
  - `201 Created`: Trả về `bookingId`, `bookingCode`, trạng thái ban đầu `PENDING`.

---

#### 3.3 `POST /api/payments/create-payos-url` - Tạo mã QR / Link thanh toán cọc PayOS
- **Quyền truy cập:** Public / Authenticated
- **Nguồn truy vết:** `UC10`, `BK02`, `REQ-011`
- **Request Body:**
```json
{
  "bookingId": 105,
  "returnUrl": "http://localhost:8080/booking/success",
  "cancelUrl": "http://localhost:8080/booking/checkout"
}
```
- **Responses:**
  - `200 OK`:
```json
{
  "success": true,
  "data": {
    "orderCode": 10520261113,
    "checkoutUrl": "https://pay.payos.vn/web/...",
    "qrCode": "vietqr://...",
    "amount": 1500000.00
  }
}
```

---

#### 3.4 `POST /api/payments/payos-webhook` - Webhook nhận kết quả từ Cổng PayOS
- **Quyền truy cập:** Public (Xác thực bằng Chữ ký HMAC SHA256 Webhook của PayOS)
- **Nguồn truy vết:** `UC10`, `REQ-011`, `REQ-039`
- **Mô tả:** PayOS tự động gọi ngầm khi khách chuyển khoản thành công. Hệ thống cập nhật bảng `payments`, nâng trạng thái `bookings` lên `CONFIRMED`, kích hoạt gửi email thông báo và gửi STOMP WebSocket tới Lễ tân.
- **Request Body:** Định dạng webhook PayOS tiêu chuẩn (`orderCode`, `amount`, `code`, `desc`, `signature`).
- **Responses:**
  - `200 OK`: Xác nhận nhận webhook thành công.

---

#### 3.5 `GET /api/bookings/lookup` & Các endpoint bổ trợ Booking/PayOS
- **Quyền truy cập:** Public
- **Nguồn truy vết:** `UC09`, `UC10`, `UC13`, `BK04`, `REQ-010`, `REQ-011`, `REQ-014`
- **Query Params (`GET /api/bookings/lookup`):** `bookingCode` (string), `phone` (string)
- **Responses:**
  - `200 OK`: Thông tin tóm tắt đơn đặt, trạng thái thanh toán, chi tiết các phòng.
  - `404 Not Found`: Không tìm thấy đơn khớp với mã và SĐT.
- **Các endpoint bổ trợ đã cài đặt trong `BookingApiController` & `PaymentApiController`:**
  - `POST /api/bookings/quote`: Báo giá động (giá mùa vụ + ưu đãi hạng VIP + điểm quy đổi + dịch vụ bổ sung).
  - `GET /api/bookings/hold/{holdSessionId}`: Kiểm tra thời hạn còn lại của phiên giữ phòng 15 phút.
  - `GET /api/bookings/session-items` & `DELETE /api/bookings/{bookingCode}/items/{detailId}`: Xem/xóa phòng trong phiên checkout hiện tại.
  - `GET /api/bookings/{bookingCode}/status` & `POST /api/bookings/{bookingCode}/cancel`: Tra cứu trạng thái/hủy đơn theo mã.
  - `GET /api/payments/status`, `GET /api/payments/vietqr-image`, `POST /api/payments/sandbox-confirm`, `POST /api/payments/release-lock`: Polling trạng thái cọc PayOS, render ảnh VietQR, xác nhận sandbox và nhả khóa phòng.

---

### Group 4: Cổng Dịch Vụ Khách Hàng (Customer Portal - `CUST`)
Base Path: `/api/customer`

#### 4.1 `GET /api/customer/bookings` - Lịch sử đặt phòng của tôi
- **Quyền truy cập:** `ROLE_CUSTOMER`
- **Nguồn truy vết:** `UC13`, `CUST01`, `REQ-014`
- **Query Params:** `status` (PENDING / CONFIRMED / CHECKED_IN / CHECKED_OUT / CANCELLED), `page`, `size`
- **Responses:**
  - `200 OK`: Danh sách các đơn đặt phòng của tài khoản đang đăng nhập có phân trang.

---

#### 4.2 `POST /api/customer/bookings/{id}/cancel` - Khách hàng yêu cầu hủy đơn đặt
- **Quyền truy cập:** `ROLE_CUSTOMER`
- **Nguồn truy vết:** `UC14`, `CUST02`, `REQ-015`
- **Request Body:** `{ "reason": "Có việc đột xuất không thể đi" }`
- **Responses:**
  - `200 OK`:
```json
{
  "success": true,
  "message": "Đã hủy đơn đặt phòng thành công. Tiền cọc được hoàn 100% do hủy trước 48 giờ.",
  "data": {
    "bookingId": 105,
    "status": "CANCELLED",
    "isRefundEligible": true,
    "refundAmount": 1500000.00
  }
}
```
  - `400 Bad Request`: Đơn không thể hủy (đã check-in hoặc vi phạm chính sách hủy muộn).

---

#### 4.3 `GET /api/customer/wishlist` - Xem danh sách phòng yêu thích
- **Quyền truy cập:** `ROLE_CUSTOMER`
- **Nguồn truy vết:** `UC16`, `CUST03`, `REQ-018`
- **Responses:**
  - `200 OK`: Mảng các hạng phòng đã lưu trong Wishlist.

---

#### 4.4 `POST /api/customer/wishlist/toggle` & `POST /api/customer/wishlist/sync` - Thêm / Bỏ lưu / Đồng bộ phòng yêu thích
- **Quyền truy cập:** `ROLE_CUSTOMER`
- **Nguồn truy vết:** `UC16`, `CUST03`, `REQ-018`
- **Request Body (`toggle`):** `{ "roomTypeId": 2 }`
- **Responses:**
  - `200 OK`: `{ "inWishlist": true, "message": "Đã thêm vào danh sách yêu thích" }`

---

#### 4.5 `POST /api/customer/bookings/{id}/review` - Viết đánh giá sau lưu trú
- **Quyền truy cập:** `ROLE_CUSTOMER`
- **Nguồn truy vết:** `UC15`, `UC30`, `CUST04`, `REQ-016`
- **Content-Type:** Hỗ trợ cả `application/json` lẫn `multipart/form-data` (kèm ảnh tải lên).
- **Request Body (JSON):**
```json
{
  "ratingStars": 5,
  "commentText": "Khách sạn view biển tuyệt đẹp, nhân viên phục vụ rất chu đáo!",
  "imageUrls": "https://res.cloudinary.com/utehotel/rev1.jpg,https://res.cloudinary.com/utehotel/rev2.jpg"
}
```
- **Responses:**
  - `201 Created`: Tạo bài đánh giá thành công (trạng thái `PENDING` hoặc `APPROVED` tùy cấu hình `app.reviews.auto-approve`).
  - `400 Bad Request`: Chưa hoàn tất lưu trú (`CHECKED_OUT`) hoặc đã từng đánh giá rồi.

---

### Group 5: Vận Hành Lễ Tân & Buồng Phòng (Front Office Operations - `FO`)

> **Ghi chú kiến trúc triển khai:** Các nghiệp vụ trong Group 5, 6, 7 hiện được triển khai chính bằng **Server-Side Rendered Spring MVC (Thymeleaf)** dưới các route `/reception/**`, `/housekeeping/**`, `/manager/**` và `/admin/**` (riêng sơ đồ phòng có endpoint JSON `GET /reception/room-grid/data`). Các đường dẫn `/api/branch/**` và `/api/admin/**` dưới đây mô tả hợp đồng REST API mở rộng dự kiến nếu tách client SPA/Mobile.

#### 5.1 `GET /reception/room-grid/data` *(REST dự kiến: `GET /api/branch/{branchId}/rooms/grid`)* - Ma trận sơ đồ phòng Realtime
- **Quyền truy cập:** `ROLE_RECEPTIONIST`, `ROLE_MANAGER`, `ROLE_ADMIN`
- **Nguồn truy vết:** `UC17`, `FO01`, `REQ-020`, `REQ-037`
- **Responses:**
  - `200 OK`:
```json
{
  "success": true,
  "data": [
    {
      "floorNum": 1,
      "rooms": [
        {
          "roomId": 101,
          "roomNumber": "P101",
          "roomTypeName": "Deluxe Hướng Biển",
          "status": "AVAILABLE",
          "cleaningStatus": "CLEAN",
          "currentGuest": null
        },
        {
          "roomId": 102,
          "roomNumber": "P102",
          "roomTypeName": "Deluxe Hướng Biển",
          "status": "OCCUPIED",
          "cleaningStatus": "DIRTY",
          "currentGuest": "Trần Thị Mai"
        }
      ]
    }
  ]
}
```

---

#### 5.2 `POST /housekeeping/rooms/{roomId}/clean` & `POST /reception/room-grid/{roomId}/clean` *(REST dự kiến: `PUT /api/branch/{branchId}/rooms/{roomId}/status`)* - Đổi trạng thái phòng & dọn phòng
- **Quyền truy cập:** `ROLE_RECEPTIONIST`, `ROLE_HOUSEKEEPER`, `ROLE_MANAGER`, `ROLE_ADMIN`
- **Nguồn truy vết:** `UC17`, `FO01`, `FO07`, `REQ-020`
- **Mô tả:** Cập nhật trạng thái phòng / xác nhận dọn sạch và tự động phát sóng (broadcast) sự kiện WebSocket tới `/topic/branch/{branchId}/rooms`.
- **Request Body (REST dự kiến):**
```json
{
  "status": "MAINTENANCE",
  "cleaningStatus": "CLEANING",
  "description": "Bảo dưỡng điều hòa"
}
```
- **Responses:**
  - `200 OK` (hoặc `302 Redirect` với form MVC): Cập nhật thành công.

---

#### 5.3 `POST /reception/walk-in` *(REST dự kiến: `POST /api/branch/{branchId}/bookings/walk-in`)* - Đặt phòng trực tiếp tại quầy
- **Quyền truy cập:** `ROLE_RECEPTIONIST`, `ROLE_MANAGER`
- **Nguồn truy vết:** `UC32`, `FO02`, `REQ-042`
- **Request Body:**
```json
{
  "customerName": "Lê Văn A",
  "customerPhone": "0933112233",
  "customerIdentityCard": "079090009999",
  "customerEmail": "vana@gmail.com",
  "roomId": 101,
  "checkInDate": "2026-11-13",
  "checkOutDate": "2026-11-15",
  "depositAmount": 1000000.00,
  "paymentMethod": "CASH"
}
```
- **Responses:**
  - `201 Created`: Tạo đơn và tự động gán phòng ngay lập tức.

---

#### 5.4 `POST /api/branch/{branchId}/bookings/{bookingId}/check-in` - Thực hiện thủ tục nhận phòng
- **Quyền truy cập:** `ROLE_RECEPTIONIST`, `ROLE_MANAGER`
- **Nguồn truy vết:** `UC32`, `FO03`, `Sprint 2 C2.1` (API dự kiến; hiện triển khai web `/reception/check-in/{bookingId}`)
- **Request Body:**
```json
{
  "details": [
    {
      "bookingDetailId": 201,
      "assignedRoomId": 101
    }
  ],
  "verifiedIdentityCard": "079090009999"
}
```
- **Responses:**
  - `200 OK`: Đổi trạng thái đơn sang `CHECKED_IN`, phòng sang `OCCUPIED`.

---

#### 5.5 `POST /api/branch/{branchId}/booking-details/{detailId}/services` - Ghi nhận phát sinh dịch vụ
- **Quyền truy cập:** `ROLE_RECEPTIONIST`, `ROLE_HOUSEKEEPER`, `ROLE_MANAGER`
- **Nguồn truy vết:** `UC33`, `FO04`, `Sprint 2 C2.2` (API dự kiến; hiện triển khai web `/reception/services/record`)
- **Request Body:**
```json
{
  "serviceId": 5,
  "quantity": 2
}
```
- **Responses:**
  - `201 Created`: Lưu bản ghi `ServiceUsage`, tự động cập nhật tổng tiền dịch vụ trên hóa đơn.

---

#### 5.6 `POST /api/branch/{branchId}/bookings/{bookingId}/check-out` - Trả phòng & Quyết toán hóa đơn
- **Quyền truy cập:** `ROLE_RECEPTIONIST`, `ROLE_MANAGER`
- **Nguồn truy vết:** `UC34`, `FO05`, `Sprint 2 C2.3` (API dự kiến; hiện triển khai web `/reception/check-out/{bookingId}`)
- **Request Body:**
```json
{
  "paymentMethod": "CASH",
  "discountAmount": 100000.00,
  "receivedAmount": 2400000.00
}
```
- **Responses:**
  - `200 OK`: Đóng hóa đơn (`status = 'PAID'`), giải phóng phòng về trạng thái `CLEANING`, trả về dữ liệu hóa đơn đầy đủ để in ấn.

---

### Group 6: Quản Lý Chi Nhánh (Branch Management - `MGR`)
> **Triển khai thực tế (Spring MVC):** `/manager/rooms`, `/manager/pricing`, `/manager/services`, `/manager/reports/revenue`, `/manager/vip-policy`. *(Các route `/api/branch/**` bên dưới là hợp đồng REST mở rộng dự kiến.)*

#### 6.1 `GET /api/branch/{branchId}/dashboard` - Số liệu KPI chi nhánh
- **Quyền truy cập:** `ROLE_MANAGER`, `ROLE_ADMIN`
- **Nguồn truy vết:** `UC22`, `MGR01`, `REQ-027`
- **Responses:**
  - `200 OK`: Tỷ lệ lấp đầy hôm nay (%), doanh thu tháng, số lượt khách check-in hôm nay, cảnh báo phòng dọn dẹp.

---

#### 6.2 `POST /manager/room-types/save` *(REST dự kiến: `POST /api/branch/{branchId}/room-types`)* - Thêm mới hạng phòng
- **Quyền truy cập:** `ROLE_MANAGER`, `ROLE_ADMIN`
- **Nguồn truy vết:** `UC18`, `MGR02`, `REQ-021`, `REQ-022`
- **Request Body:**
```json
{
  "typeCode": "SUITE_VIP",
  "typeName": "Phòng Tổng Thống VIP",
  "maxCapacity": 4,
  "numBeds": 2,
  "basePrice": 5000000.00,
  "areaM2": 85,
  "description": "Phòng cao cấp hướng toàn cảnh biển",
  "amenityIds": [1, 2, 3, 5, 8],
  "imageUrls": [
    { "url": "https://res.cloudinary.com/utehotel/img1.jpg", "isPrimary": true }
  ]
}
```
- **Responses:**
  - `201 Created` (hoặc `302 Redirect` với form MVC): Tạo mới thành công.

---

#### 6.3 `POST /manager/pricing/save` *(REST dự kiến: `POST /api/branch/{branchId}/price-lists`)* - Thiết lập bảng giá mùa vụ
- **Quyền truy cập:** `ROLE_MANAGER`, `ROLE_ADMIN`
- **Nguồn truy vết:** `UC19`, `MGR03`, `REQ-024`
- **Request Body:**
```json
{
  "roomTypeId": 2,
  "priceName": "Giá Đêm Giao Thừa 2027",
  "startDate": "2026-12-31",
  "endDate": "2027-01-01",
  "price": 4500000.00
}
```
- **Responses:**
  - `201 Created` (hoặc `302 Redirect` với form MVC): Lưu bảng giá có hiệu lực.

---

#### 6.4 `GET /manager/reports/revenue` *(REST dự kiến: `GET /api/branch/{branchId}/reports`)* - Báo cáo doanh thu & Công suất
- **Quyền truy cập:** `ROLE_MANAGER`, `ROLE_ADMIN`
- **Nguồn truy vết:** `UC22`, `MGR06`, `REQ-027`
- **Query Params:** `from`, `to` (hoặc `month`, `year`), `branchId` (cho Admin)
- **Responses:**
  - `200 OK`: Dữ liệu phân rã theo ngày: doanh thu phòng, doanh thu dịch vụ, công suất sử dụng (%).

---

### Group 7: Quản Trị Toàn Chuỗi (Chain Administration - `ADM`)
> **Triển khai thực tế (Spring MVC):** `/admin/branches/**`, `/admin/accounts/**`, `/admin/vip-policy/**`, `/admin/reviews/**`. *(Các route `/api/admin/**` bên dưới là hợp đồng REST mở rộng dự kiến.)*

#### 7.1 `GET /api/admin/dashboard` *(dự kiến)* - KPI toàn chuỗi
- **Quyền truy cập:** `ROLE_ADMIN`
- **Nguồn truy vết:** `UC23`, `ADM01`, `REQ-028`
- **Responses:**
  - `200 OK`: Tổng doanh thu toàn chuỗi, tổng số chi nhánh, tổng lượng khách lưu trú, biểu đồ tăng trưởng theo quý.

---

#### 7.2 `POST /admin/branches` *(REST dự kiến: `POST /api/admin/branches`)* - Thêm chi nhánh mới
- **Quyền truy cập:** `ROLE_ADMIN`
- **Nguồn truy vết:** `UC24`, `UC30`, `ADM02`, `REQ-029`
- **Request Body:**
```json
{
  "branchCode": "NT01",
  "branchName": "UTEHotel Nha Trang Seaside",
  "city": "Nha Trang",
  "address": "18 Trần Phú, TP. Nha Trang, Khánh Hòa",
  "phone": "02583889988",
  "email": "nhatrang@utehotel.vn",
  "imageUrl": "https://res.cloudinary.com/utehotel/branch_nt.jpg",
  "starRating": 5,
  "description": "Chi nhánh nghỉ dưỡng ven vịnh Nha Trang"
}
```
- **Responses:**
  - `201 Created` (hoặc `302 Redirect` với `AdminBranchController`): Tạo chi nhánh thành công.

---

#### 7.3 `POST /admin/accounts/**` *(REST dự kiến: `PUT /api/admin/accounts/{id}/role`)* - Quản trị tài khoản & Phân quyền
- **Quyền truy cập:** `ROLE_ADMIN`
- **Nguồn truy vết:** `UC25`, `ADM03`, `REQ-030`
- **Request Body:**
```json
{
  "role": "ROLE_MANAGER",
  "branchId": 3
}
```
- **Responses:**
  - `200 OK` (hoặc `302 Redirect` với `AdminAccountController`): Cập nhật vai trò, chi nhánh công tác (đối với `ROLE_MANAGER`) và trạng thái tài khoản.

---

#### 7.4 `POST /admin/reviews/{id}/status` *(REST dự kiến: `PUT /api/admin/reviews/{id}/status`)* - Duyệt / Ẩn đánh giá của khách
- **Quyền truy cập:** `ROLE_ADMIN`
- **Nguồn truy vết:** `UC28`, `ADM06`, `REQ-033`
- **Request Body:** `{ "status": "APPROVED" }` (hoặc `"HIDDEN"`, `"PENDING"`)
- **Responses:**
  - `200 OK` (hoặc `302 Redirect` với `AdminReviewController`): Đánh giá được cập nhật trạng thái hiển thị trên website.

---

### Group 8: Tải Lên Đa Phương Tiện (Cloudinary / Local Media Storage - `UPLOAD`)
Base Path: `/api/upload`

#### 8.1 `POST /api/upload/image` - Tải lên hình ảnh đơn lẻ
- **Quyền truy cập:** Authenticated (`ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_CUSTOMER`)
- **Nguồn truy vết:** `UC30`, `REQ-039`
- **Content-Type:** `multipart/form-data`
- **Request Form:**
  - `file`: Binary file (JPEG/PNG/WebP, dung lượng ≤ 5MB)
  - `folder`: Tên thư mục trên Cloudinary (`rooms`, `avatars`, `reviews`, `branches`)
- **Ghi chú fallback cục bộ:** Khi các biến môi trường `CLOUDINARY_*` bỏ trống (môi trường dev/test), `CloudinaryStorageService` tự động lưu tệp vào thư mục đĩa cục bộ (`app.upload.local-dir`, mặc định `uploads`) và trả về đường dẫn `/uploads/...`.
- **Responses:**
  - `200 OK`:
```json
{
  "success": true,
  "message": "Upload ảnh thành công",
  "data": {
    "imageUrl": "https://res.cloudinary.com/utehotel/image/upload/v1794589999/rooms/room_101.webp",
    "cloudinaryPublicId": "rooms/room_101",
    "format": "webp",
    "bytes": 245100
  }
}
```
  - `400 Bad Request` / `413 Payload Too Large` / `415 Unsupported Media Type`: Định dạng tệp không được hỗ trợ hoặc vượt quá kích thước 5MB.

---

### Group 9: Trợ Lý Ảo Chatbot AI (AI Assistant - `CHATBOT`)
Base Path: `/api/chatbot`

#### 9.1 `POST /api/chatbot/chat` - Hỏi đáp & Gợi ý đặt phòng qua Chatbot AI
- **Quyền truy cập:** Public (`PermitAll`)
- **Nguồn truy vết:** `UC35`, `PUB07`, `REQ-043`
- **Mô tả:** Tiếp nhận câu hỏi tiếng Việt/Anh của khách, kiểm tra qua `ChatbotGuardrail`, nạp ngữ cảnh hạng phòng & chính sách UTEHotel và gọi Gemini API (`gemini-2.5-flash`) để phản hồi kèm danh sách phòng gợi ý.
- **Request Body:**
```json
{
  "message": "Tìm giúp mình phòng đôi ở Đà Nẵng dưới 2 triệu và cho biết giờ nhận phòng?"
}
```
- **Responses:**
  - `200 OK`:
```json
{
  "success": true,
  "data": {
    "reply": "Giờ nhận phòng tiêu chuẩn của UTEHotel là 14:00 và trả phòng trước 12:00...",
    "suggestedRooms": [
      {
        "roomTypeId": 4,
        "branchName": "UTEHotel Đà Nẵng",
        "typeName": "Deluxe Hướng Biển",
        "basePrice": 1800000.00,
        "detailUrl": "/rooms/4"
      }
    ]
  }
}
```
  - `400 Bad Request`: Câu hỏi trống hoặc vượt giới hạn độ dài.

#### 9.2 `GET /api/chatbot/test` - Kiểm tra trạng thái dịch vụ Chatbot AI
- **Quyền truy cập:** Public (`PermitAll`)
- **Nguồn truy vết:** `UC35`
- **Responses:**
  - `200 OK`: Xác nhận trạng thái sẵn sàng của dịch vụ Chatbot/Gemini.

---

## 3. Đặc Tả Giao Thức Thời Gian Thực (WebSocket STOMP Specification)

Hệ thống sử dụng **WebSocket STOMP** với thư viện client `SockJS` để đồng bộ trạng thái phòng tức thì và gửi thông báo đơn hàng mới.

### 3.1 Cấu Hình Kết Nối (Connection)
- **STOMP Endpoint:** `ws://localhost:8080/ws` (hoặc qua SockJS: `http://localhost:8080/ws`)
- **Heartbeat:** 10,000ms gửi / 10,000ms nhận.

---

### 3.2 Kênh Đăng Ký Lắng Nghe (Subscribe Topics)

#### Topic 1: `/topic/branch/{branchId}/rooms` - Trạng thái phòng Realtime
- **Đối tượng lắng nghe:** Lễ tân và Quản lý tại chi nhánh `branchId`.
- **Payload nhận về (JSON):**
```json
{
  "eventType": "ROOM_STATUS_CHANGED",
  "roomId": 101,
  "roomNumber": "P101",
  "oldStatus": "AVAILABLE",
  "newStatus": "OCCUPIED",
  "cleaningStatus": "DIRTY",
  "updatedBy": "le_tan_mai",
  "timestamp": "2026-11-13T23:50:00"
}
```
- **Hành vi phía Client:** Mã JavaScript phía trình duyệt tự động cập nhật màu sắc thẻ phòng `P101` trên Sơ đồ phòng `FO01` sang màu Đỏ mà không cần F5 tải lại trang.

---

#### Topic 2: `/topic/branch/{branchId}/notifications` - Đơn đặt phòng mới
- **Đối tượng lắng nghe:** Nhân viên lễ tân chi nhánh.
- **Payload nhận về (JSON):**
```json
{
  "eventType": "NEW_BOOKING_ALERT",
  "bookingId": 108,
  "bookingCode": "BK20261113-0008",
  "customerName": "Lê Hoàng Nam",
  "roomTypeName": "Deluxe Hướng Biển",
  "checkInDate": "2026-12-24",
  "depositPaid": 1500000.00,
  "timestamp": "2026-11-13T23:51:30"
}
```
- **Hành vi phía Client:** Phát âm thanh thông báo nhẹ và hiện thông báo Toast nổi ở góc dưới màn hình.

---

#### Queue 3: `/user/queue/notifications` - Thông báo cá nhân
- **Đối tượng lắng nghe:** Người dùng cá nhân đang đăng nhập (nhận thông báo: hoàn cọc, xác nhận đặt phòng thành công).

---

## 4. Bảng Tra Cứu Mã Lỗi Nghiệp Vụ (Business Error Codes)

| Mã lỗi (Error Code) | HTTP Status | Diễn giải nguyên nhân | Hướng khắc phục đề xuất |
|---|:---:|---|---|
| `VALIDATION_FAILED` | 400 | Dữ liệu đầu vào sai định dạng hoặc thiếu trường bắt buộc | Kiểm tra mảng `errors` để sửa dữ liệu form |
| `AUTH_INVALID_CREDENTIALS` | 401 | Tên đăng nhập hoặc mật khẩu không chính xác | Yêu cầu người dùng kiểm tra lại thông tin |
| `AUTH_TOKEN_EXPIRED` | 401 | Token JWT đã hết hạn | Gọi endpoint refresh token hoặc đăng nhập lại |
| `ACCESS_DENIED` | 403 | Tài khoản không có quyền thao tác trên tài nguyên này | Hiển thị màn hình 403 |
| `ACCOUNT_LOCKED` | 403 | Tài khoản đã bị quản trị viên khóa | Liên hệ quản trị viên chuỗi để mở khóa |
| `ROOM_UNAVAILABLE` | 409 | Không còn phòng trống trong khoảng ngày đã chọn | Chọn khoảng ngày khác hoặc hạng phòng khác |
| `HOLD_SESSION_EXPIRED` | 410 | Phiên giữ phòng 15 phút đã hết hạn | Thực hiện chọn phòng lại từ đầu |
| `BOOKING_NOT_FOUND` | 404 | Mã đặt phòng không tồn tại trên hệ thống | Kiểm tra lại mã tra cứu và SĐT |
| `BOOKING_CANNOT_CANCEL` | 400 | Đơn đặt đã check-in hoặc vi phạm thời hạn hủy | Báo cho khách chính sách không được hủy |
| `PAYMENT_FAILED` | 402 | Giao dịch qua cổng thanh toán bị ngân hàng từ chối | Chọn phương thức thanh toán khác hoặc thử lại |
| `REVIEW_NOT_ELIGIBLE` | 400 | Khách chưa hoàn tất lưu trú hoặc đã gửi đánh giá rồi | Chỉ cho phép đánh giá sau khi check-out |
| `FILE_TOO_LARGE` | 400 | Tệp ảnh vượt quá giới hạn cho phép (5MB) | Nén lại ảnh trước khi upload |
| `INTERNAL_SERVER_ERROR` | 500 | Lỗi ngoại lệ chưa được xử lý tại máy chủ backend | Ghi log hệ thống và báo bộ phận kỹ thuật |
