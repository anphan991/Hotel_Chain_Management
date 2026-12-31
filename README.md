# UTEHotel - Hệ thống quản lý chuỗi khách sạn

Ứng dụng web quản lý chuỗi khách sạn đa chi nhánh UTEHotel, hỗ trợ tìm kiếm phòng, online booking giữ chỗ 15 phút, deposit payment 50% qua PayOS VietQR, tích điểm loyalty và membership tier, vận hành Front Office, điều phối Housekeeping qua WebSocket, report doanh thu chi nhánh và quản trị toàn chuỗi.

Hệ thống được xây dựng trên nền tảng Spring Boot 3.3.5 (Java 17), Thymeleaf, Spring Security 6, Spring Data JPA và WebSocket STOMP.

---

## Tổng quan dự án

Toàn bộ dữ liệu nghiệp vụ được tổ chức theo cấu trúc: chuỗi khách sạn -> branch -> room type -> room, gắn với price list, service, booking, invoice và payment của từng chi nhánh:

- **3 branch mẫu được seed tự động:** UTEHotel Heritage Hà Nội (`CN-HANOI`), UTEHotel Sanctuary Đà Nẵng (`CN-DANANG`) và UTEHotel Riverside Sài Gòn (`CN-SAIGON`).
- **4 membership tier:** `STANDARD` (0%), `SILVER` (5%), `GOLD` (10%) và `PLATINUM` (15%), hỗ trợ chain-wide policy, branch override, tích lũy và redeem loyalty points, service credit, flexible check-in/check-out hours và ưu tiên upgrade phòng.
- **Đa ngôn ngữ (i18n):** Hỗ trợ chuyển đổi UI tiếng Việt và tiếng Anh (`?lang=vi` hoặc `?lang=en`) qua cookie `UTEHOTEL_LANG`.

### Luồng booking, deposit payment và lưu trú

```mermaid
flowchart LR
    Search["Tìm room trống<br/>(branch, ngày, số khách)"]
    Hold["Room hold 15 phút<br/>Tạo booking PENDING"]
    PayOS["Deposit payment 50%<br/>PayOS VietQR / Sandbox"]
    Confirmed["Booking CONFIRMED<br/>Tạo Invoice, Payment, QR"]
    Cancel["Booking CANCELLED<br/>Refund points (mốc 48h trước check-in)"]
    Stay["Front Office Check-in<br/>Gán phòng, ghi nhận service usage"]
    Out["Check-out<br/>Settlement PDF, cộng loyalty points, review"]

    Search --> Hold
    Hold -->|Hết hạn hold hoặc hủy| Cancel
    Hold --> PayOS
    PayOS -->|Webhook / status sync| Confirmed
    Confirmed -->|Online cancel| Cancel
    Confirmed --> Stay
    Stay --> Out
```

### Vòng đời room và phối hợp Front Office với Housekeeping

```mermaid
flowchart LR
    Ready["AVAILABLE / CLEAN<br/>Sẵn sàng đón khách"]
    Res["RESERVED<br/>Đã giữ hoặc đặt trước"]
    Occ["OCCUPIED<br/>Khách đang lưu trú"]
    Dirty["DIRTY<br/>Cần dọn phòng"]
    Cleaning["CLEANING<br/>Housekeeper đang dọn"]
    Maint["MAINTENANCE<br/>Đang bảo trì"]

    Ready -->|Online booking| Res
    Res -->|Check-in| Occ
    Ready -->|Walk-in booking| Occ
    Occ -->|Check-out hoặc báo cần dọn| Dirty
    Ready -->|Báo cần dọn| Dirty
    Dirty -->|Housekeeper nhận dọn| Cleaning
    Cleaning -->|Hoàn tất dọn qua /ws| Ready
    Ready <-->|Khóa hoặc mở bảo trì| Maint
```

Mỗi khi trạng thái room hoặc yêu cầu dọn phòng thay đổi, backend broadcast message qua WebSocket STOMP (`/ws`) tới `/topic/branch/{branchId}/rooms` và `/user/queue/notifications` để màn hình Room Grid (`/reception/room-grid`) và Housekeeping dashboard (`/housekeeping/dashboard`) cập nhật ngay mà không cần reload trang.

