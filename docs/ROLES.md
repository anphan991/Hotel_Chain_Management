# 👥 Bảng Phân Chia Vai Trò & Nhiệm Vụ Thành Viên (ROLES & TASK ASSIGNMENT)

### Đề tài: Website Quản Lý Chuỗi Khách Sạn UTEHotel
- **Công nghệ chính:** Spring Boot 3.3, Thymeleaf, Bootstrap 5, Spring Data JPA, Multi-DB (PostgreSQL / MySQL / SQL Server), Spring Security JWT, WebSocket STOMP, Cloudinary, Cổng thanh toán PayOS, Chatbot AI.
- **Quy mô nhóm:** 4 thành viên (Ký hiệu: **A**, **B**, **C**, **D**).
- **Thời gian thực hiện:** 6 tuần (Gồm 3 Sprint × 2 tuần/Sprint).
- **4 Actor chính được giảng viên đánh giá:** **Guest** (Khách vãng lai), **User** (Khách hàng thành viên), **Manager** (Quản lý chi nhánh & vận hành Lễ tân), **Admin** (Quản trị viên toàn chuỗi).

---

## 1. Ma Trận Phân Chia Trách Nhiệm (RACI Matrix)

| Module / Phân hệ chức năng | Thành viên A (Tech Lead) | Thành viên B (Booking & Customer) | Thành viên C (Front Office / Lễ tân) | Thành viên D (Manager & Chatbot) |
|---|:---:|:---:|:---:|:---:|
| **Kiến trúc DB, JPA Entities & DevOps** | **R / A** | C | C | C |
| **Security, JWT, Cookie & Phân quyền RBAC** | **R / A** | I | I | I |
| **Trang chủ, Tìm kiếm & Lọc phòng trống (`PUB`)** | C | **R / A** | I | I |
| **Đặt phòng online & Cổng thanh toán PayOS (`BK`)** | C | **R / A** | I | I |
| **Cổng thông tin Khách hàng, Wishlist, Đánh giá (`CUST`)** | I | **R / A** | I | I |
| **Sơ đồ phòng Realtime Room Grid WebSocket (`FO`)** | C | I | **R / A** | C |
| **Nghiệp vụ Lễ tân: Check-in, Check-out, In hóa đơn (`FO`)** | I | I | **R / A** | C |
| **Đặt phòng tại quầy (Walk-in) & Dịch vụ minibar (`FO`)** | I | I | **R / A** | C |
| **Quản lý danh mục Phòng, Hạng phòng, Bảng giá mùa vụ (`MGR`)**| I | I | C | **R / A** |
| **Quản lý Dịch vụ & Báo cáo doanh thu chi nhánh Chart.js (`MGR`)**| I | I | I | **R / A** |
| **Chatbot AI tư vấn phòng & giải đáp chính sách (`AI`)** | C | C | I | **R / A** |
| **Quản trị chi nhánh, Tài khoản & Báo cáo chuỗi (`ADM`)** | **R / A** | I | I | I |

> **Quy ước RACI:**
> - **R (Responsible):** Người trực tiếp viết code và chịu trách nhiệm chính hoàn thành.
> - **A (Accountable):** Người duyệt code (Pull Request), nghiệm thu chất lượng.
> - **C (Consulted):** Người đóng góp ý kiến, phối hợp API liên quan.
> - **I (Informed):** Người được thông báo để nắm thông tin tiến độ.

---

## 2. Chi Tiết Phân Công Từng Thành Viên (Ownership Scope)

---

### 👤 THÀNH VIÊN A - Tech Lead / Security, Core Backend & Quản Trị Chuỗi (Admin)

#### 1. Trách nhiệm chính:
- Thiết lập khung dự án, cấu hình kết nối đa Database (PostgreSQL / MySQL / SQL Server) qua Spring Profiles.
- Khởi tạo toàn bộ **20 JPA Entities** kế thừa `BaseEntity` (tương ứng **21 bảng** trong `database/schema.sql`) và các Enum chuẩn theo `docs/ERD.md`.
- Cài đặt **Spring Security 6 + JWT**: xác thực bằng Form Login Thymeleaf, ghi nhớ phiên qua Cookie HttpOnly `ACCESS_TOKEN` và cấp token Bearer cho `/api/**`.
- Tích hợp **Cloudinary Storage Service** (`/api/upload/image`, có fallback lưu cục bộ `/uploads/**`) phục vụ upload ảnh phòng, chi nhánh và avatar.
- Xây dựng phân hệ **Quản trị toàn chuỗi (`Admin`)**: Quản lý chi nhánh (`UC24`), Quản lý tài khoản toàn hệ thống (`UC25`), Chính sách VIP (`UC26`), Kiểm duyệt đánh giá (`UC28`), Dashboard báo cáo chuỗi (`UC23`, `UC29`).

