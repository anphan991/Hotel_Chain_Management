# Biểu Đồ Tuần Tự (Sequence Diagrams) — Website Quản Lý Chuỗi Khách Sạn UTEHotel

Tài liệu đặc tả **Biểu đồ Tuần tự (Sequence Diagram)** cho toàn bộ **35 Use Cases (`UC01`–`UC35`)** của hệ thống chuỗi khách sạn **UTEHotel**, bám sát định dạng phần *Biểu đồ Tuần tự (Sequence Diagram)* trong tài liệu mẫu chuẩn môn học `docs/example/KhaoSat_PhanTichHeThong.docx` và **đồng nhất 100% mã UC** với `USE_CASES.md`, `UC_SPECIFICATIONS.md`, `UI_SPECIFICATION.md` và `API_SPECIFICATION.md`.

Toàn bộ các biểu đồ được xây dựng bằng **mã Mermaid tiêu chuẩn (`sequenceDiagram`)**, phản ánh chính xác kiến trúc Spring Boot 3.3 MVC + REST API:
$$\text{Actor} \longrightarrow \text{UI / View (Thymeleaf / JS)} \longrightarrow \text{Controller} \longrightarrow \text{Service} \longrightarrow \text{Repository} \longrightarrow \text{Database (RDBMS)}$$
cùng các dịch vụ ngoại vi: `PayOS Gateway (VietQR)`, `Cloudinary Storage (+ local /uploads/** fallback)`, `Email Service (SMTP Async)`, `WebSocket STOMP Broker`, `Gemini AI Service (gemini-2.5-flash)`.

---

## Mục Lục Danh Sách Sequence Diagrams (UC01 – UC35)