---

## Phân hệ chức năng theo role

| Role | Chức năng chính | Route chính |
| :--- | :--- | :--- |
| **Guest** | Xem danh sách branch, tìm kiếm và lọc room theo ngày/giá/amenity, xem review, booking lookup (QR, PDF), đăng ký newsletter, hỏi AI chatbot | `/`, `/branches/**`, `/rooms/**`, `/lookup`, `/api/chatbot/chat` |
| **Customer** (`ROLE_CUSTOMER`) | Online booking giữ chỗ 15 phút, deposit payment 50% qua PayOS, chọn add-on service, redeem loyalty points, hủy booking theo quy tắc 48h, wishlist, gửi review kèm ảnh | `/booking/checkout`, `/booking/payment`, `/customer/bookings`, `/customer/wishlist`, `/customer/profile` |
| **Receptionist** (`ROLE_RECEPTIONIST`) | Theo dõi Room Grid theo chi nhánh, walk-in booking, check-in đối chiếu CCCD, ghi nhận service usage, check-out settlement và in VAT invoice | `/reception/dashboard`, `/reception/room-grid`, `/reception/bookings`, `/reception/walk-in`, `/reception/check-in/{bookingId}`, `/reception/check-out/{bookingId}` |
| **Housekeeper** (`ROLE_HOUSEKEEPER`) | Nhận notification phòng cần dọn và cập nhật trạng thái dọn phòng đồng bộ về Front Office | `/housekeeping/dashboard`, `/housekeeping/rooms/data` |
| **Manager** (`ROLE_MANAGER`) | Quản lý room type, room, seasonal price list, branch service, staff account thuộc chi nhánh, VIP policy override, revenue chart (Chart.js) và export `.xlsx` | `/manager/dashboard`, `/manager/rooms`, `/manager/pricing`, `/manager/services`, `/manager/staff`, `/manager/vip-policy`, `/manager/reports/revenue`, `/manager/reports/revenue/export` |
| **Admin** (`ROLE_ADMIN`) | Chain executive dashboard, báo cáo tài chính toàn chuỗi (Chart.js và xuất `.xlsx`), quản lý branch, quản trị account và RBAC toàn hệ thống, shared catalog (amenity, service category), global VIP policy, review moderation | `/admin/dashboard`, `/admin/reports`, `/admin/reports/export`, `/admin/branches`, `/admin/accounts`, `/admin/catalog`, `/admin/vip-policy`, `/admin/reviews` |

---

## Kiến trúc và tech stack

Codebase áp dụng kiến trúc 3-tier (Controller -> Service -> Repository), kết hợp tầng Mapper thuần Java (`13` class trong `com.hotel.chain.mapper`, không phụ thuộc Repository) cho việc map Entity và DTO.

| Thành phần | Công nghệ / Thư viện | Chi tiết sử dụng trong dự án |
| :--- | :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.3.5, Spring MVC | `28` Web MVC controllers (SSR) và `8` REST controllers (`/api/**`) |
| **Frontend** | Thymeleaf, Layout Dialect, Bootstrap 5.3 | `65` HTML template, Fetch API, Flatpickr, Swiper, Leaflet, Chart.js |
| **Security** | Spring Security 6, `jjwt` 0.12.6 | JWT lưu trong HttpOnly cookie `ACCESS_TOKEN` cho web view, header `Bearer` cho API |
| **Database** | Spring Data JPA, Hibernate | `21` JPA entity; chọn PostgreSQL, MySQL hoặc SQL Server qua Spring profile; H2 cho test |
| **WebSocket** | Spring WebSocket STOMP, SockJS | Endpoint `/ws` đồng bộ Room Grid và push notification theo chi nhánh/tài khoản |
| **Document và Export** | ZXing 3.5.3, OpenPDF 2.0.3, JDK OOXML | Tạo QR lookup, xuất PDF invoice và export báo cáo `.xlsx` thuần JDK |
| **Tích hợp ngoài** | PayOS API v2, Cloudinary 1.39.0, Gemini 2.5 Flash | Có fallback sang PayOS Sandbox và lưu ảnh tại `/uploads/**` khi chưa cấu hình API key |
| **API Docs** | SpringDoc OpenAPI 2.6.0 | Swagger UI tại `/swagger-ui.html` |