#### 2. Phạm vi thư mục Code (Package & Template Scope):
```text
src/main/java/com/hotel/chain/
├── config/ (SecurityConfig, JpaAuditingConfig, CloudinaryConfig, DatabaseSeeder)
├── security/ (jwt/, handler/, CustomUserDetailsService)
├── entity/ (Toàn bộ 20 @Entity classes và enums/)
├── storage/ (CloudinaryStorageService)
├── controller/web/admin/ (AdminBranchController, AdminAccountController, AdminVipPolicyController, AdminReviewController)
├── controller/api/ (AuthApiController, UploadApiController)
src/main/resources/templates/
├── layout/ (main.html, reception.html, fragments/)
└── admin/ (branch/, user/, review/, vip-policy.html, report/)
```

#### 3. Use Cases & Màn hình phụ trách:
- **Use Cases:** `UC01`, `UC02`, `UC03`, `UC04`, `UC23`, `UC24`, `UC25`, `UC26`, `UC27`, `UC28`, `UC29`, `UC30`.
- **Màn hình UI:** `AUTH01`, `AUTH02`, `AUTH03`, `ADM01`, `ADM02`, `ADM03`, `ADM04`, `ADM05`, `ADM06`, `SYS01`.
- **Routes / API Endpoints:** `/login`, `/register`, `/admin/**`, `/api/auth/**`, `/api/upload/**`.

---

### 👤 THÀNH VIÊN B - Customer Experience, Public Portal & Luồng Đặt Phòng / PayOS

#### 1. Trách nhiệm chính:
- Xây dựng giao diện công khai cho **Guest**: Trang chủ đẹp mắt, giới thiệu chuỗi, các chi nhánh nổi bật.
- Thuật toán cốt lõi **Tìm kiếm & Lọc phòng trống theo ngày**: Truy vấn SQL lọc trừ các phòng đã bị trùng lịch đặt giữa `checkInDate` và `checkOutDate`.
- Quy trình **Đặt phòng trực tuyến (Booking Flow)**: Điền form đặt phòng, giữ phòng tạm 15 phút chống overbooking (`/api/bookings/hold`).
- **Tích hợp Cổng thanh toán PayOS**: Tạo link thanh toán VietQR cọc, viết Webhook Controller nhận callback tự động cập nhật đơn hàng thành `CONFIRMED`.
- Tích hợp **Email Service**: Gửi email xác nhận đặt phòng kèm mã tra cứu và chi tiết lịch trình.
- Cổng thông tin **Khách hàng (`Customer`)**: Xem lịch sử đặt phòng, hủy đơn có điều kiện hoàn cọc trước 48h, danh sách yêu thích (Wishlist), gửi đánh giá sau check-out.

#### 2. Phạm vi thư mục Code (Package & Template Scope):
```text
src/main/java/com/hotel/chain/
├── controller/web/pub/ (HomeController, BranchPublicController, RoomPublicController)
├── controller/web/customer/ (CustomerBookingController, WishlistController, ReviewController)
├── controller/api/ (BookingApiController, PaymentApiController, CustomerApiController)
├── service/ (BookingService, PaymentService, EmailService, RoomSearchService)
├── repository/ (BookingRepository, PaymentRepository, WishlistRepository, ReviewRepository)
src/main/resources/templates/
├── public/ (index.html, rooms/, branches/)
├── customer/ (bookings.html, booking-detail.html, wishlist.html, write-review.html)
└── email/ (booking-confirmed.html, booking-cancelled.html)
```

#### 3. Use Cases & Màn hình phụ trách:
- **Use Cases:** `UC05`, `UC06`, `UC07`, `UC08`, `UC09`, `UC10`, `UC11`, `UC12`, `UC13`, `UC14`, `UC15`, `UC16`, `UC31`.
- **Màn hình UI:** `PUB01`, `PUB02`, `PUB03`, `PUB04`, `PUB05`, `PUB06`, `BK01`, `BK02`, `BK03`, `BK04`, `CUST01`, `CUST02`, `CUST03`, `CUST04`.
- **API Endpoints:** `/api/public/**`, `/api/bookings/**`, `/api/payments/**`, `/api/customer/**`.