- **Nhóm 1: Xác thực & Tài khoản (`UC01`–`UC04`, `UC11`–`UC12`)**
  - [UC01: Đăng ký tài khoản (Sign up)](#uc01--sequence-diagram-đăng-ký-tài-khoản-sign-up)
  - [UC02: Đăng nhập (Sign in)](#uc02--sequence-diagram-đăng-nhập-sign-in)
  - [UC03: Đăng xuất (Sign out)](#uc03--sequence-diagram-đăng-xuất-sign-out)
  - [UC04: Khôi phục mật khẩu (Password Recovery - OTP)](#uc04--sequence-diagram-khôi-phục-mật-khẩu-password-recovery---otp)
  - [UC11: Quản lý hồ sơ cá nhân (Profile & Avatar)](#uc11--sequence-diagram-quản-lý-hồ-sơ-cá-nhân-profile--avatar)
  - [UC12: Đổi mật khẩu (Change Password)](#uc12--sequence-diagram-đổi-mật-khẩu-change-password)
- **Nhóm 2: Khám phá, Tìm kiếm & Trợ lý AI Công khai (`UC05`–`UC08`, `UC35`)**
  - [UC05: Tìm kiếm phòng trống (Search & Filter Rooms)](#uc05--sequence-diagram-tìm-kiếm-phòng-trống-search--filter-rooms)
  - [UC06: Xem thông tin chi nhánh & Đăng ký nhận tin (Branch Info & Newsletter)](#uc06--sequence-diagram-xem-thông-tin-chi-nhánh--đăng-ký-nhận-tin-branch-info--newsletter)
  - [UC07: Xem chi tiết loại phòng & tiện nghi (Room Type Details)](#uc07--sequence-diagram-xem-chi-tiết-loại-phòng--tiện-nghi-room-type-details)
  - [UC08: Xem đánh giá phòng (View Reviews & Ratings)](#uc08--sequence-diagram-xem-đánh-giá-phòng-view-reviews--ratings)
  - [UC35: Tư vấn đặt phòng qua Chatbot AI (AI Chatbot Assistant)](#uc35--sequence-diagram-tư-vấn-đặt-phòng-qua-chatbot-ai-ai-chatbot-assistant)
- **Nhóm 3: Đặt Phòng, Thanh Toán PayOS & Cổng Khách Hàng (`UC09`–`UC10`, `UC13`–`UC16`)**
  - [UC09: Đặt phòng trực tuyến (Online Room Booking)](#uc09--sequence-diagram-đặt-phòng-trực-tuyến-online-room-booking)
  - [UC10: Thanh toán cọc trực tuyến PayOS (Online Deposit Payment)](#uc10--sequence-diagram-thanh-toán-cọc-trực-tuyến-payos-online-deposit-payment)
  - [UC13: Quản lý lịch sử đặt phòng & Tra cứu đơn (Booking History & Lookup)](#uc13--sequence-diagram-quản-lý-lịch-sử-đặt-phòng--tra-cứu-đơn-booking-history--lookup)
  - [UC14: Hủy đặt phòng & Hoàn cọc 48h (Cancel Booking & Refund)](#uc14--sequence-diagram-hủy-đặt-phòng--hoàn-cọc-48h-cancel-booking--refund)
  - [UC15: Đánh giá và phản hồi sau lưu trú (Post-Stay Review)](#uc15--sequence-diagram-đánh-giá-và-phản-hồi-sau-lưu-trú-post-stay-review)
  - [UC16: Quản lý phòng yêu thích (Wishlist Management)](#uc16--sequence-diagram-quản-lý-phòng-yêu-thích-wishlist-management)
- **Nhóm 4: Vận Hành Lễ Tân & Buồng Phòng (`UC17`, `UC32`–`UC34`)**
  - [UC17: Theo dõi sơ đồ phòng thời gian thực & Dọn phòng (Realtime Room Grid & Housekeeping)](#uc17--sequence-diagram-theo-dõi-sơ-đồ-phòng-thời-gian-thực--dọn-phòng-realtime-room-grid--housekeeping)
  - [UC32: Đặt phòng tại quầy & Thực hiện check-in (Walk-in & Check-in)](#uc32--sequence-diagram-đặt-phòng-tại-quầy--thực-hiện-check-in-walk-in--check-in)
  - [UC33: Ghi nhận dịch vụ phòng (Record Service Usage)](#uc33--sequence-diagram-ghi-nhận-dịch-vụ-phòng-record-service-usage)
  - [UC34: Thực hiện check-out và quyết toán (Check-out & Invoice Print)](#uc34--sequence-diagram-thực-hiện-check-out-và-quyết-toán-check-out--invoice-print)
- **Nhóm 5: Quản Lý Chi Nhánh (`UC18`–`UC22`)**
  - [UC18: Quản lý phòng và loại phòng (Manage Rooms & Room Types)](#uc18--sequence-diagram-quản-lý-phòng-và-loại-phòng-manage-rooms--room-types)
  - [UC19: Quản lý bảng giá phòng theo mùa vụ (Manage Seasonal Price Lists)](#uc19--sequence-diagram-quản-lý-bảng-giá-phòng-theo-mùa-vụ-manage-seasonal-price-lists)
  - [UC20: Quản lý dịch vụ chi nhánh (Manage Branch Services)](#uc20--sequence-diagram-quản-lý-dịch-vụ-chi-nhánh-manage-branch-services)
  - [UC21: Quản lý nhân viên chi nhánh (Manage Branch Staff)](#uc21--sequence-diagram-quản-lý-nhân-viên-chi-nhánh-manage-branch-staff)
  - [UC22: Xem báo cáo doanh thu chi nhánh (Branch Revenue Reports)](#uc22--sequence-diagram-xem-báo-cáo-doanh-thu-chi-nhánh-branch-revenue-reports)
- **Nhóm 6: Quản Trị Hệ Thống Toàn Chuỗi (`UC23`–`UC29`)**
  - [UC23: Xem báo cáo tổng quan toàn chuỗi (Chain Executive Dashboard)](#uc23--sequence-diagram-xem-báo-cáo-tổng-quan-toàn-chuỗi-chain-executive-dashboard)
  - [UC24: Quản lý chi nhánh (Manage Chain Branches)](#uc24--sequence-diagram-quản-lý-chi-nhánh-manage-chain-branches)
  - [UC25: Quản trị tài khoản và phân quyền (Account & RBAC Management)](#uc25--sequence-diagram-quản-trị-tài-khoản-và-phân-quyền-account--rbac-management)
  - [UC26: Thiết lập chính sách VIP (VIP Tier Policy — Chain & Branch)](#uc26--sequence-diagram-thiết-lập-chính-sách-vip-vip-tier-policy--chain--branch)
  - [UC27: Quản lý danh mục dùng chung (Shared Master Catalogs)](#uc27--sequence-diagram-quản-lý-danh-mục-dùng-chung-shared-master-catalogs)
  - [UC28: Kiểm duyệt đánh giá (Review Moderation)](#uc28--sequence-diagram-kiểm-duyệt-đánh-giá-review-moderation)
  - [UC29: Xem báo cáo tài chính toàn chuỗi (Chain Financial Comparison & Export)](#uc29--sequence-diagram-xem-báo-cáo-tài-chính-toàn-chuỗi-chain-financial-comparison--export)
- **Nhóm 7: Dịch Vụ Kỹ Thuật Bổ Trợ (`UC30`–`UC31`)**
  - [UC30: Tải lên hình ảnh (Upload Image — Cloudinary / Local Fallback)](#uc30--sequence-diagram-tải-lên-hình-ảnh-upload-image--cloudinary--local-fallback)
  - [UC31: Gửi email thông báo tự động (Async Notification Email)](#uc31--sequence-diagram-gửi-email-thông-báo-tự-động-async-notification-email)

---

## Nhóm 1: Xác Thực & Tài Khoản

### UC01 — Sequence Diagram Đăng ký tài khoản (Sign up)
Khách vãng lai gửi biểu mẫu đăng ký, hệ thống kiểm tra trùng lặp, mã hóa mật khẩu BCrypt, tạo tài khoản + hồ sơ `Customer` và gửi email xác nhận tài khoản (`«include»` UC31).

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai
    participant UI as Giao diện (/register)
    participant Ctrl as AuthController / AuthApiController
    participant Svc as AuthService
    participant Repo as AccountRepository & CustomerRepository
    participant DB as Cơ sở dữ liệu
    participant Email as EmailService (UC31)

    Guest->>UI: Nhập họ tên, username, email, SĐT, mật khẩu
    UI->>Ctrl: POST /register hoặc POST /api/auth/register
    Ctrl->>Svc: register(RegisterRequest)
    Svc->>Repo: existsByUsername / existsByEmail
    Repo->>DB: SELECT count(*) FROM accounts WHERE username=? OR email=?
    DB-->>Repo: Kết quả
    alt Hợp lệ & chưa trùng
        Svc->>Svc: Mã hóa mật khẩu (BCrypt) & sinh confirmation_token
        Svc->>Repo: save(Account[ROLE_CUSTOMER], Customer[STANDARD])
        Repo->>DB: INSERT INTO accounts, customers ...
        DB-->>Repo: Lưu thành công
        Svc->>Email: sendAccountConfirmationEmail(email, token)
        Svc-->>Ctrl: Thành công
        Ctrl-->>UI: Redirect /login hoặc 201 Created
        UI-->>Guest: Thông báo đăng ký thành công & kiểm tra email xác nhận
    else Trùng username hoặc email
        Svc-->>Ctrl: Throw DuplicateResourceException
        Ctrl-->>UI: 409 Conflict / hiển thị lỗi form
        UI-->>Guest: Báo lỗi trùng tên đăng nhập hoặc email
    end
```

---

### UC02 — Sequence Diagram Đăng nhập (Sign in)
Xác thực tài khoản qua Spring Security, sinh JWT token lưu trong HttpOnly Cookie `ACCESS_TOKEN` (cho Web) hoặc trả Bearer token (cho `/api/**`) và điều hướng theo vai trò.

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng (Mọi Actor)
    participant UI as Giao diện (/login)
    participant Ctrl as SecurityFilter / AuthApiController
    participant AuthMgr as AuthenticationManager
    participant Jwt as JwtTokenProvider
    participant DB as Cơ sở dữ liệu

    User->>UI: Nhập Username/Email + Mật khẩu
    UI->>Ctrl: POST /login hoặc POST /api/auth/login
    Ctrl->>AuthMgr: authenticate(UsernamePasswordAuthenticationToken)
    AuthMgr->>DB: SELECT * FROM accounts WHERE username=? OR email=?
    DB-->>AuthMgr: Account Entity (passwordHash, role, branchId, isActive)
    alt Mật khẩu đúng & is_active = true
        AuthMgr-->>Ctrl: Authentication (CustomUserDetails)
        Ctrl->>Jwt: generateToken(userDetails)
        Jwt-->>Ctrl: accessToken (JWT)
        Ctrl->>Ctrl: Set HttpOnly Cookie 'ACCESS_TOKEN'
        Ctrl-->>UI: 302 Redirect theo Role / 200 OK (JWT JSON)
        UI-->>User: Vào trang làm việc phù hợp (Customer / Reception / Housekeeping / Manager / Admin)
    else Sai thông tin hoặc tài khoản bị khóa
        AuthMgr-->>Ctrl: Throw AuthenticationException
        Ctrl-->>UI: Redirect /login?error=true hoặc 401/403
        UI-->>User: Thông báo sai thông tin hoặc tài khoản bị vô hiệu hóa
    end
```

---

### UC03 — Sequence Diagram Đăng xuất (Sign out)
Hủy `SecurityContext`, xóa cookie `ACCESS_TOKEN` và `JSESSIONID`, đưa người dùng về trạng thái khách vãng lai.

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng đã đăng nhập
    participant UI as Navbar Header
    participant Ctrl as SecurityConfig / AuthApiController
    participant Ctx as SecurityContextHolder

    User->>UI: Nhấn nút "Đăng xuất"
    UI->>Ctrl: POST /logout hoặc POST /api/auth/logout
    Ctrl->>Ctx: clearContext() & invalidateHttpSession()
    Ctrl->>Ctrl: Xóa Cookie 'ACCESS_TOKEN' & 'JSESSIONID' (Max-Age=0)
    Ctrl-->>UI: Redirect /login?logout=true hoặc 200 OK
    UI-->>User: Chuyển hướng về trang đăng nhập kèm thông báo
```

---

### UC04 — Sequence Diagram Khôi phục mật khẩu (Password Recovery - OTP)
Người dùng yêu cầu quên mật khẩu, nhận mã OTP qua email (`«include»` UC31) và thiết lập lại mật khẩu mới.

```mermaid
sequenceDiagram
    autonumber
    actor User as Khách vãng lai / Khách hàng
    participant UI as Giao diện (/forgot-password, /reset-password)
    participant Ctrl as AuthController / AuthApiController
    participant Svc as AuthService
    participant Repo as AccountRepository
    participant DB as Cơ sở dữ liệu
    participant Email as EmailService (UC31)

    User->>UI: Nhập email đã đăng ký
    UI->>Ctrl: POST /forgot-password hoặc POST /api/auth/forgot-password
    Ctrl->>Svc: requestPasswordResetOtp(email)
    Svc->>Repo: findByEmail(email)
    Repo->>DB: SELECT * FROM accounts WHERE email=?
    DB-->>Repo: Account (nếu tồn tại)
    opt Email tồn tại
        Svc->>Svc: Sinh mã OTP 6 số (hạn 15 phút)
        Svc->>Email: sendPasswordResetEmail(email, otp)
    end
    Svc-->>Ctrl: Hoàn tất (không lộ sự tồn tại email)
    Ctrl-->>UI: Chuyển sang trang nhập OTP (/reset-password)
    User->>UI: Nhập mã OTP + mật khẩu mới
    UI->>Ctrl: POST /reset-password hoặc POST /api/auth/reset-password
    Ctrl->>Svc: resetPasswordWithOtp(email, otp, newPassword)
    alt OTP hợp lệ & còn hạn
        Svc->>Repo: Cập nhật passwordHash (BCrypt) & vô hiệu hóa OTP
        Repo->>DB: UPDATE accounts SET password_hash=? WHERE id=?
        Ctrl-->>UI: Thành công -> Redirect /login
        UI-->>User: Thông báo đặt lại mật khẩu thành công
    else OTP sai hoặc hết hạn
        Ctrl-->>UI: 400 Bad Request / thông báo lỗi OTP
        UI-->>User: Yêu cầu kiểm tra lại mã hoặc gửi lại OTP
    end
```

---

### UC11 — Sequence Diagram Quản lý hồ sơ cá nhân (Profile & Avatar)
Xem và cập nhật thông tin cá nhân (họ tên, SĐT, CCCD/Passport, địa chỉ), điểm thưởng/hạng VIP và tải ảnh đại diện (`«include»` UC30).

```mermaid
sequenceDiagram
    autonumber
    actor User as Khách hàng / Nhân sự
    participant UI as Giao diện (/customer/profile hoặc /profile)
    participant Ctrl as CustomerProfileController / AccountProfileController
    participant Cloud as CloudinaryStorageService (UC30)
    participant Svc as AccountProfileService
    participant DB as Cơ sở dữ liệu

    opt Tải ảnh đại diện mới
        User->>UI: Chọn tệp ảnh avatar (<= 5MB)
        UI->>Ctrl: POST /customer/profile/avatar hoặc POST /api/auth/avatar
        Ctrl->>Cloud: uploadImage(file, "avatars")
        Cloud-->>Ctrl: ImageUploadResultDTO (imageUrl)
        Ctrl->>DB: UPDATE accounts SET avatar_url=? WHERE id=?
    end
    User->>UI: Chỉnh sửa họ tên, SĐT, CCCD, địa chỉ và nhấn "Lưu"
    UI->>Ctrl: POST /customer/profile hoặc PUT /api/auth/profile
    Ctrl->>Svc: updateProfile(currentUserId, request)
    Svc->>DB: UPDATE accounts, customers SET ... WHERE id=?
    DB-->>Svc: Cập nhật thành công
    Svc-->>Ctrl: UserProfileDTO
    Ctrl-->>UI: Redirect / 200 OK
    UI-->>User: Hiển thị thông báo cập nhật hồ sơ thành công
```

---

### UC12 — Sequence Diagram Đổi mật khẩu (Change Password)
Người dùng đã đăng nhập xác nhận mật khẩu hiện tại (hoặc token mật khẩu tạm do Admin cấp từ UC25) và lưu mật khẩu mới.

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng đã đăng nhập
    participant UI as Giao diện (/customer/change-password, /profile/change-password)
    participant Ctrl as ProfileController / AuthApiController
    participant Svc as AccountProfileService
    participant DB as Cơ sở dữ liệu

    User->>UI: Nhập mật khẩu hiện tại, mật khẩu mới và xác nhận
    UI->>Ctrl: POST /customer/change-password hoặc PUT /api/auth/change-password
    Ctrl->>Svc: changePassword(accountId, currentPwd, newPwd)
    Svc->>DB: SELECT password_hash FROM accounts WHERE id=?
    DB-->>Svc: passwordHash
    alt Mật khẩu hiện tại khớp & mật khẩu mới hợp lệ
        Svc->>Svc: Mã hóa BCrypt mật khẩu mới
        Svc->>DB: UPDATE accounts SET password_hash=? WHERE id=?
        DB-->>Svc: Thành công
        Ctrl-->>UI: 200 OK / Flash thông báo thành công
        UI-->>User: Thông báo đổi mật khẩu thành công
    else Mật khẩu hiện tại không đúng
        Ctrl-->>UI: 400 Bad Request / Lỗi validation
        UI-->>User: Thông báo mật khẩu hiện tại không chính xác
    end
```

---

## Nhóm 2: Khám Phá, Tìm Kiếm & Trợ Lý AI Công Khai

### UC05 — Sequence Diagram Tìm kiếm phòng trống (Search & Filter Rooms)
Khách tìm kiếm phòng theo chi nhánh, ngày đến/đi, số khách, tầm giá và tiện nghi; hệ thống loại trừ các phòng đã có đơn giữ/đặt trùng ngày và tính giá động theo mùa vụ.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai / Khách hàng
    participant UI as Giao diện (/rooms)
    participant Ctrl as RoomPublicController / PublicCatalogApiController
    participant Svc as RoomSearchService
    participant PriceSvc as PriceListService
    participant Repo as RoomRepository & RoomTypeRepository
    participant DB as Cơ sở dữ liệu

    Guest->>UI: Chọn Chi nhánh, Ngày đến/đi, Số khách, Bộ lọc giá/tiện nghi
    UI->>Ctrl: GET /rooms hoặc GET /api/public/rooms/search
    Ctrl->>Svc: searchAvailableRoomTypes(filter)
    Svc->>Repo: findBusyRoomIds(branchId, checkIn, checkOut)
    Repo->>DB: SELECT bd.room_id FROM booking_details bd JOIN bookings b ...
    DB-->>Repo: Danh sách room_id đang bận/giữ chỗ
    Svc->>Repo: findMatchingRoomTypes(branchId, filters)
    Repo->>DB: SELECT * FROM room_types rt WHERE ...
    DB-->>Repo: Danh sách RoomType
    loop Với từng hạng phòng
        Svc->>PriceSvc: calculateEffectivePrice(roomTypeId, checkIn, checkOut)
        PriceSvc-->>Svc: Giá áp dụng thực tế theo bảng giá mùa vụ
    end
    Svc-->>Ctrl: Page<RoomTypeSearchResultDTO> (kèm availableCount)
    Ctrl-->>UI: Render public/rooms/list.html hoặc 200 OK JSON
    UI-->>Guest: Hiển thị danh sách hạng phòng trống cùng giá và bộ lọc
```

---

### UC06 — Sequence Diagram Xem thông tin chi nhánh & Đăng ký nhận tin (Branch Info & Newsletter)
Xem danh sách chi nhánh đang hoạt động, xem chi tiết từng chi nhánh hoặc đăng ký nhận bản tin ưu đãi qua Footer.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai / Khách hàng
    participant UI as Giao diện (/branches, /branches/{id}, Footer)
    participant Ctrl as BranchPublicController / PublicCatalogApiController
    participant Svc as RoomSearchService
    participant DB as Cơ sở dữ liệu

    Guest->>UI: Chọn xem chi nhánh
    UI->>Ctrl: GET /branches/{id} hoặc GET /api/public/branches/{id}
    Ctrl->>Svc: getBranchDetail(branchId)
    Svc->>DB: SELECT * FROM hotel_branches WHERE id=? AND is_active=true
    DB-->>Svc: HotelBranch + danh sách RoomType tại chi nhánh
    Ctrl-->>UI: Render public/branches/detail.html
    UI-->>Guest: Hiển thị địa chỉ, hotline, hạng sao và hạng phòng tại chi nhánh

    opt Đăng ký nhận bản tin khuyến mãi (PUB06)
        Guest->>UI: Nhập email ở Footer và nhấn "Đăng ký"
        UI->>Ctrl: POST /api/public/newsletter/subscribe { email }
        Ctrl->>DB: INSERT INTO newsletter_subscribers (email, is_active) ...
        Ctrl-->>UI: 200 OK
        UI-->>Guest: Hiển thị thông báo đăng ký nhận ưu đãi thành công
    end
```

---

### UC07 — Sequence Diagram Xem chi tiết loại phòng & tiện nghi (Room Type Details)
Hiển thị thông số hạng phòng, bộ ảnh gallery, tiện nghi kèm icon và giá theo mùa vụ.

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai / Khách hàng
    participant UI as Giao diện (/rooms/{id})
    participant Ctrl as RoomPublicController / PublicCatalogApiController
    participant Svc as RoomSearchService
    participant DB as Cơ sở dữ liệu

    Guest->>UI: Nhấp xem chi tiết hạng phòng
    UI->>Ctrl: GET /rooms/{id} hoặc GET /api/public/room-types/{id}
    Ctrl->>Svc: getRoomTypeDetail(roomTypeId)
    Svc->>DB: SELECT * FROM room_types JOIN room_images, room_type_amenities, amenities ...
    DB-->>Svc: RoomType + Images + Amenities
    Svc-->>Ctrl: RoomTypeDetailDTO
    Ctrl-->>UI: Render public/rooms/detail.html
    UI-->>Guest: Hiển thị slider ảnh, tiện nghi, giá đêm và khung chọn ngày đặt
```

---

### UC08 — Sequence Diagram Xem đánh giá phòng (View Reviews & Ratings)
Tải danh sách đánh giá đã được duyệt (`APPROVED`) và điểm sao trung bình trên trang chi tiết hạng phòng (`«extend»` UC07).

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai / Khách hàng
    participant UI as Khối nhận xét (#reviews)
    participant Ctrl as PublicCatalogApiController
    participant Svc as RoomSearchService
    participant Repo as ReviewRepository
    participant DB as Cơ sở dữ liệu

    Guest->>UI: Xem khu vực đánh giá khách hàng trên trang phòng
    UI->>Ctrl: GET /api/public/room-types/{id}/reviews?page=0&size=5
    Ctrl->>Svc: getApprovedReviews(roomTypeId, pageable)
    Svc->>Repo: findByRoomTypeIdAndStatus(roomTypeId, APPROVED, pageable)
    Repo->>DB: SELECT * FROM reviews WHERE room_type_id=? AND status='APPROVED'
    DB-->>Repo: Page<Review>
    Svc-->>Ctrl: Page<ReviewDTO> + điểm trung bình sao
    Ctrl-->>UI: 200 OK JSON
    UI-->>Guest: Hiển thị số sao, nhận xét và ảnh thực tế của khách lưu trú
```

---

### UC35 — Sequence Diagram Tư vấn đặt phòng qua Chatbot AI (AI Chatbot Assistant)
Khách hỏi chính sách khách sạn hoặc tìm phòng qua widget chat; hệ thống kiểm duyệt guardrail, truy vấn phòng từ CSDL và gọi Gemini API (`gemini-2.5-flash`).

```mermaid
sequenceDiagram
    autonumber
    actor Guest as Khách vãng lai / Khách hàng
    participant UI as Chatbot Widget (#chatbot-widget)
    participant Ctrl as ChatbotApiController
    participant Guard as ChatbotGuardrail
    participant Svc as HotelChatbotService
    participant DB as Cơ sở dữ liệu
    participant AI as GeminiClient (gemini-2.5-flash)

    Guest->>UI: Nhập câu hỏi hoặc bấm Quick Prompt
    UI->>Ctrl: POST /api/chatbot/chat { message }
    Ctrl->>Svc: chat(message)
    Svc->>Guard: validate(message)
    alt Câu hỏi ngoài phạm vi / vi phạm guardrail
        Guard-->>Svc: Rejected
        Svc-->>Ctrl: Phản hồi từ chối lịch sự & gợi ý chủ đề UTEHotel
        Ctrl-->>UI: 200 OK (ChatbotResponse)
        UI-->>Guest: Hiển thị câu trả lời điều hướng
    else Câu hỏi hợp lệ trong phạm vi khách sạn
        Guard-->>Svc: Allowed
        Svc->>DB: Truy vấn danh sách chi nhánh, hạng phòng, giá & dịch vụ khớp ngữ cảnh
        DB-->>Svc: Dữ liệu gợi ý phòng
        Svc->>AI: generateContent(systemPrompt + hotelContext + userMessage)
        AI-->>Svc: Nội dung tư vấn tự nhiên (hoặc fallback nội bộ nếu thiếu API key)
        Svc-->>Ctrl: ChatbotResponse (reply + suggestedRooms)
        Ctrl-->>UI: 200 OK JSON
        UI-->>Guest: Hiển thị câu trả lời & các thẻ gợi ý phòng kèm nút "Xem chi tiết"
    end
```

---

## Nhóm 3: Đặt Phòng, Thanh Toán PayOS & Cổng Khách Hàng

### UC09 — Sequence Diagram Đặt phòng trực tuyến (Online Room Booking)
Khách chọn phòng, dịch vụ bổ sung và ưu đãi VIP/quy đổi điểm; hệ thống báo giá, giữ phòng tạm 15 phút và tạo phiếu đặt `PENDING` chờ cọc 50%.

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng / Khách vãng lai
    participant UI as Giao diện (/booking/checkout)
    participant Ctrl as BookingCheckoutController / BookingApiController
    participant MemSvc as MembershipService
    participant Svc as OnlineBookingService
    participant DB as Cơ sở dữ liệu

    Cust->>UI: Chọn phòng, ngày lưu trú, dịch vụ bổ sung & số điểm quy đổi
    UI->>Ctrl: POST /api/bookings/quote
    Ctrl->>MemSvc: Tính chiết khấu VIP, service credit & giá trị quy đổi điểm
    MemSvc-->>Ctrl: BookingPricingQuoteDTO
    Ctrl-->>UI: Hiển thị tổng tiền & tiền cọc 50%
    Cust->>UI: Điền thông tin liên hệ & nhấn "Xác nhận đặt phòng"
    UI->>Ctrl: POST /api/bookings/hold & POST /api/bookings/create
    Ctrl->>Svc: createOnlineBooking(request)
    Svc->>DB: Khóa kiểm tra phòng trống (Pessimistic Lock), tạm giữ điểm thưởng
    Svc->>DB: INSERT INTO bookings (status='PENDING', payment_locked=true, hold_expires_at=NOW()+15m), booking_details, invoices
    DB-->>Svc: Booking persisted (bookingCode)
    Svc-->>Ctrl: OnlineBookingResponseDTO
    Ctrl-->>UI: 201 Created -> Chuyển sang /booking/payment
    UI-->>Cust: Mở màn hình thanh toán cọc PayOS kèm đếm ngược 15 phút
```

---

### UC10 — Sequence Diagram Thanh toán cọc trực tuyến PayOS (Online Deposit Payment)
Tạo mã VietQR PayOS cho khoản cọc 50%; khi nhận Webhook HMAC-SHA256 từ PayOS, hệ thống nâng đơn sang `CONFIRMED`, gửi email xác nhận (`«include»` UC31) và bắn thông báo WebSocket. Nếu quá 15 phút không thanh toán, scheduler tự hủy đơn và hoàn điểm.

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng
    participant UI as Giao diện (/booking/payment)
    participant PayCtrl as PaymentApiController
    participant PayOS as PayOS Gateway (VietQR)
    participant Svc as PaymentService
    participant DB as Cơ sở dữ liệu
    participant Email as EmailService (UC31)
    participant WS as WebSocketBroker

    Cust->>UI: Mở trang thanh toán cọc 50%
    UI->>PayCtrl: POST /api/payments/create-payos-url (bookingCode)
    PayCtrl->>PayOS: Tạo payment link & mã VietQR (hạn 15 phút)
    PayOS-->>PayCtrl: checkoutUrl, qrCode, orderCode
    PayCtrl-->>UI: Hiển thị mã QR VietQR & đồng hồ đếm ngược 15 phút
    alt Khách thanh toán thành công trong 15 phút
        Cust->>PayOS: Quét VietQR chuyển khoản tiền cọc
        PayOS->>PayCtrl: POST /api/payments/payos-webhook (payload + HMAC-SHA256)
        PayCtrl->>Svc: handlePayosWebhook(payload, signature)
        Svc->>Svc: Xác thực chữ ký HMAC-SHA256
        Svc->>DB: INSERT INTO payments (DEPOSIT, SUCCESS)
        Svc->>DB: UPDATE bookings SET status='CONFIRMED', payment_locked=false
        Svc->>DB: UPDATE invoices SET deposit_deducted=..., status='PARTIALLY_PAID'
        Svc->>Email: sendBookingConfirmationEmail(booking + inline QR)
        Svc->>WS: Push "/topic/branch/{id}/notifications" & "/user/queue/notifications"
        PayCtrl-->>PayOS: 200 OK
        UI->>PayCtrl: Polling GET /api/payments/status?bookingCode=...
        PayCtrl-->>UI: status = CONFIRMED
        UI-->>Cust: Chuyển hướng /booking/success
    else Quá 15 phút chưa thanh toán
        Note over Svc,DB: PendingPaymentExpirationScheduler chạy định kỳ mỗi 30 giây
        Svc->>DB: UPDATE bookings SET status='CANCELLED' & hoàn điểm thưởng đã giữ (loyalty_transactions)
        UI-->>Cust: Thông báo hết hạn giữ phòng 15 phút
    end
```

---

### UC13 — Sequence Diagram Quản lý lịch sử đặt phòng & Tra cứu đơn (Booking History & Lookup)
Khách thành viên xem lịch sử đơn và tải hóa đơn PDF/QR; khách vãng lai tra cứu đơn công khai bằng `Mã đặt phòng + SĐT/Email`.

```mermaid
sequenceDiagram
    autonumber
    actor User as Khách hàng / Khách vãng lai
    participant UI as Giao diện (/customer/bookings, /lookup)
    participant Ctrl as CustomerPortalController / BookingLookupController
    participant QrSvc as QrInvoiceService
    participant DB as Cơ sở dữ liệu

    alt Khách hàng đã đăng nhập
        User->>UI: Vào "Đơn đặt của tôi" (/customer/bookings)
        UI->>Ctrl: GET /customer/bookings?status=...
        Ctrl->>DB: SELECT * FROM bookings WHERE customer_id=? ORDER BY created_at DESC
        DB-->>Ctrl: Page<Booking>
        Ctrl-->>UI: Render danh sách đơn & hạng VIP
    else Khách vãng lai tra cứu công khai
        User->>UI: Nhập Mã đặt phòng + SĐT/Email tại /lookup
        UI->>Ctrl: GET /lookup hoặc GET /api/bookings/lookup
        Ctrl->>DB: SELECT * FROM bookings b JOIN customers c ... WHERE booking_code=?
        DB-->>Ctrl: BookingSummaryDTO
        Ctrl-->>UI: Hiển thị chi tiết đơn & mã QR (/lookup/qr)
    end
    opt Tải hóa đơn PDF kèm mã QR
        User->>UI: Nhấn "Tải hóa đơn PDF"
        UI->>Ctrl: GET /customer/bookings/{id}/invoice hoặc /lookup/invoice
        Ctrl->>QrSvc: generateInvoicePdf(booking)
        QrSvc-->>Ctrl: byte[] PDF (OpenPDF + ZXing QR)
        Ctrl-->>UI: application/pdf
    end
```

---

### UC14 — Sequence Diagram Hủy đặt phòng & Hoàn cọc 48h (Cancel Booking & Refund)
Khách hàng yêu cầu hủy đơn (`«extend»` UC13); hệ thống áp dụng quy tắc trước 48 giờ để xác định hoàn cọc, hoàn điểm thưởng (nếu có) và gửi email (`«include»` UC31).

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng thành viên
    participant UI as Modal hủy phòng (#booking-cancel-modal)
    participant Ctrl as CustomerPortalApiController
    participant Svc as PaymentService
    participant DB as Cơ sở dữ liệu
    participant Email as EmailService (UC31)

    Cust->>UI: Nhấn "Hủy đặt phòng" & xác nhận lý do
    UI->>Ctrl: POST /api/customer/bookings/{id}/cancel
    Ctrl->>Svc: cancelBookingByCustomer(bookingId, accountId, reason)
    Svc->>DB: SELECT * FROM bookings WHERE id=?
    DB-->>Svc: Booking Entity
    alt Hủy trước check-in >= 48 giờ
        Svc->>DB: UPDATE bookings SET status='CANCELLED'; ghi nhận hoàn cọc & hoàn điểm
        Svc->>Email: sendBookingCancelledEmail(booking, refundEligible=true)
        Ctrl-->>UI: 200 OK (Đủ điều kiện hoàn cọc)
        UI-->>Cust: Thông báo hủy thành công & thông tin hoàn cọc
    else Hủy muộn dưới 48 giờ
        Svc->>DB: UPDATE bookings SET status='CANCELLED' (không hoàn cọc theo quy định)
        Svc->>Email: sendBookingCancelledEmail(booking, refundEligible=false)
        Ctrl-->>UI: 200 OK (Không hoàn cọc)
        UI-->>Cust: Thông báo đã hủy theo chính sách hủy muộn
    end
```

---

### UC15 — Sequence Diagram Đánh giá và phản hồi sau lưu trú (Post-Stay Review)
Khách đã `CHECKED_OUT` chấm 1–5 sao, viết nhận xét và tải ảnh thực tế (`«include»` UC30).

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng thành viên
    participant UI as Giao diện (/customer/bookings/{id}/review)
    participant Ctrl as CustomerPortalController / CustomerPortalApiController
    participant Cloud as CloudinaryStorageService (UC30)
    participant Svc as ReviewService
    participant DB as Cơ sở dữ liệu

    Cust->>UI: Chấm 1-5 sao, nhập bình luận & đính kèm ảnh (tùy chọn)
    UI->>Ctrl: POST /api/customer/bookings/{id}/review (JSON hoặc multipart)
    Ctrl->>Svc: createReview(bookingId, accountId, request, files)
    Svc->>DB: Kiểm tra booking thuộc khách, status='CHECKED_OUT' và chưa có review
    opt Có tệp ảnh đính kèm
        Svc->>Cloud: uploadImage(file, "reviews")
        Cloud-->>Svc: imageUrls
    end
    Svc->>DB: INSERT INTO reviews (booking_id, customer_id, room_type_id, rating_stars, comment_text, image_urls, status)
    DB-->>Svc: Review saved
    Ctrl-->>UI: 201 Created
    UI-->>Cust: Cảm ơn đánh giá & thông báo trạng thái hiển thị/chờ duyệt
```

---

### UC16 — Sequence Diagram Quản lý phòng yêu thích (Wishlist Management)
Thêm hoặc gỡ loại phòng khỏi danh sách yêu thích (`«extend»` UC07).

```mermaid
sequenceDiagram
    autonumber
    actor Cust as Khách hàng thành viên
    participant UI as Nút Trái tim / Trang (/customer/wishlist)
    participant Ctrl as CustomerPortalApiController
    participant Svc as WishlistService
    participant Repo as WishlistRepository
    participant DB as Cơ sở dữ liệu

    Cust->>UI: Click biểu tượng Trái tim trên thẻ phòng
    UI->>Ctrl: POST /api/customer/wishlist/toggle { roomTypeId }
    Ctrl->>Svc: toggleWishlist(accountId, roomTypeId)
    Svc->>Repo: findByCustomerIdAndRoomTypeId(customerId, roomTypeId)
    Repo->>DB: SELECT * FROM wishlists WHERE customer_id=? AND room_type_id=?
    alt Đã tồn tại -> Xóa
        Svc->>Repo: delete(wishlist)
        Repo->>DB: DELETE FROM wishlists WHERE id=?
        Ctrl-->>UI: { inWishlist: false }
    else Chưa tồn tại -> Thêm mới
        Svc->>Repo: save(new Wishlist)
        Repo->>DB: INSERT INTO wishlists (customer_id, room_type_id) ...
        Ctrl-->>UI: { inWishlist: true }
    end
    UI-->>Cust: Cập nhật trạng thái icon Trái tim tức thì
```

---

## Nhóm 4: Vận Hành Lễ Tân & Buồng Phòng

### UC17 — Sequence Diagram Theo dõi sơ đồ phòng thời gian thực & Dọn phòng (Realtime Room Grid & Housekeeping)
Lễ tân/Quản lý mở sơ đồ phòng theo tầng (`/reception/room-grid`); Buồng phòng mở `/housekeeping/dashboard` xác nhận dọn sạch; WebSocket STOMP phát sóng tới `/topic/branch/{branchId}/rooms`.

```mermaid
sequenceDiagram
    autonumber
    actor Staff as Lễ tân / Quản lý / Buồng phòng
    participant GridUI as Sơ đồ phòng (/reception/room-grid)
    participant HkUI as Buồng phòng (/housekeeping/dashboard)
    participant Ctrl as RoomGridController / HousekeepingController
    participant Svc as RoomGridService & RoomRealtimeService
    participant DB as Cơ sở dữ liệu
    participant WS as WebSocket STOMP (/ws)

    Staff->>GridUI: Mở sơ đồ phòng trực quan
    GridUI->>Ctrl: GET /reception/room-grid & GET /reception/room-grid/data
    Ctrl->>Svc: getRoomGrid(branchId)
    Svc->>DB: SELECT * FROM rooms JOIN room_types WHERE branch_id=?
    DB-->>Svc: Ma trận phòng theo tầng
    GridUI->>WS: SUBSCRIBE /topic/branch/{branchId}/rooms
    Note over Staff,HkUI: Khi Buồng phòng hoàn tất dọn phòng P101:
    Staff->>HkUI: Nhấn "Đã dọn sạch" cho phòng P101
    HkUI->>Ctrl: POST /housekeeping/rooms/101/clean
    Ctrl->>Svc: markClean(branchId, 101)
    Svc->>DB: UPDATE rooms SET cleaning_status='CLEAN' WHERE id=101
    Svc->>WS: convertAndSend("/topic/branch/{id}/rooms", RoomStatusMessage)
    WS-->>GridUI: Nhận sự kiện phòng P101 -> CLEAN
    GridUI-->>Staff: Ô phòng P101 đổi màu xanh sẵn sàng ngay lập tức
```

---

### UC32 — Sequence Diagram Đặt phòng tại quầy & Thực hiện check-in (Walk-in & Check-in)
Lễ tân tạo đơn đặt trực tiếp tại quầy (`/reception/walk-in`) cho khách vãng lai hoặc thực hiện nhận phòng (`/reception/check-in/{bookingId}`), gán phòng sạch và cập nhật trạng thái `OCCUPIED` qua WebSocket.

```mermaid
sequenceDiagram
    autonumber
    actor Rcp as Lễ tân / Quản lý chi nhánh
    participant UI as Giao diện (/reception/walk-in, /reception/check-in/{id})
    participant Ctrl as ReceptionBookingController / FrontOfficeWorkflowController
    participant Svc as FrontOfficeService / FrontOfficeWorkflowService
    participant DB as Cơ sở dữ liệu
    participant WS as WebSocketBroker

    opt Khách đến trực tiếp (Walk-in - FO02)
        Rcp->>UI: Nhập thông tin khách, chọn phòng trống & tiền cọc tại quầy
        UI->>Ctrl: POST /reception/walk-in
        Ctrl->>Svc: createWalkInBooking(branchId, staffId, request)
        Svc->>DB: INSERT INTO customers (account_id=null), bookings (DIRECT, CONFIRMED), booking_details, invoices, payments
    end
    Rcp->>UI: Mở /reception/check-in/{bookingId}, đối chiếu CCCD & chọn phòng sạch P101
    UI->>Ctrl: POST /reception/check-in/{bookingId}
    Ctrl->>Svc: checkIn(branchId, bookingId, roomAssignments, cccd)
    Svc->>DB: Kiểm tra phòng đúng hạng, CLEAN, AVAILABLE và cùng chi nhánh
    Svc->>DB: UPDATE customers (identity_card), booking_details (room_id=101, actual_check_in=NOW()), bookings (CHECKED_IN), rooms (OCCUPIED)
    Svc->>WS: broadcastRoomStatus(branchId, 101, OCCUPIED)
    Ctrl-->>UI: Redirect /reception/bookings + thông báo thành công
    UI-->>Rcp: Xác nhận bàn giao phòng P101 cho khách
```

---

### UC33 — Sequence Diagram Ghi nhận dịch vụ phòng (Record Service Usage)
Lễ tân chọn phòng đang lưu trú (`CHECKED_IN`), chọn dịch vụ chi nhánh và số lượng; hệ thống chụp đơn giá tại thời điểm dùng vào `service_usages`.

```mermaid
sequenceDiagram
    autonumber
    actor Rcp as Lễ tân / Quản lý chi nhánh
    participant UI as Giao diện (/reception/services/record)
    participant Ctrl as FrontOfficeWorkflowController
    participant Svc as FrontOfficeWorkflowService
    participant DB as Cơ sở dữ liệu

    Rcp->>UI: Chọn phòng đang ở (P101), dịch vụ chi nhánh & số lượng
    UI->>Ctrl: POST /reception/services/record
    Ctrl->>Svc: recordServiceUsage(branchId, bookingDetailId, serviceId, quantity, staffId)
    Svc->>DB: Kiểm tra phòng đang CHECKED_IN và dịch vụ thuộc cùng chi nhánh & is_active=true
    Svc->>Svc: Chụp unitPrice hiện hành -> totalPrice = unitPrice × quantity
    Svc->>DB: INSERT INTO service_usages (booking_detail_id, service_id, recorded_by_staff_id, quantity, unit_price, total_price, used_at)
    DB-->>Svc: Đã lưu
    Ctrl-->>UI: Redirect + thông báo ghi nhận dịch vụ thành công
    UI-->>Rcp: Hiển thị dịch vụ mới trên bảng kê phòng P101
```

---

### UC34 — Sequence Diagram Thực hiện check-out và quyết toán (Check-out & Invoice Print)
Tổng hợp tiền phòng thực tế, dịch vụ phát sinh, VAT, trừ ưu đãi VIP/credit/cọc; ghi nhận thanh toán cuối, đóng hóa đơn `PAID`, chuyển phòng sang `AVAILABLE/CLEANING` (WebSocket), tích điểm VIP và mở bản in A4.

```mermaid
sequenceDiagram
    autonumber
    actor Rcp as Lễ tân / Quản lý chi nhánh
    participant UI as Giao diện (/reception/check-out/{id}, /reception/invoices/{id}/print)
    participant Ctrl as FrontOfficeWorkflowController
    participant Svc as FrontOfficeWorkflowService
    participant MemSvc as MembershipService
    participant DB as Cơ sở dữ liệu
    participant WS as WebSocketBroker

    Rcp->>UI: Mở /reception/check-out/{bookingId}
    UI->>Ctrl: GET /reception/check-out/{bookingId}
    Ctrl->>Svc: previewCheckOut(branchId, bookingId)
    Svc->>DB: Tổng hợp tiền phòng + service_usages + VAT - VIP discount - service_credit - deposit_deducted
    Ctrl-->>UI: Hiển thị bảng kê chi tiết & số tiền còn lại phải thu
    Rcp->>UI: Chọn phương thức thanh toán cuối & bấm "Hoàn tất Check-out"
    UI->>Ctrl: POST /reception/check-out/{bookingId}
    Ctrl->>Svc: completeCheckOut(branchId, bookingId, paymentMethod, staffId)
    Svc->>DB: INSERT INTO payments (FINAL_PAYMENT) (nếu remainingAmount > 0)
    Svc->>DB: UPDATE invoices (PAID, closed_at=NOW()), bookings (CHECKED_OUT), booking_details (actual_check_out=NOW())
    Svc->>DB: UPDATE rooms SET status='AVAILABLE', cleaning_status='CLEANING'
    Svc->>MemSvc: Cộng điểm thưởng & xét nâng hạng VIP (loyalty_transactions)
    Svc->>WS: broadcastRoomStatus(branchId, roomId, AVAILABLE, CLEANING)
    Ctrl-->>UI: Redirect /reception/invoices/{bookingId}/print
    UI-->>Rcp: Hiển thị bản in hóa đơn A4 (window.print())
```

---

## Nhóm 5: Quản Lý Chi Nhánh

### UC18 — Sequence Diagram Quản lý phòng và loại phòng (Manage Rooms & Room Types)
Quản lý chi nhánh thêm/sửa loại phòng, gán tiện nghi, tải ảnh phòng (`«include»` UC30) và cấu hình danh sách phòng vật lý theo tầng.

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh
    participant UI as Giao diện (/manager/rooms)
    participant Ctrl as ManagerRoomController
    participant Svc as RoomTypeService
    participant Cloud as CloudinaryStorageService (UC30)
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: Nhập thông tin hạng phòng, chọn tiện nghi & bấm Lưu
    UI->>Ctrl: POST /manager/room-types/save
    Ctrl->>Svc: saveRoomType(branchId, form)
    Svc->>DB: INSERT/UPDATE room_types & room_type_amenities (unique branch_id + type_code)
    opt Tải ảnh cho loại phòng
        Mgr->>UI: Chọn tệp ảnh phòng
        UI->>Ctrl: POST /manager/room-types/{id}/images
        Ctrl->>Cloud: uploadImage(file, "rooms")
        Cloud-->>Ctrl: ImageUploadResultDTO
        Ctrl->>DB: INSERT INTO room_images ...
    end
    opt Thêm/cập nhật phòng vật lý
        Mgr->>UI: Nhập số phòng (P101), tầng, loại phòng
        UI->>Ctrl: POST /manager/rooms/save
        Ctrl->>DB: INSERT/UPDATE rooms (unique branch_id + room_number)
    end
    Ctrl-->>UI: Redirect /manager/rooms + thông báo thành công
```

---

### UC19 — Sequence Diagram Quản lý bảng giá phòng theo mùa vụ (Manage Seasonal Price Lists)
Thiết lập, bật/tắt hoặc xóa bảng giá linh hoạt theo khoảng ngày lễ/mùa cao điểm.

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh
    participant UI as Giao diện (/manager/pricing)
    participant Ctrl as PriceListController
    participant Svc as PriceListService
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: Chọn loại phòng, tên đợt giá, ngày bắt đầu/kết thúc, mức giá
    UI->>Ctrl: POST /manager/pricing/save
    Ctrl->>Svc: savePriceList(branchId, form)
    Svc->>Svc: Validate startDate <= endDate & price > 0
    Svc->>DB: INSERT/UPDATE price_lists (branch_id, room_type_id, price_name, start_date, end_date, price)
    DB-->>Svc: Đã lưu
    Ctrl-->>UI: Redirect /manager/pricing + thông báo thành công
    UI-->>Mgr: Cập nhật danh sách bảng giá mùa vụ
```

---

### UC20 — Sequence Diagram Quản lý dịch vụ chi nhánh (Manage Branch Services)
Thêm/sửa nhóm dịch vụ (`ServiceCategory`) và bảng giá dịch vụ chi nhánh (`HotelService`), bật/tắt trạng thái phục vụ.

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh
    participant UI as Giao diện (/manager/services)
    participant Ctrl as ManagerServiceController
    participant Svc as HotelServiceCatalogService
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: Thêm/sửa dịch vụ (mã, tên, nhóm, đơn vị, đơn giá)
    UI->>Ctrl: POST /manager/services/save
    Ctrl->>Svc: saveService(branchId, form)
    Svc->>DB: INSERT/UPDATE hotel_services (unique branch_id + service_code)
    DB-->>Svc: Đã lưu
    Ctrl-->>UI: Redirect /manager/services + thông báo thành công
    UI-->>Mgr: Hiển thị danh mục dịch vụ cập nhật
```

---

### UC21 — Sequence Diagram Quản lý nhân viên chi nhánh (Manage Branch Staff)
*(Thiết kế luồng đích cho phân hệ Quản lý nhân sự chi nhánh `/manager/staff` — hiện tại quản trị tài khoản đang tập trung ở Admin `UC25`.)*

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh
    participant UI as Giao diện (/manager/staff)
    participant Ctrl as ManagerStaffController
    participant Svc as StaffService
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: Tạo tài khoản Lễ tân / Buồng phòng cho chi nhánh
    UI->>Ctrl: POST /manager/staff/save
    Ctrl->>Svc: createBranchStaff(currentBranchId, request)
    Svc->>Svc: Kiểm tra role thuộc {ROLE_RECEPTIONIST, ROLE_HOUSEKEEPER} & mã hóa BCrypt
    Svc->>DB: INSERT INTO accounts (username, password_hash, role, branch_id=currentBranchId, is_active=true)
    DB-->>Svc: Lưu thành công
    Ctrl-->>UI: Redirect /manager/staff + thông báo thành công
    UI-->>Mgr: Hiển thị nhân viên mới trong danh sách chi nhánh
```

---

### UC22 — Sequence Diagram Xem báo cáo doanh thu chi nhánh (Branch Revenue Reports)
Thống kê doanh thu phòng, doanh thu dịch vụ và tỷ lệ lấp đầy phòng theo khoảng thời gian với biểu đồ Chart.js.

```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý chi nhánh / Admin
    participant UI as Giao diện (/manager/reports/revenue)
    participant Ctrl as ManagerReportController
    participant Svc as BranchReportService
    participant DB as Cơ sở dữ liệu

    Mgr->>UI: Chọn khoảng thời gian (from, to) & chi nhánh (nếu là Admin)
    UI->>Ctrl: GET /manager/reports/revenue?from=...&to=...
    Ctrl->>Svc: getBranchReport(branchId, from, to)
    Svc->>DB: Truy vấn InvoiceRevenueProjection (invoices) & BookingStayProjection (booking_details)
    DB-->>Svc: Dữ liệu doanh thu phòng, dịch vụ và công suất phòng theo ngày/hạng phòng
    Svc-->>Ctrl: BranchReportResponseDTO
    Ctrl-->>UI: Render manager/revenue/report.html (Chart.js)
    UI-->>Mgr: Hiển thị KPI, biểu đồ doanh thu & tỷ lệ lấp đầy
```

---

## Nhóm 6: Quản Trị Hệ Thống Toàn Chuỗi (Admin)

### UC23 — Sequence Diagram Xem báo cáo tổng quan toàn chuỗi (Chain Executive Dashboard)
*(Thiết kế luồng đích cho Executive Dashboard toàn chuỗi `/admin/dashboard`.)*

```mermaid
sequenceDiagram
    autonumber
    actor Adm as Chủ chuỗi / Admin
    participant UI as Giao diện (/admin/dashboard)
    participant Ctrl as AdminReportController
    participant Svc as ChainReportService
    participant DB as Cơ sở dữ liệu

    Adm->>UI: Truy cập Executive Dashboard toàn chuỗi
    UI->>Ctrl: GET /admin/dashboard
    Ctrl->>Svc: getChainOverview()
    Svc->>DB: Tổng hợp doanh thu toàn chuỗi, số chi nhánh, tổng số phòng, đơn mới theo chi nhánh
    DB-->>Svc: Dữ liệu KPI vĩ mô
    Svc-->>Ctrl: ChainDashboardDTO
    Ctrl-->>UI: Render admin/report/dashboard.html
    UI-->>Adm: Hiển thị thẻ KPI và biểu đồ so sánh các chi nhánh
```

---

### UC24 — Sequence Diagram Quản lý chi nhánh (Manage Chain Branches)
Admin tìm kiếm, mở mới, chỉnh sửa chi nhánh (kèm tải ảnh đại diện `«include»` UC30) và bật/tắt trạng thái hoạt động.

```mermaid
sequenceDiagram
    autonumber
    actor Adm as Chủ chuỗi / Admin
    participant UI as Giao diện (/admin/branches)
    participant Ctrl as AdminBranchController
    participant Cloud as CloudinaryStorageService (UC30)
    participant Svc as BranchAdminService
    participant DB as Cơ sở dữ liệu

    Adm->>UI: Mở form /admin/branches/new và nhập thông tin chi nhánh + ảnh
    UI->>Ctrl: POST /admin/branches (BranchFormRequest + imageFile)
    opt Có tệp ảnh đại diện
        Ctrl->>Cloud: uploadImage(imageFile, "branches")
        Cloud-->>Ctrl: ImageUploadResultDTO (imageUrl)
    end
    Ctrl->>Svc: createBranch(form)
    Svc->>DB: Kiểm tra trùng branch_code -> INSERT INTO hotel_branches ...
    DB-->>Svc: HotelBranch saved
    Ctrl-->>UI: Redirect /admin/branches + flash successMessage
    UI-->>Adm: Hiển thị chi nhánh mới trong danh sách quản trị
```

---

### UC25 — Sequence Diagram Quản trị tài khoản và phân quyền (Account & RBAC Management)
Admin quản lý tài khoản toàn hệ thống, phân quyền 5 vai trò RBAC, gán chi nhánh cho `ROLE_MANAGER`, khóa/mở khóa hoặc cấp mật khẩu tạm kèm email đổi mật khẩu (`«include»` UC31).

```mermaid
sequenceDiagram
    autonumber
    actor Adm as Chủ chuỗi / Admin
    participant UI as Giao diện (/admin/accounts)
    participant Ctrl as AdminAccountController
    participant Svc as AccountAdminService
    participant DB as Cơ sở dữ liệu
    participant Email as EmailService (UC31)

    Adm->>UI: Tạo/sửa tài khoản hoặc gán ROLE_MANAGER + chi nhánh
    UI->>Ctrl: POST /admin/accounts hoặc POST /admin/accounts/{id}
    Ctrl->>Svc: saveAccount(form)
    Svc->>DB: Validate trùng username/email & cập nhật bảng accounts
    DB-->>Svc: Đã lưu
    opt Cấp mật khẩu tạm cho tài khoản
        Adm->>UI: Nhập mật khẩu tạm mới
        UI->>Ctrl: POST /admin/accounts/{id}/issue-temporary-password
        Ctrl->>Svc: issueTemporaryPassword(id, tempPassword)
        Svc->>DB: Lưu passwordHash tạm + password_reset_token (hạn 24h)
        Svc->>Email: sendPasswordChangeLinkEmail(email, resetToken)
    end
    Ctrl-->>UI: Redirect /admin/accounts + flash thông báo
    UI-->>Adm: Hiển thị danh sách tài khoản đã cập nhật
```

---

### UC26 — Sequence Diagram Thiết lập chính sách VIP (VIP Tier Policy — Chain & Branch)
Admin cấu hình chính sách phân tầng VIP chuẩn toàn chuỗi (`/admin/vip-policy`); Quản lý chi nhánh có thể ghi đè ưu đãi riêng cho chi nhánh mình (`/manager/vip-policy`) hoặc khôi phục về chuẩn chuỗi.

```mermaid
sequenceDiagram
    autonumber
    actor Actor as Admin / Quản lý chi nhánh
    participant UI as Giao diện (/admin/vip-policy hoặc /manager/vip-policy)
    participant Ctrl as AdminVipPolicyController / ManagerVipPolicyController
    participant Svc as MembershipService
    participant DB as Cơ sở dữ liệu

    Actor->>UI: Điều chỉnh mức chi tiêu tối thiểu, % giảm giá, hệ số điểm, service credit
    UI->>Ctrl: POST /admin/vip-policy/save hoặc POST /manager/vip-policy/save
    Ctrl->>Svc: savePolicy(scopeBranchIdOrNull, MembershipPolicyFormRequest)
    Svc->>DB: UPSERT membership_tier_policies (policy_scope_key='CHAIN:...' hoặc 'BRANCH:{id}:...')
    DB-->>Svc: Lưu thành công
    Ctrl-->>UI: Redirect + thông báo cập nhật chính sách VIP thành công
    UI-->>Actor: Hiển thị bảng chính sách VIP mới (áp dụng ngay cho báo giá UC09)
```

---

### UC27 — Sequence Diagram Quản lý danh mục dùng chung (Shared Master Catalogs)
Chuẩn hóa danh mục tiện nghi (`Amenity`) và nhóm dịch vụ (`ServiceCategory`) dùng chung trên toàn chuỗi.

```mermaid
sequenceDiagram
    autonumber
    actor Adm as Admin / Quản lý
    participant UI as Giao diện Quản lý danh mục
    participant Ctrl as CatalogController / ManagerServiceController
    participant DB as Cơ sở dữ liệu

    Adm->>UI: Thêm hoặc sửa nhóm dịch vụ / tiện nghi chuẩn (mã, tên, icon)
    UI->>Ctrl: POST /manager/services/categories/save (hoặc endpoint Admin Amenity)
    Ctrl->>DB: INSERT/UPDATE service_categories hoặc amenities
    DB-->>Ctrl: Lưu thành công
    Ctrl-->>UI: Redirect + thông báo thành công
    UI-->>Adm: Danh mục mới khả dụng cho các chi nhánh sử dụng
```

---

### UC28 — Sequence Diagram Kiểm duyệt đánh giá (Review Moderation)
Admin lọc danh sách đánh giá toàn chuỗi theo trạng thái/chi nhánh/số sao và chuyển trạng thái `APPROVED` hoặc `HIDDEN`.

```mermaid
sequenceDiagram
    autonumber
    actor Adm as Chủ chuỗi / Admin
    participant UI as Giao diện (/admin/reviews)
    participant Ctrl as AdminReviewController
    participant Svc as ReviewModerationService
    participant DB as Cơ sở dữ liệu

    Adm->>UI: Lọc đánh giá theo trạng thái (PENDING/APPROVED/HIDDEN), chi nhánh, số sao
    UI->>Ctrl: GET /admin/reviews?status=...&branchId=...
    Ctrl->>Svc: searchReviews(status, branchId, rating, keyword, pageable)
    Svc->>DB: SELECT * FROM reviews JOIN customers, room_types, hotel_branches ...
    DB-->>Svc: Page<AdminReviewRowDTO>
    Ctrl-->>UI: Render admin/review/list.html
    Adm->>UI: Chọn "Duyệt hiển thị" (APPROVED) hoặc "Ẩn vi phạm" (HIDDEN)
    UI->>Ctrl: POST /admin/reviews/{id}/status { status }
    Ctrl->>Svc: updateStatus(reviewId, status)
    Svc->>DB: UPDATE reviews SET status=? WHERE id=?
    DB-->>Svc: Thành công
    Ctrl-->>UI: Redirect /admin/reviews + flash successMessage
    UI-->>Adm: Cập nhật trạng thái đánh giá và ẩn/hiện tương ứng trên trang công khai
```

---

### UC29 — Sequence Diagram Xem báo cáo tài chính toàn chuỗi (Chain Financial Comparison & Export)
*(Thiết kế luồng đích cho báo cáo so sánh tài chính toàn chuỗi & xuất Excel `/admin/reports/comparison`.)*

```mermaid
sequenceDiagram
    autonumber
    actor Adm as Chủ chuỗi / Admin
    participant UI as Giao diện (/admin/reports)
    participant Ctrl as AdminReportController
    participant Svc as ChainReportService
    participant DB as Cơ sở dữ liệu

    Adm->>UI: Chọn kỳ báo cáo (tháng/quý/năm)
    UI->>Ctrl: GET /admin/reports/comparison?year=2026
    Ctrl->>Svc: getChainComparisonReport(year)
    Svc->>DB: SELECT hb.branch_name, SUM(i.room_charge), SUM(i.service_charge), SUM(i.total_amount) FROM invoices i ... GROUP BY hb.id
    DB-->>Svc: Dữ liệu so sánh giữa các chi nhánh
    Ctrl-->>UI: Render biểu đồ so sánh toàn chuỗi & nút xuất Excel
    opt Xuất báo cáo Excel
        Adm->>UI: Nhấn "Xuất Excel"
        UI->>Ctrl: GET /admin/reports/export?year=2026
        Ctrl-->>UI: File .xlsx
    end
```

---

## Nhóm 7: Dịch Vụ Kỹ Thuật Bổ Trợ (Sub-UCs)

### UC30 — Sequence Diagram Tải lên hình ảnh (Upload Image — Cloudinary / Local Fallback)
Tải tệp ảnh lên Cloudinary CDN (hoặc fallback lưu đĩa cục bộ dưới `app.upload.local-dir` và phục vụ qua `/uploads/**` khi chưa cấu hình Cloudinary).

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng / Nhân sự
    participant UI as Giao diện Upload
    participant Ctrl as UploadApiController / Web Controller
    participant Svc as CloudinaryStorageService
    participant Cloud as Cloudinary CDN API
    participant Disk as Local Disk (app.upload.local-dir)

    User->>UI: Chọn tệp ảnh (JPG/PNG/WebP <= 5MB)
    UI->>Ctrl: POST /api/upload/image (MultipartFile, folder)
    Ctrl->>Svc: uploadImage(file, folder)
    Svc->>Svc: Kiểm tra kích thước (<= 5MB) & định dạng ảnh
    alt Cloudinary đã được cấu hình (isConfigured = true)
        Svc->>Cloud: Upload lên Cloudinary (folder, secure=true)
        Cloud-->>Svc: { secure_url, public_id, format, bytes }
    else Chưa cấu hình Cloudinary (môi trường dev/test)
        Svc->>Disk: Lưu file vào app.upload.local-dir/<folder>/...
        Disk-->>Svc: Trả về đường dẫn /uploads/<folder>/...
    end
    Svc-->>Ctrl: ImageUploadResultDTO
    Ctrl-->>UI: 200 OK JSON (hoặc gắn imageUrl vào entity)
    UI-->>User: Hiển thị ảnh xem trước (Preview)
```

---

### UC31 — Sequence Diagram Gửi email thông báo tự động (Async Notification Email)
Khởi tạo nội dung HTML từ Thymeleaf template (`templates/email/*.html`) và gửi thư bất đồng bộ (`AsyncEmailSender`) qua SMTP mà không chặn giao dịch chính.

```mermaid
sequenceDiagram
    autonumber
    participant System as Service nghiệp vụ (UC01, UC04, UC09, UC14, UC25)
    participant EmailSvc as EmailServiceImpl
    participant Template as ThymeleafTemplateEngine
    participant Async as AsyncEmailSender (@Async)
    participant Smtp as Mail Server (SMTP)
    actor User as Người nhận

    System->>EmailSvc: Gọi hàm gửi email tương ứng (xác nhận tài khoản / OTP / booking + QR / hủy phòng)
    EmailSvc->>Template: process("email/<template>.html", context)
    Template-->>EmailSvc: Nội dung HTML đa ngôn ngữ (VI/EN)
    EmailSvc->>Async: sendHtmlEmailAsync(to, subject, html, inlineQr)
    Async->>Smtp: send(MimeMessage)
    Smtp-->>User: Chuyển thư vào hộp thư Inbox
    Note over Async,System: Lỗi SMTP chỉ ghi log, không làm rollback giao dịch nghiệp vụ chính
```
