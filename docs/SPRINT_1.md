# 🚀 Kế Hoạch Sprint 1: Nền Tảng Cơ Sở, Xác Thực & Khám Phá Phòng
### Dự án: Website Quản Lý Chuỗi Khách Sạn UTEHotel
- **Thời gian thực hiện:** Tuần 1 & Tuần 2 (14 ngày).
- **Mục tiêu Sprint (Sprint Goal):**
  - Khởi tạo thành công cơ sở dữ liệu (21 bảng) và 20 JPA Entities kế thừa `BaseEntity`.
  - Hoàn thiện hệ thống bảo mật Spring Security 6 + JWT (Đăng ký, Đăng nhập, Duy trì phiên qua Cookie HttpOnly và phân quyền vai trò).
  - Khách vãng lai (`Guest`) và Người dùng (`User`) tìm kiếm và xem được phòng trống thực tế theo khoảng ngày trên giao diện.
  - Lễ tân có khung giao diện Desktop, xem được danh sách đơn và tạo được đơn đặt phòng tại quầy (Walk-in).
  - Quản lý chi nhánh (`Manager`) cấu hình được danh mục phòng và bảng giá mùa vụ.
- **Tiêu chuẩn hoàn thành (Definition of Done - DoD):**
  - 100% code được compile không lỗi, không warning nghiêm trọng.
  - Cơ sở dữ liệu nạp `seed_data.sql` chạy mượt mà.
  - Đăng nhập đúng tài khoản sẽ được chuyển hướng chính xác theo vai trò (`/admin/**`, `/manager/**`, `/reception/**`, `/customer/**`).

---

## 1. Phân Công Chi Tiết & Hướng Dẫn Từng Người

---

### 👤 THÀNH VIÊN A (Tech Lead / Core Backend & Security)

#### 🎯 Mục tiêu công việc trong Sprint 1:
Thiết lập toàn bộ khung kiến trúc dữ liệu và bảo mật làm nền móng cho 3 bạn còn lại code tính năng.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task A1.1: Cấu hình Multi-DB & Tạo 20 JPA Entities (Ngày 1 – Ngày 3)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/entity/`
- **Các bước thực hiện:**
  1. Mở [database/schema.sql](file:///D:/UTE/WEPR/final_project/Hotel_Management/database/schema.sql) và [docs/ERD.md](file:///D:/UTE/WEPR/final_project/Hotel_Management/docs/ERD.md) làm chuẩn đối chiếu.
  2. Tạo `BaseEntity.java` trong package `entity/base/` với các trường:
     ```java
     @MappedSuperclass
     @EntityListeners(AuditingEntityListener.class)
     public abstract class BaseEntity {
         @Id
         @GeneratedValue(strategy = GenerationType.IDENTITY)
         private Long id;
         @CreatedDate
         @Column(name = "created_at", updatable = false)
         private LocalDateTime createdAt;
         @LastModifiedDate
         @Column(name = "updated_at")
         private LocalDateTime updatedAt;
     }
     ```
  3. Tạo đầy đủ các Enums trong package `entity/enums/`: `Role`, `RoomStatus`, `CleaningStatus`, `BookingStatus`, `InvoiceStatus`, `PaymentMethod`, `PaymentStatus`, `TransactionType`, `VipRank`, `ReviewStatus`, `LoyaltyTransactionType`.
  4. Tạo 20 `@Entity` classes:
     - `HotelBranch`, `Account`, `Customer`, `Amenity`, `RoomType`, `Room`, `RoomImage`, `PriceList`, `ServiceCategory`, `HotelService`, `Booking`, `BookingDetail`, `ServiceUsage`, `Invoice`, `Payment`, `MembershipTierPolicy`, `LoyaltyTransaction`, `Review`, `Wishlist`, `NewsletterSubscriber`.
     - Chú ý quan hệ bảng nối thuần: `@ManyToMany` giữa `RoomType` và `Amenity` thông qua bảng `room_type_amenities` (tổng 21 bảng RDBMS).
  5. Chạy lệnh Maven kiểm tra ánh xạ JPA không bị lỗi khởi động:
     ```bash
     ./mvnw clean compile
     ```

##### Task A1.2: Spring Security 6 + JWT + HttpOnly Cookie (Ngày 4 – Ngày 7)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/security/`, `config/`
- **Các bước thực hiện:**
  1. Viết `JwtTokenProvider.java`: Hàm tạo access token từ `username` + `roles`, hàm validate token, hàm giải mã username từ token.
  2. Viết `JwtAuthenticationFilter.java`:
     - Đọc token từ Header `Authorization: Bearer <token>` (cho REST API).
     - Nếu không có ở header, đọc từ Cookie có tên `ACCESS_TOKEN` (cho trang Thymeleaf).
     - Nạp `UserDetails` vào `SecurityContextHolder`.
  3. Viết `CustomUserDetailsService.java` truy vấn từ `AccountRepository`.
  4. Cấu hình `SecurityConfig.java`:
     - Phân quyền URL theo Role: `/admin/**` có role `ADMIN`; `/manager/**` có role `MANAGER`; `/reception/**` có role `RECEPTIONIST`; `/customer/**` có role `CUSTOMER`.
     - Cấu hình trang login custom `/login`, trang đăng ký `/register`.