---

### 👤 THÀNH VIÊN C - Front Office / Nghiệp Vụ Lễ Tân Máy Tính & Realtime WebSocket

#### 1. Trách nhiệm chính:
- Thiết kế giao diện máy tính để bàn (Desktop Web App) chuyên dụng cho **Lễ tân (`Receptionist`)** và Buồng phòng: thanh tác vụ nhanh, bố cục tối ưu thao tác chuột và bàn phím.
- **Sơ đồ phòng trực quan Realtime Room Grid (`FO01`)**:
  - Hiển thị lưới phòng theo từng tầng (Floor), màu sắc trực quan: Xanh lá (Trống), Đỏ (Đang ở), Vàng cam (Đã đặt cọc), Xanh lam (Đang dọn dẹp), Xám (Bảo trì).
  - Tích hợp **WebSocket STOMP (`/ws`)**: Khi khách cọc online thành công hoặc Lễ tân khác nhận/trả phòng, ô phòng lập tức đổi màu mà không cần F5.
- **Nghiệp vụ Check-in nhận phòng (`FO03`)**: Đối chiếu mã đơn, quét/nhập số CCCD khách, gán số phòng vật lý trống (`P101`, `P202`), bàn giao phòng.
- **Nghiệp vụ Ghi nhận dịch vụ phòng (`FO04`)**: Thêm nước ngọt minibar, giặt ủi, đồ ăn nhanh vào chi tiết phòng lưu trú.
- **Nghiệp vụ Check-out & In hóa đơn (`FO05`)**: Tổng hợp tiền phòng + dịch vụ phát sinh – tiền cọc đã đóng; thu tiền mặt hoặc quẹt thẻ; đóng hóa đơn và xuất file in hóa đơn VAT (khổ A4 / 80mm).
- **Đặt phòng tại quầy Walk-in (`FO02`)**: Tạo phiếu đặt cho khách đến trực tiếp không qua website.

#### 2. Phạm vi thư mục Code (Package & Template Scope):
```text
src/main/java/com/hotel/chain/
├── controller/web/reception/ (RoomGridController, CheckInController, CheckOutController, WalkInController)
├── controller/web/housekeeping/ (HousekeepingController)
├── controller/api/ (FrontOfficeApiController)
├── websocket/ (RoomStatusMessage, WebSocketEventListener, NotificationMessage)
├── service/ (FrontOfficeService, InvoiceService, RoomAllocationService)
src/main/resources/templates/
├── reception/ (room-grid.html, check-in.html, check-out.html, walk-in.html, invoice-print.html)
└── housekeeping/ (cleaning-list.html)
src/main/resources/static/js/
└── pages/room-grid-socket.js (SockJS + STOMP listener)
```

#### 3. Use Cases & Màn hình phụ trách:
- **Use Cases:** `UC17`, `UC32`, `UC33`, `UC34`.
- **Màn hình UI:** `FO01`, `FO02`, `FO03`, `FO04`, `FO05`, `FO06`, `FO07`, `SYS02`.
- **Routes & Socket Endpoints:** `/reception/**`, `/housekeeping/**`, Topic `/topic/branch/{branchId}/rooms`, `/topic/branch/{branchId}/notifications`.

---

### 👤 THÀNH VIÊN D - Branch Management (Quản Lý Chi Nhánh) & Trợ Lý Ảo Chatbot AI

#### 1. Trách nhiệm chính:
- Xây dựng toàn bộ phân hệ **Quản lý Chi nhánh (`Manager`)**:
  - Quản lý danh mục phòng và hạng phòng chi nhánh: sức chứa, diện tích, giá gốc, gắn tiện nghi phòng (`MGR02`).
  - Thiết lập **Bảng giá phòng linh hoạt theo mùa vụ / lễ tết / thời điểm** (`MGR03`).
  - Quản lý danh mục dịch vụ tính phí của chi nhánh: Spa, ăn uống, giặt ủi, thuê xe (`MGR04`).
  - Quản lý nhân viên chi nhánh: tạo tài khoản Lễ tân, Buồng phòng, phân ca trực (`MGR05`).
  - **Báo cáo doanh thu & Công suất phòng chi nhánh (`MGR06`)**: Tích hợp thư viện **Chart.js** vẽ biểu đồ tỷ lệ lấp đầy phòng, doanh thu theo tháng.
