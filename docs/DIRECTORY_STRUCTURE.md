# 📂 Cấu trúc thư mục – Website quản lý chuỗi khách sạn

Dự án được thiết kế theo mô hình **Monolith Spring Boot MVC** (render phía server bằng Thymeleaf) kết hợp kiến trúc **3 tầng**:
**Controller → Service → Repository**, cùng một nhóm REST API nhỏ (`/api/**`) phục vụ AJAX và WebSocket.

Để các thành viên làm song song mà không giẫm chân lên code của nhau, cả nhóm thống nhất dùng cấu trúc dưới đây.
Mỗi người viết code **đúng file, đúng thư mục** đã quy định.

| Thành phần | Công nghệ |
|---|---|
| Giao diện | Thymeleaf + Layout Dialect + Bootstrap 5 (`templates/`, `static/`) |
| Nghiệp vụ | Spring Boot 3, Spring MVC |
| Dữ liệu | Spring Data JPA, chọn DB bằng profile `postgres` / `mysql` / `sqlserver` |
| Bảo mật | Spring Security + JWT (HttpOnly cookie cho trang web, header `Bearer` cho `/api/**`) |
| Realtime | WebSocket STOMP + SockJS |
| Lưu ảnh | Cloudinary |

> Mô hình nghiệp vụ: **Chuỗi khách sạn → Chi nhánh (Branch) → Loại phòng / Phòng / Nhân viên / Bảng giá / Đặt phòng / Hóa đơn**.
> Mọi dữ liệu vận hành đều gắn với một chi nhánh (`branch_id`).

## 🌳 Cây thư mục

```text
LT_Web/
├── .github/
│   ├── workflows/ci.yml        # CI: build + test mỗi khi push / mở PR vào main, develop
│   └── pull_request_template.md
├── .mvn/, mvnw, mvnw.cmd       # Maven wrapper (không cần cài Maven)
├── .editorconfig, .gitattributes, .gitignore, .env.example
├── database/
│   ├── schema.sql              # Lược đồ bảng
│   ├── seed_data.sql           # Dữ liệu mẫu
│   └── migration/              # Script thay đổi schema theo thời gian
├── docker/                     # docker-compose.yml (postgres/mysql/sqlserver), Dockerfile
├── docs/                       # DIRECTORY_STRUCTURE, GIT_WORKFLOW, SETUP, USE_CASES
├── pom.xml
└── src/
    ├── main/java/com/hotel/chain/
    │   ├── HotelChainApplication.java
    │   ├── config/             # SecurityConfig, WebMvcConfig, WebSocketConfig, CloudinaryConfig, JpaAuditingConfig
    │   ├── security/           # UserDetails, UserDetailsService
    │   │   ├── jwt/            # JwtTokenProvider, JwtAuthenticationFilter (đọc cookie + header)
    │   │   └── handler/        # LoginSuccessHandler, AccessDenied, AuthenticationEntryPoint
    │   ├── controller/
    │   │   ├── web/            # @Controller trả về view Thymeleaf
    │   │   │   ├── pub/        # Trang chủ, danh sách chi nhánh, tìm phòng, chi tiết phòng (khách vãng lai)
    │   │   │   ├── auth/       # Đăng nhập, đăng ký, quên mật khẩu
    │   │   │   ├── admin/      # ADMIN chuỗi: quản lý chi nhánh, tài khoản, báo cáo toàn chuỗi
    │   │   │   ├── manager/    # QUẢN LÝ chi nhánh: loại phòng, phòng, tiện nghi, bảng giá, dịch vụ, nhân viên, doanh thu
    │   │   │   ├── reception/  # LỄ TÂN: đặt phòng, check-in, check-out, hóa đơn, khách hàng
    │   │   │   ├── housekeeping/ # BUỒNG PHÒNG: đánh dấu dọn phòng
    │   │   │   └── customer/   # KHÁCH HÀNG: lịch sử đặt phòng, hồ sơ
    │   │   └── api/            # @RestController /api/** (AJAX, upload ảnh, JWT login/refresh)
    │   ├── websocket/
    │   │   ├── controller/     # @MessageMapping
    │   │   ├── listener/       # Session connect/disconnect events
    │   │   └── message/        # Payload: RoomStatusMessage, NotificationMessage...
    │   ├── dto/{request,response,common}
    │   ├── entity/             # HotelBranch, RoomType, Room, RoomImage, Amenity, PriceList, Booking,
    │   │   │                   # BookingDetail, Invoice, Payment, Service, ServiceUsage, Customer, Staff, Account...
    │   │   ├── base/           # BaseEntity (id, createdAt, updatedAt – auditing)
    │   │   └── enums/          # Role, RoomStatus, CleaningStatus, BookingStatus, InvoiceStatus...
    │   ├── repository/
    │   │   └── projection/     # Projection cho báo cáo doanh thu
    │   ├── service/            # Interface nghiệp vụ
    │   │   └── impl/           # Cài đặt
    │   ├── storage/            # CloudinaryStorageService (upload/xóa ảnh)
    │   ├── mapper/             # Entity <-> DTO
    │   ├── exception/          # GlobalExceptionHandler (@ControllerAdvice cho web + api)
    │   ├── validation/         # Custom validator (DateRange, ...)
    │   ├── scheduler/          # Tự hủy booking quá hạn, nhắc check-out...
    │   └── util/
    ├── main/resources/
    │   ├── application.yml (+ -postgres / -mysql / -sqlserver)
    │   ├── templates/
    │   │   ├── layout/         # main.html, admin.html (Thymeleaf Layout Dialect)
    │   │   ├── fragments/      # header, footer, sidebar, pagination, alert
    │   │   ├── error/          # 403, 404, 500
    │   │   ├── auth/ public/ admin/ manager/ reception/ housekeeping/ customer/
    │   │   └── email/          # Mẫu email (xác nhận đặt phòng, quên mật khẩu)
    │   ├── static/
    │   │   ├── css/ images/ vendor/   # Bootstrap 5, Bootstrap Icons (hoặc dùng CDN)
    │   │   └── js/             # app.js, websocket.js (SockJS + STOMP), pages/*.js
    │   ├── i18n/               # messages.properties (vi/en)
    │   └── db/                 # data.sql dùng khi dev (tùy chọn)
    └── test/
        ├── java/com/hotel/chain/{controller,service,repository,security}
        └── resources/application-test.yml   # H2 in-memory cho test & CI
```

## 👥 Vai trò (Role)

| Role (`Role.java`) | Phạm vi |
|---|---|
| `ROLE_ADMIN` | Toàn chuỗi |
| `ROLE_MANAGER` | 1 chi nhánh |
| `ROLE_RECEPTIONIST` | 1 chi nhánh |
| `ROLE_HOUSEKEEPER` | 1 chi nhánh |
| `ROLE_CUSTOMER` | Đặt phòng tại mọi chi nhánh |

## 🔌 Kênh WebSocket STOMP (`/ws`)

| Topic / Queue | Mục đích |
|---|---|
| `/topic/branch/{branchId}/rooms` | Cập nhật trạng thái phòng & dọn phòng realtime (sơ đồ phòng lễ tân & buồng phòng) |
| `/topic/branch/{branchId}/notifications` | Thông báo đơn đặt phòng mới / hủy tại chi nhánh |
| `/user/queue/notifications` | Thông báo riêng từng người dùng (xác nhận cọc, đổi trạng thái đơn) |