##### Task A1.3: Layout Thymeleaf Chung & Màn hình Auth (Ngày 8 – Ngày 11)
- **Thư mục làm việc:** `src/main/resources/templates/layout/`, `auth/`
- **Các bước thực hiện:**
  1. Tạo `layout/main.html` sử dụng Thymeleaf Layout Dialect:
     - Nhúng Bootstrap 5 CSS, Bootstrap Icons, Font Inter.
     - Nhúng fragment `fragments/header.html` (Navbar hiển thị nút Đăng nhập nếu là Guest; hiển thị Avatar, Tên, Dropdown Menu "Đơn đặt của tôi", "Đăng xuất" nếu đã đăng nhập).
     - Nhúng fragment `fragments/footer.html`.
  2. Viết view `auth/login.html` (`AUTH02`): Form đăng nhập đẹp mắt, có checkbox "Ghi nhớ đăng nhập", hiển thị thông báo lỗi bằng tiếng Việt nếu sai pass.
  3. Viết view `auth/register.html` (`AUTH01`): Form đăng ký tài khoản khách hàng, kiểm tra mật khẩu xác nhận qua JavaScript client.
  4. Viết `AuthController.java` xử lý submit form, mã hóa mật khẩu bằng `BCryptPasswordEncoder`, lưu vào `accounts` và tạo tương ứng 1 bản ghi trong `customers`.

---

### 👤 THÀNH VIÊN B (Customer Experience, Public Portal & Room Search)

#### 🎯 Mục tiêu công việc trong Sprint 1:
Xây dựng toàn bộ bộ mặt công khai của hệ thống: Khách vào trang chủ xem được khách sạn, tìm kiếm và lọc được phòng trống theo ngày.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task B1.1: Trang Chủ Chuỗi Khách Sạn & Chi Nhánh (Ngày 2 – Ngày 5)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/controller/web/pub/`, `templates/public/`
- **Các bước thực hiện:**
  1. Viết `HomeController.java` đón đường dẫn `/` và `/home`.
  2. Thiết kế view `templates/public/index.html` (`PUB01`):
     - **Hero Banner:** Slider hình ảnh chuỗi khách sạn sang trọng, câu slogan thương hiệu UTEHotel.
     - **Thanh Search Bar Nổi (Booking Widget):** Cho phép chọn Chi nhánh (Dropdown lấy từ DB), Ngày nhận phòng (`checkIn`), Ngày trả phòng (`checkOut`), Số khách.
     - **Danh sách chi nhánh nổi bật:** Hiển thị thẻ Card các chi nhánh (Hồ Chí Minh, Đà Nẵng, Nha Trang...) gồm ảnh mặt tiền, hạng sao, địa chỉ.
  3. Viết view `templates/public/branches/detail.html` (`PUB04`): Trang giới thiệu từng chi nhánh cụ thể, số hotline, danh sách các loại phòng tại chi nhánh đó.

##### Task B1.2: Thuật Toán Tìm Kiếm & Lọc Phòng Trống Theo Ngày (Ngày 6 – Ngày 9)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/service/`, `repository/`
- **Các bước thực hiện:**
  1. Trong `RoomRepository.java`, viết câu query JPQL / Native SQL loại trừ các phòng đã bận:
     ```sql
     -- Một phòng được coi là bận nếu có đơn đặt thuộc trạng thái ('CONFIRMED', 'CHECKED_IN')
     -- và có khoảng thời gian giao nhau với [checkIn, checkOut] của khách:
     SELECT r.id FROM rooms r
     JOIN booking_details bd ON r.id = bd.room_id
     JOIN bookings b ON bd.booking_id = b.id
     WHERE r.branch_id = :branchId
       AND b.status IN ('CONFIRMED', 'CHECKED_IN')
       AND NOT (b.check_out_date <= :checkIn OR b.check_in_date >= :checkOut)
     ```
  2. Viết `RoomSearchService.java`: Nhận tham số tìm kiếm, lấy tổng số phòng của từng hạng phòng trừ đi số phòng đã bận. Nếu hiệu số > 0, đưa hạng phòng đó vào danh sách hiển thị kèm `availableCount`.
  3. Viết view `templates/public/rooms/list.html` (`PUB02`):
     - Hiển thị danh sách kết quả phòng trống.
     - Thanh bộ lọc bên trái (Sidebar Filter): Lọc theo khoảng giá (Slider/Radio), số giường, diện tích, tiện nghi (Wifi, Hồ bơi, Bồn tắm).
     - Nút "Đặt ngay" dẫn sang luồng đặt phòng.