- Xây dựng **Tính Năng Mới: Trợ Lý Ảo Chatbot AI Tư Vấn Đặt Phòng**:
  - Thiết kế Chat Widget nổi ở góc phải website (hộp chat mini mở/đóng).
  - Tích hợp AI API (**Google Gemini 2.5 Flash API** — `gemini-2.5-flash`) qua Controller `/api/chatbot/chat` kèm `ChatbotGuardrail`.
  - Chatbot nhận câu hỏi tự nhiên của khách (VD: *"Tìm giúp mình phòng cho 2 người ở Đà Nẵng cuối tuần này dưới 1 triệu"*), phân tích trích xuất thực thể, truy vấn cơ sở dữ liệu và trả về câu trả lời kèm thẻ gợi ý phòng có nút "Xem chi tiết".

#### 2. Phạm vi thư mục Code (Package & Template Scope):
```text
src/main/java/com/hotel/chain/
├── controller/web/manager/ (ManagerRoomController, PriceListController, ManagerServiceController, ManagerReportController, ManagerVipPolicyController)
├── controller/api/ (ChatbotApiController, ChatbotTestApiController)
├── chatbot/ (HotelChatbotService, GeminiClient, ChatbotGuardrail, HotelKnowledgePrompt)
├── service/ (RoomTypeService, PriceListService, HotelServiceCatalogService, BranchReportService)
src/main/resources/templates/
├── manager/ (room-type/, price-list/, service/, revenue/, vip-policy.html, staff/)
└── fragments/ (chatbot-widget.html)
src/main/resources/static/js/
└── pages/chatbot.js
```

#### 3. Use Cases & Màn hình phụ trách:
- **Use Cases:** `UC18`, `UC19`, `UC20`, `UC21`, `UC22`, `UC26` (override chi nhánh), `UC35` (Chatbot AI).
- **Màn hình UI:** `MGR01`, `MGR02`, `MGR03`, `MGR04`, `MGR05`, `MGR06`, `MGR07`, `PUB07` (Chatbot Widget).
- **Routes / API Endpoints:** `/manager/**`, `/api/chatbot/chat`, `/api/chatbot/test`.

---

## 3. Lộ Trình Triển Khai Chi Tiết Theo 3 Sprint (6 Tuần)

```
        SPRINT 1 (Tuần 1 - 2)               SPRINT 2 (Tuần 3 - 4)               SPRINT 3 (Tuần 5 - 6)
┌───────────────────────────────────┐ ┌───────────────────────────────────┐ ┌───────────────────────────────────┐
│ • DB & 20 JPA Entities (21 bảng)  │ │ • Booking Online & PayOS cọc 50%  │ │ • Sơ đồ phòng WebSocket Realtime  │
│ • Security JWT + Cookie Login     │ │ • Lễ tân: Check-in, Check-out     │ │ • Hoàn thiện Chatbot AI           │
│ • Layout & Tìm kiếm phòng trống   │ │ • In hóa đơn VAT thanh toán       │ │ • Báo cáo biểu đồ Chart.js        │
│ • Khung giao diện Lễ tân desktop  │ │ • Quản lý chi nhánh Admin & Mgr   │ │ • E2E Testing, Tối ưu & Báo cáo   │
└───────────────────────────────────┘ └───────────────────────────────────┘ └───────────────────────────────────┘
```

---

### 📅 SPRINT 1 (Tuần 1 & Tuần 2): Nền Tảng Cơ Sở, Xác Thực & Nghiệp Vụ Cơ Bản

- **Thành viên A (Tech Lead):**
  - [x] Tạo project Spring Boot 3.3, cấu hình Multi-DB profiles (`application-postgres.yml`, `mysql`, `sqlserver`).
  - [x] Viết 20 JPA Entity classes kế thừa `BaseEntity` theo đúng `schema.sql` (21 bảng) và `docs/ERD.md`.
  - [x] Cài đặt Spring Security 6, JWT Filter, BCrypt encoder; viết trang Đăng ký (`AUTH01`), Đăng nhập (`AUTH02`).
  - [x] Tạo layout chung Bootstrap 5 Thymeleaf (Thanh Header điều hướng phân quyền, Footer).
