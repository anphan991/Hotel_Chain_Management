# Biểu Đồ Tuần Tự (Sequence Diagrams) — Website Quản Lý Chuỗi Khách Sạn UTEHotel

Tài liệu đặc tả **Biểu đồ Tuần tự (Sequence Diagram)** cho toàn bộ **31 Use Cases** của hệ thống chuỗi khách sạn **UTEHotel**, bám sát theo định dạng phần *Biểu đồ Tuần tự (Sequence Diagram)* trong tài liệu mẫu chuẩn môn học `docs/example/KhaoSat_PhanTichHeThong.docx`. 

Toàn bộ các biểu đồ được xây dựng bằng **mã Mermaid tiêu chuẩn (`sequenceDiagram`)**, phản ánh chính xác cấu trúc tương tác đa tầng chuẩn Spring Boot MVC:
$$\text{Actor} \longrightarrow \text{UI / View (Thymeleaf / JS)} \longrightarrow \text{Controller} \longrightarrow \text{Service} \longrightarrow \text{Repository} \longrightarrow \text{Database (RDBMS)}$$
cùng các dịch vụ ngoại vi: `PayOS Gateway`, `Cloudinary Storage`, `Email Service`, `WebSocket Broker`.

---

## Mục Lục Danh Sách Sequence Diagrams