##### Task B1.3: Chi Tiết Hạng Phòng & Tiện Nghi (Ngày 10 – Ngày 13)
- **Thư mục làm việc:** `templates/public/rooms/detail.html` (`PUB03`)
- **Các bước thực hiện:**
  1. Hiển thị Slider bộ sưu tập ảnh phòng chất lượng cao.
  2. Hiển thị thông số chi tiết: Sức chứa tối đa, diện tích m², loại giường.
  3. Hiển thị danh sách tiện nghi phòng có biểu tượng icon Bootstrap/FontAwesome tương ứng.
  4. Hiển thị khung tóm tắt đặt phòng nổi bên phải (Sticky Sidebar): Chọn ngày và tự động tính tổng tiền tạm tính = `Số đêm` × `Đơn giá`.

---

### 👤 THÀNH VIÊN C (Front Office / Lễ Tân Desktop & Quản Lý Đơn)

#### 🎯 Mục tiêu công việc trong Sprint 1:
Tạo dựng không gian làm việc chuyên nghiệp trên máy tính cho Lễ tân, tiếp nhận đơn đặt phòng và xử lý khách vãng lai (Walk-in).

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task C1.1: Thiết Kế Layout Chuyên Biệt Cho Lễ Tân Máy Tính (Ngày 3 – Ngày 6)
- **Thư mục làm việc:** `src/main/resources/templates/layout/reception.html`
- **Các bước thực hiện:**
  1. Tạo Layout riêng cho Lễ tân tối ưu cho màn hình máy tính để bàn (Desktop Web):
     - Thanh điều hướng trên (Top Bar): Tên Lễ tân đang trực, Tên chi nhánh hiện tại, Đồng hồ thời gian thực, nút chuyển ca.
     - Thanh menu bên trái (Sidebar): Phím tắt đến các chức năng: *Sơ đồ phòng (`FO01`), Đặt phòng tại quầy (`FO02`), Danh sách đơn (`FO06`), Check-in, Check-out*.
  2. Tạo CSS riêng `reception.css`: Phông chữ sắc nét, độ tương phản cao, hỗ trợ bảng dữ liệu lớn.

##### Task C1.2: Màn Hình Quản Lý Đơn Đặt Phòng Tại Chi Nhánh (Ngày 7 – Ngày 10)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/controller/web/reception/`, `templates/reception/`
- **Các bước thực hiện:**
  1. Viết `ReceptionBookingController.java` đón route `/reception/bookings`.
  2. Viết view `templates/reception/bookings.html` (`FO06`):
     - Bảng danh sách đơn đặt phòng tại chi nhánh có phân trang: Mã đơn (`booking_code`), Tên khách, SĐT, Hạng phòng, Ngày nhận/trả, Tiền cọc, Trạng thái (Huy hiệu màu: Vàng=`PENDING`, Xanh lá=`CONFIRMED`, Xanh dương=`CHECKED_IN`, Đỏ=`CANCELLED`).
     - Thanh lọc đơn nhanh: Lọc theo ngày đến hôm nay, lọc theo trạng thái đơn, ô tìm kiếm nhanh theo Họ tên/SĐT khách.
     - Nút thao tác: "Xem chi tiết", "Tiến hành Check-in" (chuẩn bị cho Sprint 2).