- **Thành viên B:**
  - [x] Xây dựng giao diện Trang chủ (`PUB01`) và Trang giới thiệu chi nhánh (`PUB04`).
  - [x] Viết Repository query và Service tìm kiếm phòng trống theo ngày (`checkIn`, `checkOut`, `branchId`).
  - [x] Hoàn thiện màn hình Danh sách phòng trống (`PUB02`) và Chi tiết phòng kèm tiện nghi (`PUB03`).
- **Thành viên C:**
  - [x] Thiết kế khung Layout Desktop cho Lễ tân (Sidebar thu gọn, Navbar hiển thị thông tin ca trực).
  - [x] Xây dựng trang Quản lý danh sách đơn đặt phòng tại chi nhánh (`FO06`).
  - [x] Viết màn hình Tạo đơn đặt trực tiếp tại quầy Walk-in (`FO02`).
- **Thành viên D:**
  - [x] Xây dựng CRUD Quản lý danh mục phòng và hạng phòng chi nhánh (`MGR02`).
  - [x] Xây dựng module Thiết lập bảng giá mùa vụ/ngày lễ (`MGR03`).
  - [x] Đăng ký API Key Google Gemini, tạo prototype backend kết nối Gemini API.

🎯 **Definition of Done (DoD) Sprint 1:** Hệ thống chạy được, người dùng đăng nhập/đăng ký thành công và được chuyển hướng đúng theo vai trò; khách tìm kiếm thấy phòng trống thực tế trong Database.

---

### 📅 SPRINT 2 (Tuần 3 & Tuần 4): Luồng Giao Dịch Cốt Lõi, Check-in/Check-out & Chatbot AI

- **Thành viên A:**
  - [x] Hoàn thiện phân hệ Admin: Quản lý chi nhánh (`ADM02`), Quản trị tài khoản & cấp quyền (`ADM03`).
  - [x] Tích hợp Cloudinary Storage API: viết REST endpoint upload ảnh kéo thả cho Lễ tân và Manager.
  - [x] Cấu hình CORS, Global Exception Handler bắt lỗi dữ liệu toàn cục.
- **Thành viên B (Trọng tâm Booking & PayOS):**
  - [x] Màn hình điền thông tin đặt phòng (`BK01`), giữ phòng tạm 15 phút.
  - [x] Tích hợp cổng PayOS: tạo mã QR thanh toán cọc (`BK02`), đếm ngược thời gian.
  - [x] Viết Webhook PayOS xác nhận tiền về, tự động cập nhật đơn sang `CONFIRMED`.
  - [x] Tích hợp gửi email xác nhận đặt phòng qua SMTP Gmail.
  - [x] Màn hình tra cứu đơn đặt phòng công khai bằng mã + SĐT (`BK04`).
- **Thành viên C (Trọng tâm Lễ tân Check-in & Check-out):**
  - [x] **Màn hình Check-in (`FO03`):** Đối chiếu CCCD khách, chọn gán số phòng cụ thể (`P101`), cập nhật trạng thái phòng thành `OCCUPIED`.
  - [x] **Màn hình Ghi nhận dịch vụ (`FO04`):** Thêm nước ngọt minibar, giặt ủi vào phòng đang ở.
  - [x] **Màn hình Check-out (`FO05`):** Tính toán chi phí (Tiền phòng + Dịch vụ – Tiền cọc), thanh toán phần còn lại, đóng hóa đơn.
  - [x] **Giao diện In hóa đơn:** Định dạng bản in thanh toán chuẩn VAT đẹp mắt, tự chuyển phòng về trạng thái `CLEANING`.
- **Thành viên D (Trọng tâm Quản lý chi nhánh & Chatbot):**
  - [x] Quản lý danh mục dịch vụ chi nhánh (`MGR04`).
  - [x] Quản lý nhân viên chi nhánh: tạo tài khoản Lễ tân, Buồng phòng (`MGR05`).
  - [x] **Xây dựng Chatbot AI:** Tạo Chat Widget góc phải màn hình; kết nối Gemini API để giải đáp chính sách khách sạn (giờ check-in 14h, check-out 12h, quy định trẻ em) và gợi ý phòng trống.

