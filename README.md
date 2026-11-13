# LT_Web

## 🏨 Hotel Chain Management

Website quản lý **chuỗi khách sạn** (nhiều chi nhánh): đặt phòng, check-in/check-out, hóa đơn, bảng giá, buồng phòng, báo cáo doanh thu.

### Công nghệ
- Spring Boot 3.3 (Java 17), Spring MVC, Spring Security
- Thymeleaf + Layout Dialect, Bootstrap 5
- Spring Data JPA: PostgreSQL / MySQL / SQL Server (chọn bằng profile)
- JWT (jjwt 0.12): HttpOnly cookie cho web, Bearer cho `/api/**`
- WebSocket (STOMP + SockJS): cập nhật realtime
- Cloudinary: lưu trữ ảnh

### Chạy dự án
```bash
cp .env.example .env                                   # điền thông tin
docker compose -f docker/docker-compose.yml up -d postgres
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres   # hoặc mysql / sqlserver
```
Truy cập: http://localhost:8080

### Tài liệu
- [Hướng dẫn cài đặt](docs/SETUP.md)
- [Cấu trúc thư mục](docs/DIRECTORY_STRUCTURE.md)
- [Danh sách Use Case & phân công](docs/USE_CASES.md)
- [Git workflow](docs/GIT_WORKFLOW.md)
