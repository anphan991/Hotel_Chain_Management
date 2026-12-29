# 🏨 UTEHotel - Hệ Thống Quản Lý Chuỗi Khách Sạn

> **Đề tài môn học:** Lập trình Web & Kỹ nghệ Phần mềm (WEPR / CNPM) - Trường Đại học Sư phạm Kỹ thuật TP.HCM (HCMUTE).  
> **Kiến trúc:** Monolith Spring Boot 3-Tier (Server-Side Rendering với Thymeleaf) kết hợp REST API AJAX, WebSocket STOMP và Cloud Services.

---

## 🌟 Giới Thiệu Dự Án

Website quản lý **chuỗi khách sạn UTEHotel** (hỗ trợ nhiều chi nhánh trên toàn quốc):
- **Khách vãng lai (Guest) & Khách hàng (User):** Tìm kiếm phòng trống theo ngày và chi nhánh, xem chi tiết tiện nghi, đặt phòng và thanh toán đặt cọc trực tuyến qua VietQR PayOS, xem lịch sử và đánh giá sau lưu trú.
- **Lễ tân chi nhánh (Receptionist):** Giao diện máy tính chuyên dụng với Sơ đồ phòng trực quan Realtime Room Grid (WebSocket STOMP), thủ tục Check-in (đối chiếu CCCD, gán phòng), ghi nhận dịch vụ minibar, Check-out quyết toán và in hóa đơn VAT.
- **Quản lý chi nhánh (Manager):** Quản lý danh mục phòng, thiết lập bảng giá linh hoạt theo mùa vụ/lễ tết, quản lý dịch vụ chi nhánh, xem báo cáo doanh thu & công suất phòng biểu đồ Chart.js.
- **Quản trị viên (Admin):** Quản trị chuỗi chi nhánh toàn quốc, cấp quyền tài khoản nhân sự, kiểm duyệt đánh giá, xem báo cáo so sánh doanh thu các chi nhánh.
- **Trợ lý ảo Chatbot AI:** Tích hợp Google Gemini API tư vấn chọn phòng và giải đáp chính sách khách sạn 24/7.

---

## 🛠️ Công Nghệ Sử Dụng

- **Backend:** Spring Boot 3.3 (Java 17), Spring MVC, Spring Data JPA, Spring Security 6.
- **Frontend:** Thymeleaf + Layout Dialect, Bootstrap 5, Bootstrap Icons, JavaScript (Fetch API, SockJS, STOMP.js, Chart.js).
- **Cơ sở dữ liệu:** Đa hệ quản trị CSDL qua Spring Profiles (`postgresql` / `mysql` / `sqlserver`).
- **Bảo mật:** JWT (jjwt 0.12) lưu trong Cookie `HttpOnly` cho Web views và Header `Bearer` cho REST API `/api/**`.
- **Realtime:** WebSocket STOMP qua SockJS fallback (cập nhật màu sắc sơ đồ phòng tức thì).
- **Lưu trữ đám mây:** Cloudinary CDN (tải lên và quản lý ảnh phòng, ảnh chi nhánh, avatar; tự động fallback lưu cục bộ `/uploads/**` khi chưa cấu hình Cloudinary).
- **Cổng thanh toán:** PayOS (thanh toán cọc 50% quét mã VietQR tự động qua Webhook callback, giữ phòng 15 phút).
- **Trí tuệ nhân tạo:** Google Gemini 2.5 Flash API (`gemini-2.5-flash` + `ChatbotGuardrail` tư vấn phòng).
- **DevOps:** Docker, Docker Compose, Maven Wrapper.

---

## 🚀 Hướng Dẫn Cài Đặt & Khởi Chạy Nhanh

```bash
# 1. Sao chép file cấu hình môi trường mẫu
cp .env.example .env

# 2. Khởi chạy cơ sở dữ liệu qua Docker Compose (mặc định PostgreSQL)
docker compose -f docker/docker-compose.yml up -d postgres

# 3. Chạy ứng dụng Spring Boot bằng Maven Wrapper
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
# (Hoặc dùng profile: -Dspring-boot.run.profiles=mysql hoặc sqlserver)
```

- **Website truy cập tại:** `http://localhost:8080`
- **Tài khoản demo được seed tự động bởi `DatabaseSeeder` (mật khẩu chung `123456`):**
  - **Admin:** `admin` / `123456`
  - **Manager:** `manager_hn` hoặc `manager_dn` / `123456`
  - **Receptionist:** `reception_hn` hoặc `reception_dn` / `123456`
  - **Housekeeper:** `housekeeper_hn` / `123456`
  - **Customer:** `customer1` / `123456`

---

## 📚 Bộ Hồ Sơ Tài Liệu Dự Án (Documentation)

Toàn bộ hệ thống tài liệu phân tích, thiết kế, kiến trúc và quản lý dự án được lưu trữ chi tiết trong thư mục `docs/`:

### 1. Phân Tích Yêu Cầu & Nghiệp Vụ (Requirements & Analysis)
- [docs/PERSONA.md](docs/PERSONA.md): 6 Chân dung người dùng đại diện 4 vai trò chính (Guest, Customer, Manager, Admin) và 5 vai trò RBAC.
- [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md): Bảng đặc tả 44 yêu cầu chức năng & phi chức năng (`REQ-001`–`REQ-044`) với tiêu chuẩn GIVEN-WHEN-THEN và MoSCoW.
- [docs/USE_CASES.md](docs/USE_CASES.md): Danh mục chuẩn 35 Use Case (`UC01`–`UC35`), quan hệ include/extend và sơ đồ Use Case Diagram (Mermaid).
- [docs/UC_SPECIFICATIONS.md](docs/UC_SPECIFICATIONS.md): Đặc tả chi tiết 12 trường cho toàn bộ 35 Use Case (`UC01`–`UC35`).

### 2. Thiết Kế Hệ Thống & Cơ Sở Dữ Liệu (System Design & Modeling)
- [docs/ENTITY.md](docs/ENTITY.md): Mô hình thực thể nghiệp vụ (Domain Class Model) với 20 Java `@Entity` classes (+ bảng nối `room_type_amenities`) và Class Diagram (Mermaid).
- [docs/ERD.md](docs/ERD.md): Thiết kế cơ sở dữ liệu quan hệ chuẩn hóa (21 bảng RDBMS khớp 100% `database/schema.sql`, quan hệ 1-N, 1-1, N-M, Indexes) kèm ERD Diagram (Mermaid).
- [docs/UI_SPECIFICATION.md](docs/UI_SPECIFICATION.md): Đặc tả 41 màn hình giao diện (`AUTH`, `PUB`, `BK`, `CUST`, `FO`, `MGR`, `ADM`, `SYS`), phân loại 5 dạng màn hình, Screen Flow Diagram và đánh giá Heuristic Nielsen.
- [docs/API_SPECIFICATION.md](docs/API_SPECIFICATION.md): Hợp đồng giao tiếp (API Contract) cho REST API (`/api/**`, gồm Chatbot AI & Upload), Spring MVC routes và WebSocket STOMP (`/ws`).
- [docs/SEQUENCE_DIAGRAM.md](docs/SEQUENCE_DIAGRAM.md): 35 Biểu đồ tuần tự (Sequence Diagrams) khớp mã `UC01`–`UC35` bằng mã Mermaid theo chuẩn đồ án mẫu.

### 3. Kế Hoạch Dự Án & Quản Lý Nhóm (Project Management & Sprints)
- [docs/ROLES.md](docs/ROLES.md): Ma trận phân công trách nhiệm (RACI Matrix) và phạm vi thư mục code độc lập cho 4 thành viên A, B, C, D.
- [docs/SPRINT_1.md](docs/SPRINT_1.md): Kế hoạch Sprint 1 (Tuần 1 & 2) - Nền tảng cơ sở, Xác thực & Khám phá phòng.
- [docs/SPRINT_2.md](docs/SPRINT_2.md): Kế hoạch Sprint 2 (Tuần 3 & 4) - Luồng giao dịch cốt lõi, Cọc PayOS, Check-in/out & Chatbot AI.
- [docs/SPRINT_3.md](docs/SPRINT_3.md): Kế hoạch Sprint 3 (Tuần 5 và 6) - Realtime WebSocket STOMP, Báo cáo Chart.js và Đóng gói nghiệm thu.
- [docs/SPRINT_4.md](docs/SPRINT_4.md): Kế hoạch Sprint 4 - Hoàn thiện các Use Case còn lại theo chuẩn `mapper/` (Admin Dashboard, Báo cáo tài chính toàn chuỗi, Nhân sự chi nhánh, Danh mục dùng chung).
- [docs/SPRINT_5.md](docs/SPRINT_5.md): Kế hoạch Sprint 5 - Tái cấu trúc mapper, chuẩn hóa tài liệu và kiểm thử tổng hợp.

### 4. Hướng Dẫn Kỹ Thuật & Phát Triển (Technical Guides)
- [docs/SETUP.md](docs/SETUP.md): Hướng dẫn thiết lập môi trường phát triển (Java 17, Docker, PostgreSQL/MySQL/SQL Server).
- [docs/PAYOS_INTEGRATION_GUIDE.md](docs/PAYOS_INTEGRATION_GUIDE.md): Hướng dẫn cấu hình PayOS thật, Webhook HMAC và cơ chế giữ phòng 15 phút.
- [docs/CI_CD_SETUP.md](docs/CI_CD_SETUP.md): Hướng dẫn pipeline GitHub Actions CI/CD và quy tắc bảo vệ nhánh.
- [docs/DIRECTORY_STRUCTURE.md](docs/DIRECTORY_STRUCTURE.md): Quy ước cấu trúc thư mục mã nguồn chuẩn Spring Boot 3 tầng và phân quyền 5 vai trò RBAC.
- [docs/GIT_WORKFLOW.md](docs/GIT_WORKFLOW.md): Quy trình phân nhánh Gitflow, chuẩn đặt tên commit và quy tắc pull request nhóm.