- **Nhóm 1: Xác thực & Quản lý Tài khoản**
  - [UC01: Sequence Diagram Đăng ký tài khoản (Sign up)](#uc01--sequence-diagram-đăng-ký-tài-khoản-sign-up)
  - [UC02: Sequence Diagram Đăng nhập (Sign in)](#uc02--sequence-diagram-đăng-nhập-sign-in)
  - [UC03: Sequence Diagram Đăng xuất (Sign out)](#uc03--sequence-diagram-đăng-xuất-sign-out)
  - [UC04: Sequence Diagram Quản lý thông tin cá nhân & Đổi mật khẩu (Profile & Password)](#uc04--sequence-diagram-quản-lý-thông-tin-cá-nhân--đổi-mật-khẩu-profile--password)
- **Nhóm 2: Khám phá, Tìm kiếm & Đánh giá Công khai**
  - [UC05: Sequence Diagram Tìm kiếm và lọc phòng trống (Search & Filter Rooms)](#uc05--sequence-diagram-tìm-kiếm-và-lọc-phòng-trống-search--filter-rooms)
  - [UC06: Sequence Diagram Xem thông tin chi nhánh (View Branch Details)](#uc06--sequence-diagram-xem-thông-tin-chi-nhánh-view-branch-details)
  - [UC07: Sequence Diagram Xem chi tiết hạng phòng & tiện nghi (View Room Type Details)](#uc07--sequence-diagram-xem-chi-tiết-hạng-phòng--tiện-nghi-view-room-type-details)
  - [UC08: Sequence Diagram Xem đánh giá của khách hàng (View Reviews & Ratings)](#uc08--sequence-diagram-xem-đánh-giá-của-khách-hàng-view-reviews--ratings)
  - [UC14: Sequence Diagram Đăng ký nhận bản tin khuyến mãi (Subscribe Newsletter)](#uc14--sequence-diagram-đăng-ký-nhận-bản-tin-khuyến-mãi-subscribe-newsletter)
- **Nhóm 3: Đặt Phòng, Thanh Toán & Cổng Khách Hàng**
  - [UC09: Sequence Diagram Đặt phòng trực tuyến (Online Room Booking)](#uc09--sequence-diagram-đặt-phòng-trực-tuyến-online-room-booking)
  - [UC10: Sequence Diagram Thanh toán đặt cọc trực tuyến PayOS (Online Deposit Payment)](#uc10--sequence-diagram-thanh-toán-đặt-cọc-trực-tuyến-payos-online-deposit-payment)
  - [UC11: Sequence Diagram Quản lý lịch sử đặt phòng (Manage Booking History)](#uc11--sequence-diagram-quản-lý-lịch-sử-đặt-phòng-manage-booking-history)
  - [UC12: Sequence Diagram Hủy đơn đặt phòng & Hoàn cọc (Cancel Booking & Refund)](#uc12--sequence-diagram-hủy-đơn-đặt-phòng--hoàn-cọc-cancel-booking--refund)
  - [UC13: Sequence Diagram Tra cứu thông tin đơn đặt phòng (Lookup Booking by Code)](#uc13--sequence-diagram-tra-cứu-thông-tin-đơn-đặt-phòng-lookup-booking-by-code)
  - [UC15: Sequence Diagram Đánh giá và nhận xét sau lưu trú (Post Stay Review)](#uc15--sequence-diagram-đánh-giá-và-nhận-xét-sau-lưu-trú-post-stay-review)
  - [UC16: Sequence Diagram Quản lý danh sách phòng yêu thích (Wishlist Management)](#uc16--sequence-diagram-quản-lý-danh-sách-phòng-yêu-thích-wishlist-management)
- **Nhóm 4: Vận Hành Lễ Tân & Buồng Phòng (Front Office Operations)**
  - [UC17: Sequence Diagram Quản lý sơ đồ phòng thời gian thực (Realtime Room Grid - WebSocket)](#uc17--sequence-diagram-quản-lý-sơ-đồ-phòng-thời-gian-thực-realtime-room-grid---websocket)
  - [UC21: Sequence Diagram Đặt phòng trực tiếp tại quầy (Walk-in Booking)](#uc21--sequence-diagram-đặt-phòng-trực-tiếp-tại-quầy-walk-in-booking)
  - [UC22: Sequence Diagram Check-in nhận phòng (Check-in Procedure)](#uc22--sequence-diagram-check-in-nhận-phòng-check-in-procedure)
  - [UC23: Sequence Diagram Ghi nhận sử dụng dịch vụ tại phòng (Record Service Usage)](#uc23--sequence-diagram-ghi-nhận-sử-dụng-dịch-vụ-tại-phòng-record-service-usage)
  - [UC24: Sequence Diagram Check-out và xuất hóa đơn thanh toán (Check-out & Invoice Billing)](#uc24--sequence-diagram-check-out-và-xuất-hóa-đơn-thanh-toán-check-out--invoice-billing)
- **Nhóm 5: Quản Lý Chi Nhánh (Branch Management)**
  - [UC18: Sequence Diagram Quản lý danh mục phòng và hạng phòng (Manage Rooms & Room Types)](#uc18--sequence-diagram-quản-lý-danh-mục-phòng-và-hạng-phòng-manage-rooms--room-types)
  - [UC19: Sequence Diagram Quản lý bảng giá phòng theo thời điểm (Manage Seasonal Price Lists)](#uc19--sequence-diagram-quản-lý-bảng-giá-phòng-theo-thời-điểm-manage-seasonal-price-lists)
  - [UC20: Sequence Diagram Quản lý danh mục dịch vụ chi nhánh (Manage Hotel Services)](#uc20--sequence-diagram-quản-lý-danh-mục-dịch-vụ-chi-nhánh-manage-hotel-services)
  - [UC25: Sequence Diagram Quản lý nhân viên chi nhánh (Manage Branch Staff)](#uc25--sequence-diagram-quản-lý-nhân-viên-chi-nhánh-manage-branch-staff)
  - [UC26: Sequence Diagram Xem báo cáo thống kê chi nhánh (Branch Reports & Analytics)](#uc26--sequence-diagram-xem-báo-cáo-thống-kê-chi-nhánh-branch-reports--analytics)
- **Nhóm 6: Quản Trị Hệ Thống Toàn Chuỗi (Admin)**
  - [UC27: Sequence Diagram Quản lý chuỗi chi nhánh khách sạn (Manage Chain Branches)](#uc27--sequence-diagram-quản-lý-chuỗi-chi-nhánh-khách-sạn-manage-chain-branches)
  - [UC28: Sequence Diagram Quản lý toàn bộ tài khoản và phân quyền (Account & RBAC Management)](#uc28--sequence-diagram-quản-lý-toàn-bộ-tài-khoản-và-phân-quyền-account--rbac-management)
  - [UC29: Sequence Diagram Xem báo cáo doanh thu toàn chuỗi (Chain Revenue & Performance Reports)](#uc29--sequence-diagram-xem-báo-cáo-doanh-thu-toàn-chuỗi-chain-revenue--performance-reports)
- **Nhóm 7: Dịch Vụ Kỹ Thuật Bổ Trợ (Included Technical Services)**
  - [UC30: Sequence Diagram Tải lên hình ảnh lên Cloud Storage (Upload Image to Cloudinary)](#uc30--sequence-diagram-tải-lên-hình-ảnh-lên-cloud-storage-upload-image-to-cloudinary)
  - [UC31: Sequence Diagram Gửi email thông báo tự động (Send Notification Email)](#uc31--sequence-diagram-gửi-email-thông-báo-tự-động-send-notification-email)

---

## Nhóm 1: Xác Thực & Quản Lý Tài Khoản

### UC01 — Sequence Diagram Đăng ký tài khoản (Sign up)
Khách vãng lai gửi biểu mẫu đăng ký, hệ thống kiểm tra trùng lặp, mã hóa mật khẩu, lưu tài khoản và kích hoạt gửi email chào mừng.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai
    participant UI as Giao diện (/register)
    participant Ctrl as AuthController
    participant Svc as AccountService
    participant Repo as AccountRepository
    participant DB as Cơ sở dữ liệu
    participant Email as EmailService

    Guest->>UI: 1. Nhập thông tin đăng ký (Họ tên, Email, SĐT, Username, Mật khẩu)
    UI->>Ctrl: 2. POST /api/auth/register (RegisterRequest)
    Ctrl->>Svc: 3. register(request)
    Svc->>Repo: 4. existsByUsername(username) / existsByEmail(email)
    Repo->>DB: 5. SELECT count(*) FROM accounts WHERE username=? OR email=?
    DB-->>Repo: 6. Trả về kết quả
    Repo-->>Svc: 7. false (Chưa tồn tại)
    alt Dữ liệu hợp lệ & chưa trùng lặp
        Svc->>Svc: 8. Mã hóa mật khẩu (BCryptPasswordEncoder)
        Svc->>Repo: 9. save(newAccount, newCustomer)
        Repo->>DB: 10. INSERT INTO accounts, customers ...
        DB-->>Repo: 11. Thành công
        Repo-->>Svc: 12. Account & Customer saved
        Svc->>Email: 13. sendWelcomeEmail(email, fullName)
        Email-->>Svc: 14. Gửi email thành công
        Svc-->>Ctrl: 15. RegisterResponse (Success)
        Ctrl-->>UI: 16. 201 Created (Redirect /login)
        UI-->>Guest: 17. Hiển thị thông báo đăng ký thành công
    else Tên đăng nhập hoặc Email đã tồn tại
        Svc-->>Ctrl: 8a. Throw DuplicateResourceException
        Ctrl-->>UI: 9a. 409 Conflict (Thông báo trùng lặp)
        UI-->>Guest: 10a. Báo lỗi: Tên đăng nhập hoặc email đã được sử dụng
    end
```

---

### UC02 — Sequence Diagram Đăng nhập (Sign in)
Xác thực thông tin tài khoản bằng Spring Security, sinh mã JWT token, thiết lập HttpOnly Cookie và phân quyền điều hướng người dùng.

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng (Mọi Actor)
    participant UI as Giao diện (/login)
    participant Ctrl as AuthController
    participant AuthMgr as AuthenticationManager
    participant Jwt as JwtTokenProvider
    participant DB as Cơ sở dữ liệu

    User->>UI: 1. Nhập Username/Email + Mật khẩu
    UI->>Ctrl: 2. POST /login hoặc /api/auth/login
    Ctrl->>AuthMgr: 3. authenticate(UsernamePasswordAuthenticationToken)
    AuthMgr->>DB: 4. SELECT * FROM accounts WHERE username=? AND is_active=true
    DB-->>AuthMgr: 5. Trả về thông tin Account + passwordHash + role
    alt Xác thực thành công (Mật khẩu đúng & Tài khoản active)
        AuthMgr-->>Ctrl: 6. Authentication (Principal)
        Ctrl->>Jwt: 7. generateToken(authentication)
        Jwt-->>Ctrl: 8. accessToken (JWT String)
        Ctrl->>Ctrl: 9. Tạo HttpOnly Cookie 'ACCESS_TOKEN'
        Ctrl-->>UI: 10. 200 OK (Set-Cookie + redirect theo Role)
        UI-->>User: 11. Điều hướng vào Dashboard tương ứng (Customer/Manager/Admin)
    else Sai thông tin hoặc tài khoản bị khóa
        AuthMgr-->>Ctrl: 6a. Throw BadCredentialsException
        Ctrl-->>UI: 7a. 401 Unauthorized
        UI-->>User: 8a. Hiển thị thông báo: Sai tên đăng nhập hoặc mật khẩu
    end
```

---

### UC03 — Sequence Diagram Đăng xuất (Sign out)
Hủy phiên làm việc, thu hồi token JWT và xóa bỏ Cookie xác thực trên trình duyệt.

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng
    participant UI as Giao diện Header
    participant Ctrl as AuthController
    participant Ctx as SecurityContextHolder

    User->>UI: 1. Nhấn nút "Đăng xuất"
    UI->>Ctrl: 2. POST /logout
    Ctrl->>Ctx: 3. clearContext()
    Ctrl->>Ctrl: 4. Xóa Cookie 'ACCESS_TOKEN' (Max-Age=0)
    Ctrl-->>UI: 5. 302 Redirect (/login?logout=true)
    UI-->>User: 6. Chuyển hướng về trang đăng nhập kèm thông báo đã đăng xuất
```

---

### UC04 — Sequence Diagram Quản lý thông tin cá nhân & Đổi mật khẩu (Profile & Password)
Xem và cập nhật thông tin cá nhân (CCCD, SĐT, Địa chỉ, Avatar) hoặc thực hiện đổi mật khẩu bảo mật.

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng đã đăng nhập
    participant UI as Giao diện (/profile)
    participant Ctrl as ProfileController
    participant Svc as CustomerService
    participant Repo as CustomerRepository
    participant DB as Cơ sở dữ liệu

    User->>UI: 1. Gửi form cập nhật hồ sơ (Họ tên, SĐT, CCCD, Địa chỉ)
    UI->>Ctrl: 2. PUT /api/auth/profile (UpdateProfileRequest)
    Ctrl->>Svc: 3. updateProfile(currentUserId, request)
    Svc->>Repo: 4. findByAccountId(currentUserId)
    Repo->>DB: 5. SELECT * FROM customers WHERE account_id=?
    DB-->>Repo: 6. Customer Entity
    Svc->>Svc: 7. Cập nhật các trường thông tin mới
    Svc->>Repo: 8. save(customer)
    Repo->>DB: 9. UPDATE customers SET ... WHERE id=?
    DB-->>Repo: 10. Thành công
    Repo-->>Svc: 11. Customer updated
    Svc-->>Ctrl: 12. ProfileResponse
    Ctrl-->>UI: 13. 200 OK (ApiResponse)
    UI-->>User: 14. Hiển thị Toast: "Cập nhật hồ sơ thành công"
```

---

## Nhóm 2: Khám Phá, Tìm Kiếm & Đánh Giá Công Khai

### UC05 — Sequence Diagram Tìm kiếm và lọc phòng trống (Search & Filter Rooms)
Khách hàng chọn chi nhánh và khoảng ngày nhận/trả phòng, hệ thống loại trừ các phòng đã có người đặt và trả về danh sách kèm giá theo mùa vụ.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai / Khách hàng
    participant UI as Giao diện (/rooms)
    participant Ctrl as PublicRoomController
    participant Svc as RoomSearchService
    participant PriceSvc as PriceListService
    participant Repo as RoomRepository
    participant DB as Cơ sở dữ liệu

    Guest->>UI: 1. Chọn Chi nhánh, Ngày đến/đi, Số khách, Khoảng giá
    UI->>Ctrl: 2. GET /api/public/rooms/search (params)
    Ctrl->>Svc: 3. searchAvailableRooms(branchId, checkIn, checkOut, filter)
    Svc->>Repo: 4. findBookedRoomIds(branchId, checkIn, checkOut)
    Repo->>DB: 5. SELECT room_id FROM booking_details bd JOIN bookings b ... WHERE ...
    DB-->>Repo: 6. Danh sách room_id đã bận
    Svc->>Repo: 7. findAvailableRoomTypes(branchId, excludeRoomIds)
    Repo->>DB: 8. SELECT * FROM room_types rt WHERE branch_id=?
    DB-->>Repo: 9. Danh sách RoomType
    loop Với từng hạng phòng
        Svc->>PriceSvc: 10. getEffectivePrice(roomTypeId, checkIn, checkOut)
        PriceSvc-->>Svc: 11. Giá mùa vụ thực tế áp dụng
    end
    Svc-->>Ctrl: 12. Danh sách RoomTypeDTO (kèm availableCount, effectivePrice)
    Ctrl-->>UI: 13. 200 OK (Danh sách phòng trống)
    UI-->>Guest: 14. Render lưới các hạng phòng trống có phân trang & bộ lọc
```

---

### UC06 — Sequence Diagram Xem thông tin chi nhánh (View Branch Details)
Tra cứu danh sách khách sạn chi nhánh và xem thông tin chi tiết mặt tiền, hotline, vị trí địa lý của từng chi nhánh.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai
    participant UI as Giao diện (/branches/{id})
    participant Ctrl as BranchPublicController
    participant Svc as BranchService
    participant Repo as BranchRepository
    participant DB as Cơ sở dữ liệu

    Guest->>UI: 1. Nhấp chọn xem một chi nhánh trên trang chủ
    UI->>Ctrl: 2. GET /branches/{id}
    Ctrl->>Svc: 3. getBranchDetails(branchId)
    Svc->>Repo: 4. findByIdAndIsActiveTrue(branchId)
    Repo->>DB: 5. SELECT * FROM hotel_branches WHERE id=? AND is_active=true
    DB-->>Repo: 6. HotelBranch Entity
    Svc-->>Ctrl: 7. BranchDetailDTO (gồm thông tin chi nhánh + danh sách hạng phòng)
    Ctrl-->>UI: 8. Render view branches/detail.html
    UI-->>Guest: 9. Hiển thị thông tin chi nhánh, bản đồ vị trí và các phòng tại đây
```

---

### UC07 — Sequence Diagram Xem chi tiết hạng phòng & tiện nghi (View Room Type Details)
Xem bộ ảnh slider Cloudinary, danh sách tiện nghi và thông số kỹ thuật của một hạng phòng.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách hàng
    participant UI as Giao diện (/rooms/{id})
    participant Ctrl as RoomPublicController
    participant Svc as RoomTypeService
    participant Repo as RoomTypeRepository
    participant DB as Cơ sở dữ liệu

    Guest->>UI: 1. Nhấn nút "Xem chi tiết" của hạng phòng
    UI->>Ctrl: 2. GET /rooms/{id}
    Ctrl->>Svc: 3. getRoomTypeDetail(roomTypeId)
    Svc->>Repo: 4. findByIdWithImagesAndAmenities(roomTypeId)
    Repo->>DB: 5. SELECT * FROM room_types rt LEFT JOIN room_images ri ... LEFT JOIN amenities a ...
    DB-->>Repo: 6. RoomType với đầy đủ Images và Amenities
    Svc-->>Ctrl: 7. RoomTypeDetailDTO
    Ctrl-->>UI: 8. Render view rooms/detail.html
    UI-->>Guest: 9. Hiển thị slider ảnh phòng, thông số diện tích, tiện nghi và form chọn ngày
```

---

### UC08 — Sequence Diagram Xem đánh giá của khách hàng (View Reviews & Ratings)
Tải danh sách đánh giá sao và bình luận thực tế đã được kiểm duyệt của khách lưu trú trước đó.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách hàng
    participant UI as Khối nhận xét (#reviews)
    participant Ctrl as ReviewApiController
    participant Svc as ReviewService
    participant Repo as ReviewRepository
    participant DB as Cơ sở dữ liệu

    Guest->>UI: 1. Cuộn trang đến khu vực "Đánh giá từ khách hàng"
    UI->>Ctrl: 2. GET /api/public/room-types/{id}/reviews?page=0&size=5
    Ctrl->>Svc: 3. getApprovedReviews(roomTypeId, pageable)
    Svc->>Repo: 4. findByRoomTypeIdAndStatus(roomTypeId, 'APPROVED', pageable)
    Repo->>DB: 5. SELECT * FROM reviews WHERE room_type_id=? AND status='APPROVED'
    DB-->>Repo: 6. Danh sách Review entities
    Svc-->>Ctrl: 7. Page<ReviewDTO> (kèm điểm TB sao)
    Ctrl-->>UI: 8. 200 OK (JSON)
    UI-->>Guest: 9. Hiển thị các bài nhận xét kèm số sao và ảnh chụp trải nghiệm
```

---

### UC14 — Sequence Diagram Đăng ký nhận bản tin khuyến mãi (Subscribe Newsletter)
Khách hàng nhập email ở chân trang web để nhận thông báo ưu đãi và voucher giảm giá.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách hàng
    participant UI as Form Newsletter (Footer)
    participant Ctrl as NewsletterController
    participant Svc as NewsletterService
    participant DB as Cơ sở dữ liệu

    Guest->>UI: 1. Nhập email và bấm "Đăng ký nhận tin"
    UI->>Ctrl: 2. POST /api/public/newsletter/subscribe { email }
    Ctrl->>Svc: 3. subscribe(email)
    Svc->>DB: 4. INSERT INTO newsletter_subscribers (email, created_at) VALUES (...)
    DB-->>Svc: 5. Ghi thành công
    Svc-->>Ctrl: 6. Success
    Ctrl-->>UI: 7. 200 OK { message: "Đăng ký nhận bản tin thành công!" }
    UI-->>Guest: 8. Hiển thị thông báo cảm ơn
```

---

## Nhóm 3: Đặt Phòng, Thanh Toán & Cổng Khách Hàng

### UC09 — Sequence Diagram Đặt phòng trực tuyến (Online Room Booking)
Khách hàng điền thông tin lưu trú, hệ thống giữ phòng tạm 15 phút, tính toán tiền cọc 50% và tạo đơn ở trạng thái chờ thanh toán.

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng
    participant UI as Giao diện (/booking/checkout)
    participant Ctrl as BookingController
    participant Svc as BookingService
    participant LockSvc as RoomLockService
    participant Repo as BookingRepository
    participant DB as Cơ sở dữ liệu

    Cust->>UI: 1. Nhập thông tin khách, ngày ở và bấm "Tiếp tục thanh toán"
    UI->>Ctrl: 2. POST /api/bookings/hold (branchId, roomTypeId, dates)
    Ctrl->>LockSvc: 3. holdRooms(branchId, roomTypeId, quantity, 15_MINUTES)
    LockSvc-->>Ctrl: 4. holdSessionId (Đã giữ phòng tạm)
    UI->>Ctrl: 5. POST /api/bookings/create (BookingRequest + holdSessionId)
    Ctrl->>Svc: 6. createBooking(request)
    Svc->>Svc: 7. Tính tổng tiền (totalAmount) và tiền cọc (depositAmount = 50%)
    Svc->>Repo: 8. save(booking: status='PENDING')
    Repo->>DB: 9. INSERT INTO bookings, booking_details ...
    DB-->>Repo: 10. Booking persisted (ID=105, Code='BK20261113-0001')
    Repo-->>Svc: 11. Booking Entity
    Svc-->>Ctrl: 12. BookingCreatedDTO
    Ctrl-->>UI: 13. 201 Created (Chuyển hướng sang màn hình thanh toán PayOS)
    UI-->>Cust: 14. Hiển thị trang thanh toán tiền cọc kèm đồng hồ đếm ngược 15 phút
```

---

### UC10 — Sequence Diagram Thanh toán đặt cọc trực tuyến PayOS (Online Deposit Payment)
Khách quét mã QR VietQR PayOS, PayOS gửi Webhook xác nhận tự động, hệ thống nâng trạng thái đơn sang `CONFIRMED` và gửi email.

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng
    participant UI as Giao diện (/booking/payment)
    participant PayCtrl as PaymentController
    participant PayOS as Cổng thanh toán PayOS
    participant Svc as PaymentService
    participant BookRepo as BookingRepository
    participant DB as Cơ sở dữ liệu
    participant Email as EmailService
    participant WS as WebSocketBroker

    Cust->>UI: 1. Mở trang thanh toán tiền cọc
    UI->>PayCtrl: 2. POST /api/payments/create-payos-url (bookingId)
    PayCtrl->>PayOS: 3. createPaymentLink(orderCode, amount, returnUrl, cancelUrl)
    PayOS-->>PayCtrl: 4. Trả về checkoutUrl + qrCode VietQR
    PayCtrl-->>UI: 5. Hiển thị mã QR PayOS và đếm ngược 15 phút
    Cust->>PayOS: 6. Dùng App Ngân hàng quét mã QR chuyển khoản tiền cọc
    PayOS->>PayCtrl: 7. POST /api/payments/payos-webhook (Webhook Payload + Chữ ký HMAC)
    PayCtrl->>Svc: 8. processPayOSWebhook(payload, signature)
    Svc->>Svc: 9. Xác thực chữ ký Webhook hợp lệ
    Svc->>DB: 10. INSERT INTO payments (invoice_id, amount, status='SUCCESS')
    Svc->>BookRepo: 11. updateStatus(bookingId, 'CONFIRMED')
    BookRepo->>DB: 12. UPDATE bookings SET status='CONFIRMED', deposit_amount=...
    DB-->>BookRepo: 13. Thành công
    Svc->>Email: 14. sendBookingConfirmationEmail(booking)
    Svc->>WS: 15. convertAndSend("/topic/branch/{id}/notifications", newBookingAlert)
    PayCtrl-->>PayOS: 16. 200 OK (Xác nhận webhook)
    UI->>PayCtrl: 17. Polling kiểm tra trạng thái đơn: GET /api/bookings/{code}/status
    PayCtrl-->>UI: 18. status: 'CONFIRMED'
    UI-->>Cust: 19. Chuyển hướng sang trang Thành công (/booking/success)
```

---

### UC11 — Sequence Diagram Quản lý lịch sử đặt phòng (Manage Booking History)
Khách hàng thành viên xem danh sách các chuyến đi đã đặt theo các tab trạng thái (Sắp tới, Đang ở, Đã hoàn tất, Đã hủy).

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng thành viên
    participant UI as Giao diện (/customer/bookings)
    participant Ctrl as CustomerBookingController
    participant Svc as BookingService
    participant Repo as BookingRepository
    participant DB as Cơ sở dữ liệu

    Cust->>UI: 1. Vào mục "Đơn đặt của tôi"
    UI->>Ctrl: 2. GET /customer/bookings (kèm JWT Cookie)
    Ctrl->>Svc: 3. getCustomerBookings(customerId, statusFilter, pageable)
    Svc->>Repo: 4. findByCustomerId(customerId, statusFilter, pageable)
    Repo->>DB: 5. SELECT * FROM bookings b JOIN hotel_branches hb ... WHERE customer_id=?
    DB-->>Repo: 6. Danh sách Booking entities
    Svc-->>Ctrl: 7. Page<CustomerBookingDTO>
    Ctrl-->>UI: 8. Render view customer/bookings.html
    UI-->>Cust: 9. Hiển thị danh sách các đơn đặt phòng, mã đơn, ngày lưu trú, tiền cọc
```

---

### UC12 — Sequence Diagram Hủy đơn đặt phòng & Hoàn cọc (Cancel Booking & Refund)
Khách hàng hủy đơn, hệ thống kiểm tra điều kiện trước 48 giờ để quyết định chính sách hoàn tiền cọc tự động.

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng
    participant UI as Giao diện (/customer/bookings/{id})
    participant Ctrl as CustomerBookingController
    participant Svc as BookingCancelService
    participant Repo as BookingRepository
    participant DB as Cơ sở dữ liệu
    participant Email as EmailService

    Cust->>UI: 1. Nhấn nút "Hủy đơn đặt phòng" kèm lý do hủy
    UI->>Ctrl: 2. POST /api/customer/bookings/{id}/cancel
    Ctrl->>Svc: 3. cancelBooking(bookingId, customerId, reason)
    Svc->>Repo: 4. findById(bookingId)
    Repo->>DB: 5. SELECT * FROM bookings WHERE id=?
    DB-->>Repo: 6. Booking Entity
    alt Thời điểm hủy trước giờ Check-in >= 48 giờ
        Svc->>Svc: 7. Đánh dấu isRefundEligible = true (Hoàn 100% cọc)
        Svc->>Repo: 8. updateStatus(bookingId, 'CANCELLED')
        Repo->>DB: 9. UPDATE bookings SET status='CANCELLED'
        Svc->>Email: 10. sendCancellationEmail(email, refundInfo)
        Svc-->>Ctrl: 11. CancelSuccessDTO (Được hoàn cọc)
        Ctrl-->>UI: 12. 200 OK
        UI-->>Cust: 13. Thông báo: "Hủy phòng thành công. Tiền cọc sẽ được hoàn lại trong 3-5 ngày làm việc"
    else Hủy muộn dưới 48 giờ
        Svc->>Svc: 7a. isRefundEligible = false (Không hoàn cọc theo chính sách)
        Svc->>Repo: 8a. updateStatus(bookingId, 'CANCELLED')
        Repo->>DB: 9a. UPDATE bookings SET status='CANCELLED'
        Svc-->>Ctrl: 10a. CancelSuccessDTO (Không hoàn cọc)
        Ctrl-->>UI: 11a. 200 OK
        UI-->>Cust: 12a. Thông báo: "Hủy phòng thành công. Tiền cọc không được hoàn lại do hủy muộn dưới 48h"
    end
```

---

### UC13 — Sequence Diagram Tra cứu thông tin đơn đặt phòng (Lookup Booking by Code)
Khách vãng lai tra cứu tình trạng phòng và hóa đơn nhanh bằng mã đặt phòng và số điện thoại.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai
    participant UI as Giao diện (/booking/lookup)
    participant Ctrl as BookingLookupController
    participant Svc as BookingService
    participant Repo as BookingRepository
    participant DB as Cơ sở dữ liệu

    Guest->>UI: 1. Nhập Mã đặt phòng (vd: BK20261113-0001) + Số điện thoại
    UI->>Ctrl: 2. GET /api/bookings/lookup?bookingCode=...&phone=...
    Ctrl->>Svc: 3. lookupBooking(bookingCode, phone)
    Svc->>Repo: 4. findByBookingCodeAndCustomerPhone(bookingCode, phone)
    Repo->>DB: 5. SELECT * FROM bookings b JOIN customers c ON b.customer_id = c.id WHERE ...
    DB-->>Repo: 6. Booking Entity hoặc Null
    alt Tìm thấy đơn đặt phòng
        Svc-->>Ctrl: 7. BookingSummaryDTO
        Ctrl-->>UI: 8. 200 OK (JSON)
        UI-->>Guest: 9. Hiển thị thông tin đơn, phòng đã đặt, trạng thái thanh toán và nút in phiếu
    else Không tìm thấy
        Svc-->>Ctrl: 7a. Throw ResourceNotFoundException
        Ctrl-->>UI: 8a. 404 Not Found
        UI-->>Guest: 9a. Báo lỗi: "Không tìm thấy đơn đặt phòng khớp với thông tin đã nhập"
    end
```

---

### UC15 — Sequence Diagram Đánh giá và nhận xét sau lưu trú (Post Stay Review)
Khách hàng gửi nhận xét, chấm điểm sao và tải ảnh sau khi hoàn tất thủ tục check-out.

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng
    participant UI as Giao diện (/customer/write-review)
    participant Ctrl as ReviewController
    participant Cloud as CloudinaryStorageService
    participant Svc as ReviewService
    participant Repo as ReviewRepository
    participant DB as Cơ sở dữ liệu

    Cust->>UI: 1. Chấm 1-5 sao, viết nhận xét, chọn ảnh tải lên
    opt Có ảnh đính kèm
        UI->>Ctrl: 2. POST /api/upload/image (Multipart file)
        Ctrl->>Cloud: 3. uploadImage(file, "reviews")
        Cloud-->>Ctrl: 4. Trả về secure_url
        Ctrl-->>UI: 5. imageUrl
    end
    UI->>Ctrl: 6. POST /api/customer/bookings/{id}/review (ReviewRequest)
    Ctrl->>Svc: 7. createReview(bookingId, customerId, request)
    Svc->>Svc: 8. Kiểm tra booking.status == 'CHECKED_OUT' và chưa đánh giá
    Svc->>Repo: 9. save(new Review: status='PENDING')
    Repo->>DB: 10. INSERT INTO reviews (booking_id, customer_id, rating_stars, comment_text, status) ...
    DB-->>Repo: 11. Review persisted
    Repo-->>Svc: 12. Review Entity
    Svc-->>Ctrl: 13. ReviewDTO
    Ctrl-->>UI: 14. 201 Created
    UI-->>Cust: 15. Thông báo: "Cảm ơn bạn đã gửi đánh giá. Nhận xét của bạn đang chờ kiểm duyệt!"
```

---

### UC16 — Sequence Diagram Quản lý danh sách phòng yêu thích (Wishlist Management)
Khách hàng bấm icon Trái tim để thêm hoặc xóa phòng khỏi danh sách yêu thích cá nhân.

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng
    participant UI as Nút Trái tim (Wishlist Icon)
    participant Ctrl as WishlistController
    participant Svc as WishlistService
    participant Repo as WishlistRepository
    participant DB as Cơ sở dữ liệu

    Cust->>UI: 1. Click icon Trái tim trên thẻ phòng
    UI->>Ctrl: 2. POST /api/customer/wishlist/toggle { roomTypeId }
    Ctrl->>Svc: 3. toggleWishlist(customerId, roomTypeId)
    Svc->>Repo: 4. findByCustomerIdAndRoomTypeId(customerId, roomTypeId)
    Repo->>DB: 5. SELECT * FROM wishlists WHERE customer_id=? AND room_type_id=?
    DB-->>Repo: 6. Kết quả
    alt Đã có trong danh sách -> Xóa bỏ
        Svc->>Repo: 7a. delete(wishlist)
        Repo->>DB: 8a. DELETE FROM wishlists WHERE id=?
        Svc-->>Ctrl: 9a. inWishlist = false
        Ctrl-->>UI: 10a. { inWishlist: false, message: "Đã xóa khỏi danh sách yêu thích" }
        UI-->>Cust: 11a. Icon chuyển sang màu xám
    else Chưa có -> Thêm mới
        Svc->>Repo: 7b. save(new Wishlist)
        Repo->>DB: 8b. INSERT INTO wishlists (customer_id, room_type_id) ...
        Svc-->>Ctrl: 9b. inWishlist = true
        Ctrl-->>UI: 10b. { inWishlist: true, message: "Đã lưu vào danh sách yêu thích" }
        UI-->>Cust: 11b. Icon chuyển sang màu đỏ rực rỡ
    end
```

---

## Nhóm 4: Vận Hành Lễ Tân & Buồng Phòng (Front Office Operations)

### UC17 — Sequence Diagram Quản lý sơ đồ phòng thời gian thực (Realtime Room Grid - WebSocket)
Lễ tân mở sơ đồ phòng trực quan, khi có biến động phòng (check-in/out, dọn dẹp), WebSocket STOMP phát sóng đổi màu tức thì.

```mermaid
sequenceDiagram
    autonumber
    actor Rcp as Lễ tân / Buồng phòng
    participant UI as Giao diện Sơ đồ phòng (/reception/room-grid)
    participant WS as WebSocket STOMP (/ws)
    participant Ctrl as RoomGridController
    participant Svc as FrontOfficeService
    participant Repo as RoomRepository
    participant DB as Cơ sở dữ liệu

    Rcp->>UI: 1. Truy cập trang Sơ đồ phòng trực quan
    UI->>Ctrl: 2. GET /api/branch/{branchId}/rooms/grid
    Ctrl->>Svc: 3. getRoomMatrix(branchId)
    Svc->>Repo: 4. findRoomsByBranchGroupedByFloor(branchId)
    Repo->>DB: 5. SELECT * FROM rooms r LEFT JOIN room_types rt ON r.room_type_id = rt.id ...
    DB-->>Repo: 6. Danh sách phòng theo tầng
    Svc-->>Ctrl: 7. RoomGridDTO
    Ctrl-->>UI: 8. Hiển thị ma trận phòng: Xanh (Trống), Đỏ (Đang ở), Lam (Đang dọn)
    UI->>WS: 9. STOMP subscribe("/topic/branch/" + branchId + "/rooms")
    Note over WS,UI: Lắng nghe sự kiện thay đổi màu phòng ngầm
    Note over Rcp,DB: Khi Lễ tân khác hoặc hệ thống đổi trạng thái phòng P101 sang OCCUPIED:
    Svc->>WS: 10. convertAndSend("/topic/branch/{id}/rooms", RoomStatusMessage)
    WS-->>UI: 11. Nhận message: { roomId: 101, newStatus: 'OCCUPIED' }
    UI-->>Rcp: 12. Ô phòng P101 tự động chuyển sang màu Đỏ ngay lập tức (không cần F5)
```

---

### UC21 — Sequence Diagram Đặt phòng trực tiếp tại quầy (Walk-in Booking)
Khách vãng lai đến quầy, Lễ tân kiểm tra phòng trống ngay, lập phiếu đặt tại chỗ và thu tiền cọc mặt tiền.

```mermaid
sequenceDiagram
    autonumber
    actor Rcp as Lễ tân
    participant UI as Giao diện Walk-in (/reception/walk-in)
    participant Ctrl as WalkInController
    participant Svc as WalkInService
    participant DB as Cơ sở dữ liệu

    Rcp->>UI: 1. Nhập thông tin khách vãng lai, chọn phòng trống P101, số tiền cọc
    UI->>Ctrl: 2. POST /api/branch/{branchId}/bookings/walk-in (WalkInRequest)
    Ctrl->>Svc: 3. createWalkInBooking(staffId, request)
    Svc->>DB: 4. INSERT INTO customers (full_name, phone, identity_card, account_id=null)
    Svc->>DB: 5. INSERT INTO bookings (booking_channel='DIRECT', status='RESERVED', ...)
    Svc->>DB: 6. INSERT INTO booking_details (booking_id, room_id=101, ...)
    Svc->>DB: 7. UPDATE rooms SET status='RESERVED' WHERE id=101
    DB-->>Svc: 8. Thành công
    Svc-->>Ctrl: 9. WalkInResponseDTO
    Ctrl-->>UI: 10. 201 Created
    UI-->>Rcp: 11. Thông báo đặt thành công, hiển thị nút "Làm thủ tục nhận phòng ngay"
```

---

### UC22 — Sequence Diagram Check-in nhận phòng (Check-in Procedure)
Lễ tân đối chiếu số CCCD, gán số phòng vật lý cụ thể, cập nhật trạng thái phòng sang `OCCUPIED` và giao thẻ phòng cho khách.

```mermaid
sequenceDiagram
    autonumber
    actor Rcp as Lễ tân
    participant UI as Giao diện (/reception/check-in/{id})
    participant Ctrl as CheckInController
    participant Svc as CheckInService
    participant Repo as RoomRepository
    participant DB as Cơ sở dữ liệu
    participant WS as WebSocketBroker

    Rcp->>UI: 1. Nhập số CCCD đối chiếu, chọn số phòng trống P101
    UI->>Ctrl: 2. POST /api/branch/{branchId}/bookings/{id}/check-in (CheckInRequest)
    Ctrl->>Svc: 3. processCheckIn(bookingId, assignedRoomId, cccd)
    Svc->>DB: 4. UPDATE customers SET identity_card=? WHERE id=...
    Svc->>DB: 5. UPDATE booking_details SET room_id=101, actual_check_in=NOW(), status='CHECKED_IN'
    Svc->>DB: 6. UPDATE bookings SET status='CHECKED_IN' WHERE id=?
    Svc->>Repo: 7. updateRoomStatus(101, 'OCCUPIED')
    Repo->>DB: 8. UPDATE rooms SET status='OCCUPIED' WHERE id=101
    DB-->>Repo: 9. Thành công
    Svc->>WS: 10. broadcastRoomStatus(101, 'OCCUPIED')
    Svc-->>Ctrl: 11. CheckInResultDTO
    Ctrl-->>UI: 12. 200 OK
    UI-->>Rcp: 13. Hiển thị thông báo: "Check-in thành công cho phòng P101! Bàn giao chìa khóa cho khách."
```

---

### UC23 — Sequence Diagram Ghi nhận sử dụng dịch vụ tại phòng (Record Service Usage)
Lễ tân hoặc buồng phòng tick chọn các dịch vụ minibar, giặt là phát sinh tại phòng, hệ thống tự động cộng dồn vào hóa đơn.

```mermaid
sequenceDiagram
    autonumber
    actor Rcp as Lễ tân / Buồng phòng
    participant UI as Modal Ghi nhận dịch vụ
    participant Ctrl as ServiceUsageController
    participant Svc as ServiceUsageService
    participant DB as Cơ sở dữ liệu

    Rcp->>UI: 1. Chọn phòng P101, chọn dịch vụ "Coca-cola" (SL: 2 lon)
    UI->>Ctrl: 2. POST /api/branch/{branchId}/booking-details/{detailId}/services
    Ctrl->>Svc: 3. recordServiceUsage(detailId, serviceId, quantity, staffId)
    Svc->>DB: 4. SELECT unit_price FROM hotel_services WHERE id=serviceId
    DB-->>Svc: 5. unit_price = 25.000đ
    Svc->>Svc: 6. totalPrice = 25.000 × 2 = 50.000đ
    Svc->>DB: 7. INSERT INTO service_usages (booking_detail_id, service_id, quantity, unit_price, total_price, used_at)
    Svc->>DB: 8. UPDATE invoices SET service_charge = service_charge + 50000 WHERE booking_id=...
    DB-->>Svc: 9. Cập nhật thành công
    Svc-->>Ctrl: 10. ServiceUsageDTO
    Ctrl-->>UI: 11. 201 Created
    UI-->>Rcp: 12. Toast thông báo: "Đã ghi nhận 2 lon Coca cho phòng P101 thành công"
```

---

### UC24 — Sequence Diagram Check-out và xuất hóa đơn thanh toán (Check-out & Invoice Billing)
Tổng kết chi phí phòng + dịch vụ, trừ tiền cọc, thu phần tiền còn lại, in hóa đơn VAT và đổi phòng về trạng thái dọn dẹp.

```mermaid
sequenceDiagram
    autonumber
    actor Rcp as Lễ tân
    participant UI as Giao diện (/reception/check-out/{id})
    participant Ctrl as CheckOutController
    participant Svc as CheckOutService
    participant Repo as InvoiceRepository
    participant DB as Cơ sở dữ liệu
    participant WS as WebSocketBroker

    Rcp->>UI: 1. Mở màn hình Check-out phòng P101
    UI->>Ctrl: 2. GET /reception/check-out/{bookingId}
    Ctrl->>Svc: 3. calculateFinalBill(bookingId)
    Svc->>DB: 4. Tổng hợp tiền phòng + dịch vụ minibar - tiền cọc đã đóng
    DB-->>Svc: 5. Tiền phòng: 3.000.000, Dịch vụ: 150.000, Cọc: 1.500.000 -> Còn lại: 1.650.000đ
    Svc-->>Ctrl: 6. BillCalculationDTO
    Ctrl-->>UI: 7. Hiển thị bảng chi phí tổng kết và số tiền phải thu
    Rcp->>UI: 8. Chọn phương thức "Tiền mặt" (1.650.000đ) và bấm "Xác nhận Check-out & In hóa đơn"
    UI->>Ctrl: 9. POST /api/branch/{branchId}/bookings/{id}/check-out
    Ctrl->>Svc: 10. completeCheckOut(bookingId, paymentMethod, staffId)
    Svc->>DB: 11. INSERT INTO payments (invoice_id, amount=1650000, transaction_type='FINAL_PAYMENT')
    Svc->>Repo: 12. updateInvoiceStatus(invoiceId, 'PAID', closedAt=NOW())
    Svc->>DB: 13. UPDATE bookings SET status='CHECKED_OUT'
    Svc->>DB: 14. UPDATE rooms SET status='AVAILABLE', cleaning_status='CLEANING' WHERE id=101
    Svc->>WS: 15. broadcastRoomStatus(101, 'AVAILABLE', 'CLEANING')
    Svc-->>Ctrl: 16. InvoicePrintDTO
    Ctrl-->>UI: 17. 200 OK
    UI-->>Rcp: 18. Mở cửa sổ in hóa đơn thanh toán VAT (window.print())
```

---

## Nhóm 5: Quản Lý Chi Nhánh (Branch Management)

### UC18 — Sequence Diagram Quản lý danh mục phòng và hạng phòng (Manage Rooms & Room Types)
Quản lý chi nhánh thêm mới hạng phòng, thiết lập sức chứa, giá gốc và gắn danh sách tiện nghi.

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh
    participant UI as Giao diện (/manager/rooms)
    participant Ctrl as ManagerRoomController
    participant Svc as RoomTypeService
    participant Repo as RoomTypeRepository
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: 1. Điền thông tin hạng phòng mới (Tên, Mã, Giá gốc, Sức chứa, Tiện nghi)
    UI->>Ctrl: 2. POST /api/branch/{branchId}/room-types (RoomTypeRequest)
    Ctrl->>Svc: 3. createRoomType(branchId, request)
    Svc->>Repo: 4. existsByBranchIdAndTypeCode(branchId, typeCode)
    Repo->>DB: 5. SELECT count(*) FROM room_types WHERE branch_id=? AND type_code=?
    DB-->>Repo: 6. 0 (Chưa tồn tại)
    Svc->>Repo: 7. save(roomType)
    Repo->>DB: 8. INSERT INTO room_types ...
    Svc->>DB: 9. INSERT INTO room_type_amenities (room_type_id, amenity_id) VALUES ...
    DB-->>Svc: 10. Thành công
    Svc-->>Ctrl: 11. RoomTypeDTO
    Ctrl-->>UI: 12. 201 Created
    UI-->>Mgr: 13. Thông báo tạo hạng phòng thành công và hiển thị lên danh sách
```

---

### UC19 — Sequence Diagram Quản lý bảng giá phòng theo thời điểm (Manage Seasonal Price Lists)
Thiết lập bảng giá mùa cao điểm, ngày lễ Tết áp dụng trong một khoảng thời gian cố định.

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh
    participant UI as Giao diện (/manager/pricing)
    participant Ctrl as PriceListController
    participant Svc as PriceListService
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: 1. Chọn Hạng phòng, Nhập tên đợt giá, Chọn Ngày bắt đầu/kết thúc, Mức giá
    UI->>Ctrl: 2. POST /api/branch/{branchId}/price-lists (PriceListRequest)
    Ctrl->>Svc: 3. createPriceList(branchId, request)
    Svc->>Svc: 4. Kiểm tra: endDate > startDate và price > 0
    Svc->>DB: 5. INSERT INTO price_lists (branch_id, room_type_id, price_name, start_date, end_date, price) VALUES ...
    DB-->>Svc: 6. Thành công
    Svc-->>Ctrl: 7. PriceListDTO
    Ctrl-->>UI: 8. 201 Created
    UI-->>Mgr: 9. Thông báo: "Thiết lập bảng giá mùa vụ thành công!"
```

---

### UC20 — Sequence Diagram Quản lý danh mục dịch vụ chi nhánh (Manage Hotel Services)
Quản lý bảng giá các dịch vụ ăn uống, giặt ủi, spa tính phí tại khách sạn chi nhánh.

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh
    participant UI as Giao diện (/manager/services)
    participant Ctrl as ManagerServiceController
    participant Svc as HotelServiceService
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: 1. Thêm mới dịch vụ: Tên, Mã, Nhóm danh mục, Đơn vị tính, Đơn giá
    UI->>Ctrl: 2. POST /api/branch/{branchId}/services (ServiceRequest)
    Ctrl->>Svc: 3. createService(branchId, request)
    Svc->>DB: 4. INSERT INTO hotel_services (branch_id, category_id, service_code, service_name, unit, unit_price, is_active)
    DB-->>Svc: 5. Ghi thành công
    Svc-->>Ctrl: 6. HotelServiceDTO
    Ctrl-->>UI: 7. 201 Created
    UI-->>Mgr: 8. Cập nhật bảng danh mục dịch vụ trên giao diện
```

---

### UC25 — Sequence Diagram Quản lý nhân viên chi nhánh (Manage Branch Staff)
Cấp tài khoản nội bộ và phân quyền cho Lễ tân, Buồng phòng tại chi nhánh.

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh
    participant UI as Giao diện (/manager/staff)
    participant Ctrl as StaffController
    participant Svc as StaffService
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: 1. Nhập thông tin nhân viên (Họ tên, Email, Vai trò: RECEPTIONIST / HOUSEKEEPER)
    UI->>Ctrl: 2. POST /api/branch/{branchId}/staff (CreateStaffRequest)
    Ctrl->>Svc: 3. createStaffAccount(branchId, request)
    Svc->>Svc: 4. Sinh mật khẩu ngẫu nhiên & mã hóa BCrypt
    Svc->>DB: 5. INSERT INTO accounts (username, password_hash, role, branch_id, ...) VALUES (...)
    DB-->>Svc: 6. Thành công
    Svc-->>Ctrl: 7. StaffDTO
    Ctrl-->>UI: 8. 201 Created
    UI-->>Mgr: 9. Hiển thị nhân viên mới trong danh sách nhân sự chi nhánh
```

---

### UC26 — Sequence Diagram Xem báo cáo thống kê chi nhánh (Branch Reports & Analytics)
Xem thống kê doanh thu, tỷ lệ lấp đầy phòng dạng biểu đồ Chart.js theo tháng.

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh
    participant UI as Giao diện Báo cáo (/manager/reports)
    participant Ctrl as ManagerReportController
    participant Svc as BranchReportService
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: 1. Chọn tháng và năm cần xem báo cáo
    UI->>Ctrl: 2. GET /api/branch/{branchId}/reports?month=12&year=2026
    Ctrl->>Svc: 3. generateBranchReport(branchId, month, year)
    Svc->>DB: 4. SELECT SUM(room_charge), SUM(service_charge) FROM invoices WHERE ...
    Svc->>DB: 5. SELECT COUNT(*) FROM booking_details WHERE ...
    DB-->>Svc: 6. Dữ liệu tổng hợp theo từng ngày
    Svc-->>Ctrl: 7. BranchReportDTO (kèm số liệu mảng cho Chart.js)
    Ctrl-->>UI: 8. 200 OK (JSON)
    UI-->>Mgr: 9. Vẽ biểu đồ đường doanh thu và biểu đồ tròn cơ cấu chi phí
```

---

## Nhóm 6: Quản Trị Hệ Thống Toàn Chuỗi (Admin)

### UC27 — Sequence Diagram Quản lý chuỗi chi nhánh khách sạn (Manage Chain Branches)
Admin thêm mới hoặc chỉnh sửa thông tin chi nhánh khách sạn trên toàn quốc.

```mermaid
sequenceDiagram
    autonumber
    actor Adm as Chủ chuỗi / Admin
    participant UI as Giao diện (/admin/branches)
    participant Ctrl as AdminBranchController
    participant Svc as BranchManagementService
    participant DB as Cơ sở dữ liệu

    Adm->>UI: 1. Nhập thông tin chi nhánh mới: Tên, Mã, Thành phố, Địa chỉ, Hotline, Ảnh
    UI->>Ctrl: 2. POST /api/admin/branches (BranchCreateRequest)
    Ctrl->>Svc: 3. createBranch(request)
    Svc->>DB: 4. INSERT INTO hotel_branches (branch_code, branch_name, city, address, phone, ...) VALUES (...)
    DB-->>Svc: 5. Thành công
    Svc-->>Ctrl: 6. HotelBranchDTO
    Ctrl-->>UI: 7. 201 Created
    UI-->>Adm: 8. Thông báo: "Thêm chi nhánh khách sạn mới thành công!"
```

---

### UC28 — Sequence Diagram Quản lý toàn bộ tài khoản và phân quyền (Account & RBAC Management)
Admin quản lý danh sách tài khoản người dùng, phân vai trò quản lý chi nhánh và khóa tài khoản vi phạm.

```mermaid
sequenceDiagram
    autonumber
    actor Adm as Quản trị viên (Admin)
    participant UI as Giao diện (/admin/accounts)
    participant Ctrl as AdminAccountController
    participant Svc as AccountManagementService
    participant DB as Cơ sở dữ liệu

    Adm->>UI: 1. Chọn tài khoản và thay đổi Role (vd: Gán ROLE_MANAGER cho Chi nhánh Đà Nẵng)
    UI->>Ctrl: 2. PUT /api/admin/accounts/{id}/role { role: 'ROLE_MANAGER', branchId: 2 }
    Ctrl->>Svc: 3. assignRoleAndBranch(accountId, role, branchId)
    Svc->>DB: 4. UPDATE accounts SET role='ROLE_MANAGER', branch_id=2 WHERE id=?
    DB-->>Svc: 5. Cập nhật thành công
    Svc-->>Ctrl: 6. Success
    Ctrl-->>UI: 7. 200 OK
    UI-->>Adm: 8. Hiển thị thông báo cập nhật phân quyền thành công
```

---

### UC29 — Sequence Diagram Xem báo cáo doanh thu toàn chuỗi (Chain Revenue & Performance Reports)
Admin xem KPI tổng thể toàn chuỗi và biểu đồ so sánh hiệu quả kinh doanh giữa các khách sạn chi nhánh.

```mermaid
sequenceDiagram
    autonumber
    actor Adm as Quản trị viên (Admin)
    participant UI as Giao diện (/admin/reports)
    participant Ctrl as AdminReportController
    participant Svc as ChainReportService
    participant DB as Cơ sở dữ liệu

    Adm->>UI: 1. Truy cập trang Báo cáo toàn chuỗi
    UI->>Ctrl: 2. GET /api/admin/reports/comparison?year=2026
    Ctrl->>Svc: 3. getChainComparisonReport(year)
    Svc->>DB: 4. SELECT hb.branch_name, SUM(i.total_amount) FROM invoices i JOIN bookings b ... GROUP BY hb.id
    DB-->>Svc: 5. Doanh thu từng chi nhánh
    Svc-->>Ctrl: 6. ChainReportDTO (kèm số liệu biểu đồ cột so sánh)
    Ctrl-->>UI: 7. 200 OK
    UI-->>Adm: 8. Hiển thị biểu đồ xếp hạng doanh thu các chi nhánh và tỷ lệ tăng trưởng
```

---

## Nhóm 7: Dịch Vụ Kỹ Thuật Bổ Trợ (Included Technical Services)

### UC30 — Sequence Diagram Tải lên hình ảnh lên Cloud Storage (Upload Image to Cloudinary)
Tải ảnh phòng, ảnh chi nhánh hoặc ảnh nhận xét lên dịch vụ đám mây Cloudinary CDN và nhận về URL an toàn.

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng / Nhân viên
    participant UI as Giao diện Upload
    participant Ctrl as UploadApiController
    participant Svc as CloudinaryStorageService
    participant Cloud as Cloudinary CDN API

    User->>UI: 1. Kéo thả file ảnh (JPG/PNG/WebP <= 5MB)
    UI->>Ctrl: 2. POST /api/upload/image (Multipart file, folder="rooms")
    Ctrl->>Svc: 3. uploadImage(file, folder)
    Svc->>Svc: 4. Validate định dạng và dung lượng ảnh
    Svc->>Cloud: 5. API Upload (secure=true, folder="rooms")
    Cloud-->>Svc: 6. Trả về { secure_url, public_id, format, bytes }
    Svc-->>Ctrl: 7. UploadResultDTO
    Ctrl-->>UI: 8. 200 OK (JSON)
    UI-->>User: 9. Hiển thị ảnh xem trước (Preview) ngay trên form
```

---

### UC31 — Sequence Diagram Gửi email thông báo tự động (Send Notification Email)
Hệ thống tự động kích hoạt gửi email xác nhận đặt phòng, mã OTP hoặc thông báo hủy phòng.

```mermaid
sequenceDiagram
    autonumber
    participant System as Hệ thống UTEHotel
    participant EmailSvc as EmailService
    participant Template as ThymeleafTemplateEngine
    participant Smtp as Mail Server (SMTP Gmail)
    actor Cust as Khách hàng

    System->>EmailSvc: 1. sendBookingConfirmationEmail(booking)
    EmailSvc->>Template: 2. process("email/booking-confirmed.html", context)
    Template-->>EmailSvc: 3. Nội dung email HTML hoàn chỉnh
    EmailSvc->>Smtp: 4. send(MimeMessage)
    Smtp-->>Cust: 5. Chuyển thư vào hộp thư Inbox của khách hàng
    Smtp-->>EmailSvc: 6. Email sent successfully
    EmailSvc-->>System: 7. Hoàn tất tác vụ gửi email ngầm (Async)
```