##### Task C1.3: Nghiệp Vụ Đặt Phòng Trực Tiếp Tại Quầy Walk-in (Ngày 11 – Ngày 14)
- **Thư mục làm việc:** `templates/reception/walk-in.html` (`FO02`)
- **Các bước thực hiện:**
  1. Thiết kế Form đặt phòng trực tiếp tại quầy nhanh gọn:
     - Chọn ngày nhận/trả phòng $\rightarrow$ Hệ thống tự load danh sách các phòng vật lý đang `AVAILABLE`.
     - Nhập thông tin khách: Họ tên, Số CCCD/Hộ chiếu, SĐT, Email (tùy chọn).
     - Nhập số tiền cọc mặt tiền thu tại chỗ, chọn phương thức `CASH` hoặc `BANK_TRANSFER`.
  2. Xử lý Backend `WalkInController.java`:
     - Tự động tạo bản ghi `Customer` (với `account_id = null` cho khách vãng lai).
     - Tạo bản ghi `Booking` với `booking_channel = 'DIRECT'`, `created_by_staff_id = Lễ tân đang login`.
     - Chuyển trạng thái phòng sang `RESERVED` hoặc gán nhận phòng ngay.

---

### 👤 THÀNH VIÊN D (Branch Management & Chatbot Research)