---

## Hướng dẫn cài đặt và chạy dự án

### Yêu cầu môi trường

- JDK 17 trở lên
- Docker Desktop (hoặc instance PostgreSQL, MySQL, SQL Server chạy sẵn)
- Maven Wrapper đi kèm repo (`./mvnw` hoặc `mvnw.cmd`)

### 1. Cấu hình environment variables

```bash
cp .env.example .env
# Windows PowerShell:
# copy .env.example .env
```

`application.yml` tự động nạp file `.env` ở thư mục gốc và file tùy chọn `src/main/resources/application-local.yml`. Cả hai file này đều được bỏ qua trong `.gitignore`.

| Environment variable | Mặc định | Mục đích |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | `postgres,local` | Profile database đang dùng: `postgres`, `mysql` hoặc `sqlserver` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_POOL_MAX`, `DB_POOL_MIN` | `jdbc:postgresql://localhost:5432/hotel_chain_db` (`5` / `1`) | Chuỗi kết nối, thông tin đăng nhập database và giới hạn connection pool (tối ưu cho Supabase PostgreSQL) |
| `SERVER_PORT` | `8080` | Cổng chạy web server |
| `APP_BASE_URL` | `http://localhost:8080` | Base URL cho link email xác nhận, QR lookup và PayOS `returnUrl` |
| `JWT_SECRET` | Dev fallback trong `application.yml` | Secret key ký JWT (nên đặt chuỗi >= 256 bit trên môi trường deploy) |
| `PAYOS_CLIENT_ID`, `PAYOS_API_KEY`, `PAYOS_CHECKSUM_KEY`, `PAYOS_SANDBOX_CONFIRM_ENABLED` | Để trống (`true`) | Để trống 3 key để chạy PayOS VietQR Sandbox; điền đủ để kết nối PayOS thật |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Để trống | Để trống để lưu file upload vào thư mục `uploads/` và phục vụ tại `/uploads/**` |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | Tùy chọn | Cấu hình SMTP gửi email thật cho register confirmation, OTP forgot password và booking |
| `GEMINI_API_KEY` | Tùy chọn | Bật phản hồi trực tiếp từ Google Gemini 2.5 Flash cho chatbot AI |

### 2. Khởi chạy database và ứng dụng

```bash
# Chạy PostgreSQL qua Docker Compose (có thể thay bằng mysql hoặc sqlserver)
docker compose -f docker/docker-compose.yml up -d postgres

# Chạy ứng dụng Spring Boot (Linux / macOS)
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres

# Chạy ứng dụng Spring Boot (Windows PowerShell)
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=postgres
```

Hoặc chạy full stack container (PostgreSQL cùng Spring Boot app):

```bash
docker compose -f docker/docker-compose.yml --profile full up -d --build
```

Sau khi ứng dụng khởi động:
- Web portal: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Chạy test suite

Bộ test chạy độc lập bằng H2 in-memory (profile `test`), không cần kết nối database ngoài:

```bash
./mvnw -B clean verify
```

Trên Windows sử dụng JDK 22 trở lên, thêm ByteBuddy agent cho Mockito nếu cần:

```powershell
.\mvnw.cmd -B clean verify '-DargLine=-javaagent:C:/Users/<USER>/.m2/repository/net/bytebuddy/byte-buddy-agent/1.14.19/byte-buddy-agent-1.14.19.jar -XX:+EnableDynamicAgentLoading'
```

---

## Tài khoản demo

Khi chạy trên database trống, `DatabaseSeeder` tự động seed dữ liệu 3 chi nhánh mẫu, room type, room, service, booking mẫu và các account bên dưới (mật khẩu chung: `123456`):