🎯 **Definition of Done (DoD) Sprint 2:** Hoàn tất 100% Kịch bản "Vàng": Khách đặt phòng cọc PayOS -> Lễ tân Check-in -> Ghi nhận nước ngọt minibar -> Lễ tân Check-out xuất hóa đơn. Chatbot trả lời được câu hỏi của khách.

---

### 📅 SPRINT 3 (Tuần 5 & Tuần 6): Realtime WebSocket, Báo Cáo Thống Kê, Hoàn Thiện & Nghiệm Thu

- **Thành viên C (Realtime WebSocket):**
  - [x] Hoàn thiện **Sơ đồ phòng Realtime Room Grid (`FO01`)**: ma trận phòng theo tầng.
  - [x] Tích hợp STOMP WebSocket: Khi khách cọc thành công hoặc Lễ tân check-in/check-out, màu phòng tự đổi tức thì (Xanh/Đỏ/Vàng/Lam) trên màn hình Lễ tân khác.
  - [x] Hộp thông báo pop-up Toast (`SYS02`) phát chuông nhẹ khi có đơn đặt phòng online mới.
- **Thành viên D:**
  - [x] Xây dựng Dashboard Báo cáo doanh thu & Công suất phòng chi nhánh bằng biểu đồ **Chart.js** (`MGR06`).
  - [x] Hoàn thiện Chatbot AI: thêm gợi ý câu hỏi nhanh (Quick Prompts), tinh chỉnh câu trả lời thân thiện.
- **Thành viên B:**
  - [x] Hoàn thiện Cổng khách hàng: Lịch sử đặt phòng (`CUST01`), Hủy phòng hoàn cọc tự động (`CUST02`), Danh sách phòng yêu thích (`CUST03`).
  - [x] Màn hình Đánh giá sau lưu trú kèm ảnh Cloudinary (`CUST04`).
- **Thành viên A:**
  - [x] Dashboard thống kê KPI chuỗi (`ADM01`) và Báo cáo so sánh doanh thu chi nhánh (`ADM05`).
  - [x] Kiểm duyệt đánh giá khách hàng (`ADM06`).
  - [x] Đóng gói Docker Compose và chuẩn bị dữ liệu mẫu (`seed_data.sql`) phong phú để demo mượt mà.
- **Cả 4 thành viên (Tuần 6 - Tuần cuối):**
  - [x] Chạy kiểm thử luồng End-to-End (E2E Testing), rà soát bảo mật và bẫy lỗi form nhập liệu.
  - [x] Xuất các sơ đồ Sequence Diagrams từ `docs/UC_SPECIFICATIONS.md` vào báo cáo Word.
  - [x] Hoàn thiện Slide thuyết trình, phân công kịch bản demo sống trước hội đồng giảng viên.

---

## 4. Quy Tắc Làm Việc Nhóm & Quản Lý Mã Nguồn Git

1. **Quy tắc Phân nhánh Git (Gitflow Standard):**
   - Nhánh `main`: Mã nguồn chính thức, chỉ merge khi có sự đồng thuận của cả nhóm và đã test chạy ổn định.
   - Nhánh `develop`: Nơi tích hợp code hằng ngày của cả 4 thành viên.
   - Mỗi người làm tính năng gì tạo nhánh riêng từ `develop`:
     - Bạn A: `feature/auth-security`, `feature/admin-branch`
     - Bạn B: `feature/public-search`, `feature/booking-payos`
     - Bạn C: `feature/reception-roomgrid`, `feature/checkin-checkout`
     - Bạn D: `feature/manager-rooms`, `feature/ai-chatbot`
2. **Quy tắc Commit & Pull Request (PR):**
   - Commit message rõ ràng: `feat: tích hợp webhook payos`, `fix: lỗi date picker checkin`.
   - Tuyệt đối không commit đè lên file của bạn khác; khi xong tính năng, tạo Pull Request vào `develop` để Bạn A (Tech Lead) review trước khi merge.
3. **Daily Standup 10 phút:**
   - Mỗi tối họp nhanh 10 phút online trả lời ngắn gọn:
     1. *Hôm nay bạn đã hoàn thành task nào?*
     2. *Ngày mai bạn sẽ code task nào?*
     3. *Có gặp lỗi hay bị vướng ở đâu cần người khác hỗ trợ không?*