#### 🎯 Mục tiêu công việc trong Sprint 1:
Giúp Quản lý chi nhánh cấu hình xong dữ liệu kinh doanh (Phòng, Giá, Dịch vụ) và nghiên cứu chuẩn bị tích hợp AI Chatbot.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task D1.1: Quản Lý Danh Mục Phòng & Hạng Phòng Chi Nhánh (Ngày 2 – Ngày 6)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/controller/web/manager/`, `templates/manager/`
- **Các bước thực hiện:**
  1. Viết `ManagerRoomController.java` quản lý danh mục tại `/manager/rooms`.
  2. Viết view `templates/manager/room-types.html` (`MGR02`):
     - Hiển thị bảng danh sách các loại phòng của chi nhánh: Mã loại phòng, Tên, Sức chứa, Số giường, Giá gốc, Diện tích.
     - Modal Thêm mới / Sửa hạng phòng: Form nhập liệu đầy đủ, danh sách checkbox tiện nghi phòng (`Amenity`) để gắn tiện nghi.
  3. Viết view quản lý phòng vật lý cụ thể (`Room`):
     - Thêm mới phòng: Số phòng (vd: `P101`, `P205`), Vị trí tầng, Loại phòng trực thuộc.
     - Bắt lỗi ràng buộc: Số phòng không được trùng lặp trong cùng một chi nhánh.

##### Task D1.2: Thiết Lập Bảng Giá Mùa Vụ / Lễ Tết (Ngày 7 – Ngày 10)
- **Thư mục làm việc:** `templates/manager/pricing.html` (`MGR03`)
- **Các bước thực hiện:**
  1. Viết `PriceListController.java` và `PriceListService.java`.
  2. Tạo giao diện thiết lập bảng giá theo thời điểm:
     - Chọn loại phòng áp dụng.
     - Đặt tên đợt giá (vd: *Cao điểm Mùa Hè 2026*, *Dịp Tết Dương Lịch 2027*).
     - Chọn `startDate` và `endDate`.
     - Nhập mức giá áp dụng (VNĐ/đêm).
  3. Viết validator kiểm tra ngày kết thúc phải sau ngày bắt đầu, không được thiết lập giá âm.
  4. Cung cấp API/Service `calculateEffectivePrice(roomTypeId, targetDate)` để Bạn B gọi khi tính giá phòng.

##### Task D1.3: Nghiên Cứu & Tạo Prototype Chatbot AI (Ngày 11 – Ngày 14)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/chatbot/`
- **Các bước thực hiện:**
  1. Truy cập [Google AI Studio](https://aistudio.google.com/) tạo API Key cho **Gemini 2.5 Flash** (`gemini-2.5-flash`).
  2. Cấu hình `application.yml`:
     ```yaml
     gemini:
       api-key: ${GEMINI_API_KEY:}
       api-url: ${GEMINI_API_URL:https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent}
     ```
  3. Viết `GeminiClient.java` gửi câu hỏi lên Gemini API và nhận câu trả lời dạng JSON (kèm cơ chế fallback nội bộ khi không có API key).
  4. Viết một endpoint test `/api/chatbot/test` để kiểm tra kết nối AI thành công.

---

## 2. Điểm Bàn Giao & Phối Hợp Giữa Các Thành Viên (Handover Points)

| Thời điểm | Người bàn giao | Người tiếp nhận | Nội dung bàn giao (Handover Artifact) |
|---|:---:|:---:|---|
| **Cuối Ngày 3** | **Bạn A** | **B, C, D** | Bộ 20 JPA Entities hoàn chỉnh + `DatabaseSeeder.java` (và `database/schema.sql` 21 bảng). Lúc này B, C, D đã có thể viết Repository và Service. |
| **Cuối Ngày 7** | **Bạn A** | **B, C, D** | Hệ thống Login/Security hoạt động với các tài khoản demo từ `DatabaseSeeder` (`admin`, `manager_hn`, `reception_hn`, `housekeeper_hn`, `manager_dn`, `reception_dn`, `customer1` — mật khẩu `123456`). |
| **Cuối Ngày 10** | **Bạn D** | **Bạn B** | Service tính giá mùa vụ `PriceListService`. Bạn B tích hợp vào trang tìm kiếm phòng để hiển thị giá chính xác. |
| **Cuối Ngày 10** | **Bạn B** | **Bạn C** | Dữ liệu đơn đặt phòng `Booking`. Bạn C có dữ liệu mẫu để hiển thị lên bảng quản lý đơn của Lễ tân. |

---

## 3. Kịch Bản Nghiệm Thu Cuối Sprint 1 (Sprint 1 Review / Demo Checklist)

Cả nhóm họp online/offline vào **Ngày 14**, cùng thực hiện kịch bản kiểm thử sau:

- [ ] **Test 1 (Bạn A demo):** Mở trình duyệt ẩn danh, đăng ký tài khoản mới hoặc đăng nhập `customer1` / `123456` $\rightarrow$ Đăng nhập thành công $\rightarrow$ Header hiển thị tên khách hàng $\rightarrow$ Đăng xuất.
- [ ] **Test 2 (Bạn A demo):** Đăng nhập bằng tài khoản Quản lý `manager_dn` / `123456` $\rightarrow$ Truy cập được vào `/manager/rooms` $\rightarrow$ Cố tình gõ link `/admin/branches` bị chặn báo lỗi `403 Forbidden`.
- [ ] **Test 3 (Bạn B demo):** Vào Trang chủ với tư cách khách vãng lai $\rightarrow$ Chọn chi nhánh *Đà Nẵng*, chọn ngày từ *20/12/2026* đến *22/12/2026* $\rightarrow$ Bấm "Tìm kiếm" $\rightarrow$ Hiển thị danh sách các phòng còn trống thực tế kèm giá tiền và ảnh đại diện. Bấm "Xem chi tiết" xem được danh sách tiện nghi phòng.
- [ ] **Test 4 (Bạn D demo):** Đăng nhập quyền Manager, thêm 1 mức giá mùa vụ mới cho phòng *Deluxe* trong khoảng ngày *20/12 - 22/12*. Bạn B tìm kiếm lại thấy giá phòng đã tự động cập nhật theo giá mới này.
- [ ] **Test 5 (Bạn C demo):** Đăng nhập tài khoản Lễ tân trên giao diện Desktop $\rightarrow$ Xem danh sách đơn phòng hiện tại $\rightarrow$ Thao tác tạo 1 đơn đặt phòng tại quầy Walk-in cho khách vãng lai và lưu thành công vào Database.
- [ ] **Test 6 (Bạn D demo):** Chạy thử endpoint test `/api/chatbot/test`, Gemini API trả về phản hồi chào mừng của UTEHotel AI.