| Role | Username | Email | Branch |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin` | `admin@hotelchain.vn` | Toàn chuỗi |
| **Manager** | `manager_hn` | `manager.hn@hotelchain.vn` | Hà Nội |
| **Manager** | `manager_dn` | `manager.dn@hotelchain.vn` | Đà Nẵng |
| **Receptionist** | `reception_hn` | `reception.hn@hotelchain.vn` | Hà Nội |
| **Receptionist** | `reception_dn` | `reception.dn@hotelchain.vn` | Đà Nẵng |
| **Housekeeper** | `housekeeper_hn` | `hk.hn@hotelchain.vn` | Hà Nội |
| **Customer** | `customer1` | `khach1@gmail.com` | Khách hàng |

---

## Cấu trúc thư mục và tài liệu

```text
hotel_management/
├── database/                   # schema.sql (21 bảng), seed_data.sql (MySQL), demo/, migration/ (001-007)
├── docker/                     # Dockerfile, docker-compose.yml (postgres, mysql, sqlserver, profile full)
├── docs/                       # tài liệu phân tích, thiết kế hệ thống, sprint plan và hướng dẫn setup
└── src/
    ├── main/java/com/hotel/chain/
    │   ├── chatbot/            # HotelChatbotService và chatbot guardrail
    │   ├── config/             # SecurityConfig, WebMvcConfig, WebSocketConfig, DatabaseSeeder
    │   ├── controller/         # api/ (REST) và web/ (pub, auth, customer, reception, housekeeping, manager, admin)
    │   ├── dto/                # request/, response/, common/
    │   ├── entity/             # 21 JPA entities, base/ và enums/
    │   ├── exception/          # GlobalExceptionHandler và custom exceptions
    │   ├── mapper/             # 13 Spring @Component mapper thuần Java
    │   ├── repository/         # Spring Data JPA repositories và projections
    │   ├── security/           # JWT provider/filter, CustomUserDetailsService, login handlers
    │   ├── service/            # service interfaces, impl/, Excel OOXML exporter, QR và PDF invoice
    │   ├── storage/            # CloudinaryStorageService kèm fallback local /uploads/**
    │   └── websocket/          # cấu hình và payload đồng bộ qua STOMP
    └── main/resources/
        ├── i18n/               # message bundle tiếng Việt và tiếng Anh
        ├── static/             # CSS, JS (room-grid, housekeeping, notifications, chatbot)
        └── templates/          # 65 Thymeleaf template và fragment
```

Danh mục tài liệu trong thư mục `docs/`:
- Phân tích nghiệp vụ: [REQUIREMENTS.md](docs/REQUIREMENTS.md), [USE_CASES.md](docs/USE_CASES.md), [UC_SPECIFICATIONS.md](docs/UC_SPECIFICATIONS.md), [PERSONA.md](docs/PERSONA.md)
- Thiết kế hệ thống: [ENTITY.md](docs/ENTITY.md), [ERD.md](docs/ERD.md), [UI_SPECIFICATION.md](docs/UI_SPECIFICATION.md), [API_SPECIFICATION.md](docs/API_SPECIFICATION.md), [SEQUENCE_DIAGRAM.md](docs/SEQUENCE_DIAGRAM.md)
- Setup và workflow: [SETUP.md](docs/SETUP.md), [PAYOS_INTEGRATION_GUIDE.md](docs/PAYOS_INTEGRATION_GUIDE.md), [CI_CD_SETUP.md](docs/CI_CD_SETUP.md), [DIRECTORY_STRUCTURE.md](docs/DIRECTORY_STRUCTURE.md), [GIT_WORKFLOW.md](docs/GIT_WORKFLOW.md)
- Kế hoạch sprint: [ROLES.md](docs/ROLES.md), [SPRINT_1.md](docs/SPRINT_1.md), [SPRINT_2.md](docs/SPRINT_2.md), [SPRINT_3.md](docs/SPRINT_3.md), [SPRINT_4.md](docs/SPRINT_4.md), [SPRINT_5.md](docs/SPRINT_5.md)
