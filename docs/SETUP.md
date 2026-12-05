# 🚀 Hướng dẫn cài đặt môi trường

## 1. Yêu cầu
| Công cụ | Phiên bản |
|---|---|
| JDK | 17+ |
| Maven | Dùng sẵn `mvnw` (không cần cài) |
| Docker Desktop | Để chạy DB (hoặc cài DB trực tiếp) |
| IDE | IntelliJ IDEA / VS Code (Extension Pack for Java) |
| Git | Bất kỳ |

## 2. Clone & cấu hình
```bash
git clone https://github.com/anphan991/LT_Web.git
cd LT_Web
git checkout developing
cp .env.example .env        # Windows: copy .env.example .env
```
Mở `.env` và điền giá trị. `application.yml` đã import file `.env` ở thư mục gốc nếu có. Đặt `APP_BASE_URL=http://localhost:8080` khi dùng cổng mặc định. Có thể dùng `src/main/resources/application-local.yml` (đã được `.gitignore` bỏ qua) cho cấu hình riêng khác.

## 3. Chạy database
Chọn **một** trong ba DB, trùng với `SPRING_PROFILES_ACTIVE`:
```bash
docker compose -f docker/docker-compose.yml up -d postgres    # hoặc mysql / sqlserver
```
| Profile | Cổng | DB | User / Pass mặc định |
|---|---|---|---|
| `postgres` | 5432 | hotel_chain_db | postgres / postgres |
| `mysql` | 3306 | hotel_chain_db | root / root |
| `sqlserver` | 1433 | hotel_chain_db (tạo tay) | sa / YourStrong@Passw0rd |

Nếu PostgreSQL đã có dữ liệu từ trước khi thêm seed FO04, danh mục dịch vụ có thể còn trống. Để thêm **dịch vụ demo** cho ba chi nhánh mẫu (chạy lại không tạo trùng):

```powershell
docker cp database/demo/seed_front_office_services_postgres.sql hotelchain-postgres:/tmp/seed_front_office_services_postgres.sql
docker exec hotelchain-postgres psql -v ON_ERROR_STOP=1 -U postgres -d hotel_chain_db -f /tmp/seed_front_office_services_postgres.sql
```

Để có sẵn một đơn `CONFIRMED` cho màn hình check-in trên PostgreSQL cũ (chỉ thêm nếu phòng 201 còn sạch và trống):

```powershell
docker cp database/demo/seed_front_office_checkin_postgres.sql hotelchain-postgres:/tmp/seed_front_office_checkin_postgres.sql
docker exec hotelchain-postgres psql -v ON_ERROR_STOP=1 -U postgres -d hotel_chain_db -f /tmp/seed_front_office_checkin_postgres.sql
```

Database mới được ứng dụng tự tạo dữ liệu demo bằng `DatabaseSeeder.java`. `database/seed_data.sql` là script seed cho **MySQL**, không chạy trực tiếp trên PostgreSQL.

## 4. Chạy ứng dụng
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
# Windows: mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=postgres
```
Mở http://localhost:8080

## 5. Chạy test
```bash
./mvnw test      # dùng H2 in-memory, không cần DB thật
```

## 6. Cấu hình PayOS, Upload ảnh và CI/CD
- Hướng dẫn kích hoạt PayOS thật khi cần: xem [PAYOS_INTEGRATION_GUIDE.md](PAYOS_INTEGRATION_GUIDE.md).
- Upload ảnh (`CloudinaryStorageService`): nếu bỏ trống `CLOUDINARY_*` trong `.env`, hệ thống tự động lưu ảnh vào thư mục cục bộ `app.upload.local-dir` (mặc định `uploads/`) và phục vụ tại `/uploads/**`.
- Hướng dẫn CI/CD và bảo vệ nhánh: xem [CI_CD_SETUP.md](CI_CD_SETUP.md).
