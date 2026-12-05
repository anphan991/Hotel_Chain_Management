# UI Specification - Website Quản Lý Chuỗi Khách Sạn UTEHotel (Spring Boot + Thymeleaf + Bootstrap 5)

Tài liệu đặc tả giao diện người dùng (**41 màn hình/khối giao diện**) cho hệ thống quản lý chuỗi khách sạn **UTEHotel**. Các mã màn hình được đặt theo **nhóm chức năng** bằng các **tiền tố viết tắt tiếng Anh (English Abbreviations)** kết hợp số thứ tự, phục vụ truy vết chính xác đến `REQUIREMENTS.md`, `USE_CASES.md`, `UC_SPECIFICATIONS.md` và `ENTITY.md`.

---

## 1. Phân tích Yêu cầu Chức năng

Dựa trên tài liệu yêu cầu nghiệp vụ (`REQUIREMENTS.md`) và danh sách Use Case (`USE_CASES.md`), hệ thống được phân chia thành 8 nhóm chức năng chính cùng các màn hình giao diện tương ứng:

| Nhóm chức năng | Yêu cầu chức năng cụ thể | Actor chính | Nguồn đối chiếu |
|---|---|---|---|
| **Xác thực & Tài khoản (`AUTH`)** | Đăng ký, đăng nhập, đăng xuất, quên/đặt lại mật khẩu (OTP), xem và cập nhật hồ sơ cá nhân, đổi mật khẩu bảo mật | Mọi Actor (Guest, Customer, Receptionist, Housekeeper, Manager, Admin) | UC01, UC02, UC03, UC04, UC11, UC12 · REQ-001–004, 012, 013 |
| **Khám phá & Tra cứu (`PUB`)** | Trang chủ chuỗi, tìm kiếm và lọc phòng trống theo chi nhánh/ngày/giá, xem chi tiết hạng phòng & tiện nghi, xem đánh giá, đăng ký nhận tin khuyến mãi, hỏi trợ lý ảo Chatbot AI | Khách vãng lai (Guest), Khách hàng (Customer) | UC05, UC06, UC07, UC08, UC35 · REQ-005–009, 043, 044 |
| **Đặt phòng & Thanh toán (`BK`)** | Chọn hạng phòng & dịch vụ bổ sung, quy đổi điểm VIP, thanh toán cọc 50% qua PayOS (VietQR, giữ chỗ 15 phút), xác nhận đơn & hóa đơn QR/PDF, tra cứu đơn công khai bằng mã | Khách vãng lai (Guest), Khách hàng (Customer) | UC09, UC10, UC13 · REQ-010, 011, 014, 017 |
| **Cổng Khách hàng (`CUST`)** | Lịch sử đơn đặt phòng cá nhân, chi tiết đơn đặt & yêu cầu hủy phòng (quy tắc 48h), danh sách phòng yêu thích (Wishlist), gửi đánh giá & nhận xét sau lưu trú, theo dõi điểm & hạng VIP | Khách hàng thành viên (Customer) | UC11, UC13, UC14, UC15, UC16 · REQ-012, 014–019 |
| **Vận hành Lễ tân & Buồng phòng (`FO`)** | Sơ đồ phòng trực quan Realtime Room Grid (WebSocket), đặt phòng tại quầy (Walk-in), check-in nhận phòng, ghi nhận dịch vụ phát sinh, check-out & quyết toán in hóa đơn, quản lý đơn chi nhánh, bảng điều khiển buồng phòng | Quản lý chi nhánh (Manager), Lễ tân (`ROLE_RECEPTIONIST`), Buồng phòng (`ROLE_HOUSEKEEPER`) | UC17, UC32, UC33, UC34 · REQ-020, 037, 042 |
| **Quản lý Chi nhánh (`MGR`)** | Dashboard tổng quan chi nhánh, quản lý danh mục phòng & hạng phòng, thiết lập bảng giá mùa vụ, quản lý dịch vụ chi nhánh, quản lý nhân viên chi nhánh, báo cáo doanh thu & công suất, ghi đè chính sách VIP chi nhánh | Quản lý chi nhánh (`ROLE_MANAGER`) | UC18, UC19, UC20, UC21, UC22, UC26 · REQ-021–027, 031 |
| **Quản trị Toàn chuỗi (`ADM`)** | Dashboard toàn chuỗi, quản lý danh mục chi nhánh khách sạn, quản lý toàn bộ tài khoản & phân quyền hệ thống, cấu hình chính sách VIP & danh mục dùng chung, báo cáo tài chính & so sánh chi nhánh, kiểm duyệt đánh giá | Quản trị viên (`ROLE_ADMIN`) | UC23, UC24, UC25, UC26, UC27, UC28, UC29 · REQ-028–034 |
| **Hệ thống & Điều hướng (`SYS`)** | Trang lỗi thân thiện (401, 403, 404, 500), thông báo đẩy Realtime qua Toast/Badge WebSocket | Mọi Actor | REQ-035, 036, 037, 040 |

---

## 2. Phân loại và Liệt kê Màn hình

Các màn hình được phân loại theo **5 dạng màn hình chuẩn kỹ nghệ phần mềm**:
1. **Tra cứu & Danh sách (Search & Listing):** Xem danh sách, bộ lọc đa tiêu chí, phân trang, hiển thị dạng lưới hoặc bảng.
2. **Nhập liệu & Lưu trữ (Data Entry & Forms):** Form thêm mới, biểu mẫu chỉnh sửa thông tin, tải lên hình ảnh.
3. **Xử lý giao dịch (Transaction Processing):** Thanh toán, thực hiện thủ tục nhận/trả phòng, đổi trạng thái đơn hàng.
4. **Kết quả & Thông báo (Results & Notifications):** Màn hình cảm ơn đặt hàng, hóa đơn in ấn, báo cáo thống kê.
5. **Hệ thống / Điều hướng (System & Navigation):** Trang điều hướng phân quyền, trang lỗi hệ thống, thanh điều hướng toàn cục.

---

### 2.1 Nhóm Xác thực & Tài khoản (Prefix `AUTH` - Authentication & Account)

| Mã màn hình | Tên màn hình | Loại màn hình | Actor sử dụng | Mô tả chức năng ngắn gọn | Nguồn truy vết |
|---|---|---|---|---|---|
| `AUTH01` | Đăng ký tài khoản (`/register`) | Nhập liệu & Lưu trữ | Khách vãng lai | Form đăng ký thành viên: họ tên, email, SĐT, mật khẩu, xác nhận mật khẩu; gửi email xác nhận (`/confirm-account`) | UC01, UC31 · REQ-001 |
| `AUTH02` | Đăng nhập hệ thống (`/login`) | Nhập liệu & Lưu trữ | Mọi Actor | Form đăng nhập bằng Email/Username + Mật khẩu; lưu phiên qua HttpOnly Cookie `ACCESS_TOKEN`; chuyển hướng theo vai trò (`ROLE_CUSTOMER`, `ROLE_RECEPTIONIST`, `ROLE_HOUSEKEEPER`, `ROLE_MANAGER`, `ROLE_ADMIN`) | UC02 · REQ-002 |
| `AUTH03` | Quên & Đặt lại mật khẩu (`/forgot-password`, `/reset-password`) | Nhập liệu & Lưu trữ | Mọi Actor | Nhập email nhận mã OTP đặt lại mật khẩu; form thiết lập lại mật khẩu mới bảo mật | UC04, UC31 · REQ-004 |
| `AUTH04` | Hồ sơ cá nhân & Đổi mật khẩu (`/profile`, `/customer/profile`, `/change-password`) | Nhập liệu & Lưu trữ | Người dùng đã đăng nhập | Xem và cập nhật thông tin cá nhân, CCCD/Passport, ảnh đại diện (Cloudinary / `/uploads/**`), xem điểm VIP và đổi mật khẩu hiện tại | UC11, UC12, UC30 · REQ-012, REQ-013, REQ-017 |

---

### 2.2 Nhóm Khám phá & Tra cứu công khai (Prefix `PUB` - Public Browsing & Search)

| Mã màn hình | Tên màn hình | Loại màn hình | Actor sử dụng | Mô tả chức năng ngắn gọn | Nguồn truy vết |
|---|---|---|---|---|---|
| `PUB01` | Trang chủ chuỗi khách sạn (`/`) | Tra cứu & Danh sách | Khách vãng lai, Khách hàng | Banner quảng bá, thanh tìm kiếm nhanh (chi nhánh, ngày đến/đi, số khách), giới thiệu các chi nhánh nổi bật, chuyển đổi VI/EN | UC05, UC06 · REQ-005, REQ-006, REQ-009 |
| `PUB02` | Tra cứu & Lọc phòng trống (`/rooms`) | Tra cứu & Danh sách | Khách vãng lai, Khách hàng | Danh sách hạng phòng trống có phân trang; bộ lọc đa tiêu chí (khoảng giá, số giường, diện tích, tiện nghi); xem giá động theo mùa vụ | UC05 · REQ-005, REQ-007 |
| `PUB03` | Chi tiết hạng phòng (`/rooms/{id}`) | Tra cứu & Danh sách | Khách vãng lai, Khách hàng | Bộ sưu tập ảnh slider (Cloudinary), thông số phòng, danh sách tiện nghi có icon, mô tả chi tiết, giá động theo mùa vụ | UC07 · REQ-007, UC30 |
| `PUB04` | Giới thiệu chi nhánh (`/branches`, `/branches/{id}`) | Tra cứu & Danh sách | Khách vãng lai, Khách hàng | Thông tin mặt tiền khách sạn, xếp hạng sao, địa chỉ, số hotline, danh sách các loại phòng tại chi nhánh | UC06 · REQ-006 |
| `PUB05` | Đánh giá & Nhận xét phòng (`#reviews`) | Tra cứu & Danh sách | Khách vãng lai, Khách hàng | Khối nhúng trong `PUB03`: điểm trung bình sao, tỷ lệ xếp hạng, danh sách nhận xét đã kiểm duyệt kèm ảnh thực tế | UC08 · REQ-008 |
| `PUB06` | Đăng ký nhận tin khuyến mãi (`#newsletter`)| Nhập liệu & Lưu trữ | Khách vãng lai, Khách hàng | Form mini ở Footer (`POST /api/public/newsletter/subscribe`): nhập email nhận ưu đãi | UC06 · REQ-044 |
| `PUB07` | Trợ lý ảo Chatbot AI (`#chatbot-widget`) | Xử lý giao dịch | Khách vãng lai, Khách hàng | Widget chat nổi ở góc màn hình gọi `POST /api/chatbot/chat` (Gemini 2.5 Flash + Guardrail), giải đáp chính sách & gợi ý hạng phòng | UC35 · REQ-043 |

---

### 2.3 Nhóm Đặt phòng & Thanh toán (Prefix `BK` - Booking & Payment Flow)

| Mã màn hình | Tên màn hình | Loại màn hình | Actor sử dụng | Mô tả chức năng ngắn gọn | Nguồn truy vết |
|---|---|---|---|---|---|
| `BK01` | Điền thông tin đặt phòng (`/booking/checkout`) | Nhập liệu & Lưu trữ | Khách hàng, Khách vãng lai | Tóm tắt lịch lưu trú, chọn số lượng phòng, dịch vụ bổ sung, quy đổi điểm VIP, nhập thông tin người ở; hiển thị tạm tính cọc 50% | UC09 · REQ-010, REQ-017 |
| `BK02` | Cổng thanh toán tiền cọc (`/booking/payment`) | Xử lý giao dịch | Khách hàng, Khách vãng lai | Thanh toán cọc 50% qua **PayOS (VietQR)**; đồng hồ đếm ngược giữ phòng **15 phút**; hiển thị mã QR & tự động cập nhật trạng thái khi webhook trả về | UC10 · REQ-011 |
| `BK03` | Xác nhận đặt phòng thành công (`/booking/success`) | Kết quả & Thông báo | Khách hàng, Khách vãng lai | Hiển thị Mã đặt phòng duy nhất (`booking_code`), số tiền đã cọc, mã QR tra cứu; nút tải file PDF phiếu đặt/hóa đơn | UC09, UC10 · REQ-010, REQ-011 |
| `BK04` | Tra cứu đơn đặt phòng công khai (`/lookup`, `/booking/lookup`) | Tra cứu & Danh sách | Khách vãng lai, Khách hàng | Tra cứu tình trạng đơn, xem mã QR (`/lookup/qr`) và tải hóa đơn PDF (`/lookup/invoice`) qua `Mã đặt phòng` + `SĐT/Email` | UC13 · REQ-014 |

---

### 2.4 Nhóm Cổng Khách hàng (Prefix `CUST` - Customer Portal)

| Mã màn hình | Tên màn hình | Loại màn hình | Actor sử dụng | Mô tả chức năng ngắn gọn | Nguồn truy vết |
|---|---|---|---|---|---|
| `CUST01` | Lịch sử đặt phòng của tôi (`/customer/bookings`, `/booking/my-bookings`) | Tra cứu & Danh sách | Khách hàng thành viên | Danh sách các đơn đặt phòng (Sắp tới, Đang ở, Đã hoàn tất, Đã hủy); huy hiệu thứ hạng VIP (`STANDARD`/`SILVER`/`GOLD`/`PLATINUM`) | UC13 · REQ-014, REQ-017 |
| `CUST02` | Chi tiết đơn & Yêu cầu hủy (`/customer/bookings/{id}`) | Xử lý giao dịch | Khách hàng thành viên | Xem toàn bộ chi tiết lưu trú, tải hóa đơn PDF (`/customer/bookings/{id}/invoice`); yêu cầu hủy phòng (quy định hủy trước 48h hoàn cọc) | UC13, UC14 · REQ-014, REQ-015 |
| `CUST03` | Danh sách phòng yêu thích (`/customer/wishlist`) | Tra cứu & Danh sách | Khách hàng thành viên | Bộ sưu tập các hạng phòng đã lưu (Wishlist); thao tác xóa khỏi wishlist hoặc bấm "Đặt ngay" | UC16 · REQ-018 |
| `CUST04` | Viết đánh giá sau lưu trú (`/customer/bookings/{id}/review`)| Nhập liệu & Lưu trữ | Khách hàng thành viên | Form đánh giá sau khi `CHECKED_OUT`: chấm 1-5 sao, viết nhận xét chi tiết, tải lên ảnh trải nghiệm thực tế | UC15, UC30 · REQ-016 |

---

### 2.5 Nhóm Vận hành Lễ tân & Buồng phòng (Prefix `FO` - Front Office Operations)

| Mã màn hình | Tên màn hình | Loại màn hình | Actor sử dụng | Mô tả chức năng ngắn gọn | Nguồn truy vết |
|---|---|---|---|---|---|
| `FO01` | Sơ đồ phòng trực quan Realtime (`/reception/room-grid`) | Tra cứu & Danh sách | Quản lý chi nhánh, Lễ tân | Lưới sơ đồ phòng theo tầng hiển thị màu sắc trạng thái realtime (Xanh=Trống, Đỏ=Đang ở, Vàng=Đã đặt, Lam=Đang dọn, Xám=Bảo trì) qua WebSocket `/topic/branch/{branchId}/rooms` | UC17 · REQ-020, REQ-037 |
| `FO02` | Đặt phòng trực tiếp tại quầy (`/reception/walk-in`) | Nhập liệu & Lưu trữ | Lễ tân, Quản lý | Tạo phiếu đặt phòng kênh `DIRECT` cho khách vãng lai đến trực tiếp: chọn phòng trống ngay, nhập thông tin khách, thu tiền cọc tại quầy | UC32 · REQ-042 |
| `FO03` | Thủ tục Check-in nhận phòng (`/reception/check-in/{bookingId}`) | Xử lý giao dịch | Lễ tân, Quản lý | Đối chiếu mã đặt phòng, kiểm tra CCCD/Hộ chiếu khách, gán phòng sạch đúng hạng | UC32 · REQ-042 |
| `FO04` | Ghi nhận dịch vụ phòng (`/reception/services/record`) | Nhập liệu & Lưu trữ | Lễ tân, Quản lý | Chọn phòng đang ở, tra cứu dịch vụ chi nhánh, nhập số lượng và lưu đơn giá tại thời điểm dùng | UC33 · REQ-042 |
| `FO05` | Check-out & Quyết toán hóa đơn (`/reception/check-out/{bookingId}`, `/reception/invoices/{bookingId}/print`) | Xử lý giao dịch | Lễ tân, Quản lý | Tổng hợp tiền phòng thực tế, dịch vụ, VAT, ưu đãi/credit và cọc; ghi nhận thu tiền, chuyển phòng sang chờ dọn và mở bản in A4 | UC34 · REQ-042 |
| `FO06` | Quản lý danh sách đơn & Dashboard lễ tân (`/reception/dashboard`, `/reception/bookings`) | Tra cứu & Danh sách | Lễ tân, Quản lý | Tổng quan ca trực và danh sách đơn đặt tại chi nhánh có lọc theo ngày nhận/trả phòng, trạng thái xử lý; thao tác check-in / check-out | UC32, UC34 · REQ-042 |
| `FO07` | Bảng điều khiển Buồng phòng (`/housekeeping/dashboard`) | Xử lý giao dịch | Buồng phòng (`ROLE_HOUSEKEEPER`), Quản lý | Danh sách các phòng đang `DIRTY`/`CLEANING` chờ vệ sinh tại chi nhánh; xác nhận "Đã dọn sạch" (`POST /housekeeping/rooms/{roomId}/clean`) đồng bộ WebSocket | UC17 · REQ-020, REQ-037 |

---

### 2.6 Nhóm Quản lý Chi nhánh (Prefix `MGR` - Branch Management)

| Mã màn hình | Tên màn hình | Loại màn hình | Actor sử dụng | Mô tả chức năng ngắn gọn | Nguồn truy vết |
|---|---|---|---|---|---|
| `MGR01` | Trang tổng quan & điều hướng chi nhánh (`/manager`) | Tra cứu & Danh sách | Quản lý chi nhánh | Cổng điều hướng vào quản lý phòng, bảng giá, dịch vụ, chính sách VIP chi nhánh và báo cáo doanh thu | UC18, UC22 · REQ-021, REQ-027 |
| `MGR02` | Quản lý phòng & Hạng phòng (`/manager/rooms`) | Nhập liệu & Lưu trữ | Quản lý chi nhánh | Danh sách và form thêm/sửa phòng vật lý, hạng phòng, số giường, sức chứa, gắn tiện nghi, tải lên bộ ảnh Cloudinary | UC18, UC30 · REQ-021, REQ-022, REQ-023 |
| `MGR03` | Thiết lập bảng giá mùa vụ (`/manager/pricing`) | Nhập liệu & Lưu trữ | Quản lý chi nhánh | Thiết lập giá linh hoạt theo thời điểm: đợt lễ Tết, mùa cao điểm du lịch, cuối tuần; bật/tắt đợt giá | UC19 · REQ-024 |
| `MGR04` | Quản lý dịch vụ chi nhánh (`/manager/services`) | Nhập liệu & Lưu trữ | Quản lý chi nhánh | Danh mục nhóm dịch vụ và bảng giá các dịch vụ tính phí tại chi nhánh (Spa, Ăn uống, Giặt là, Thuê xe); bật/tắt phục vụ | UC20 · REQ-025 |
| `MGR05` | Quản lý nhân viên chi nhánh (`/manager/staff` — *dự kiến*) | Nhập liệu & Lưu trữ | Quản lý chi nhánh | Danh sách nhân sự tại chi nhánh (Lễ tân, Buồng phòng), cấp tài khoản nội bộ, khóa/mở quyền tài khoản | UC21 · REQ-026 |
| `MGR06` | Báo cáo doanh thu & Công suất (`/manager/reports/revenue`) | Kết quả & Thông báo | Quản lý chi nhánh | Báo cáo chi tiết doanh thu phòng, doanh thu dịch vụ, tỷ lệ lấp đầy phòng theo khoảng thời gian kèm biểu đồ Chart.js | UC22 · REQ-027 |
| `MGR07` | Chính sách VIP chi nhánh (`/manager/vip-policy`) | Nhập liệu & Lưu trữ | Quản lý chi nhánh | Xem chính sách VIP chuẩn chuỗi và ghi đè ưu đãi riêng cho chi nhánh hoặc khôi phục mặc định chuỗi | UC26 · REQ-031 |

---

### 2.7 Nhóm Quản trị Toàn chuỗi (Prefix `ADM` - Chain Administration)

| Mã màn hình | Tên màn hình | Loại màn hình | Actor sử dụng | Mô tả chức năng ngắn gọn | Nguồn truy vết |
|---|---|---|---|---|---|
| `ADM01` | Dashboard toàn chuỗi (`/admin/dashboard` — *dự kiến*) | Tra cứu & Danh sách | Quản trị viên (Admin) | Thống kê KPI chuỗi khách sạn: tổng doanh thu toàn chuỗi, tổng số lượt đặt phòng, biểu đồ so sánh tăng trưởng | UC23 · REQ-028 |
| `ADM02` | Quản lý chi nhánh (`/admin/branches`, `/admin/branches/new`, `/admin/branches/{id}/edit`) | Nhập liệu & Lưu trữ | Quản trị viên (Admin) | Danh sách và form thêm mới/sửa thông tin chi nhánh: tên, mã, thành phố, hotline, ảnh đại diện (UC30), bật/tắt hoạt động | UC24, UC30 · REQ-029 |
| `ADM03` | Quản trị tài khoản & Phân quyền (`/admin/accounts`)| Nhập liệu & Lưu trữ | Quản trị viên (Admin) | Danh sách tài khoản toàn hệ thống; phân quyền vai trò (`ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_RECEPTIONIST`, `ROLE_HOUSEKEEPER`, `ROLE_CUSTOMER`); cấp mật khẩu tạm & khóa tài khoản | UC25, UC31 · REQ-030 |
| `ADM04` | Cấu hình chính sách VIP toàn chuỗi & Danh mục chung (`/admin/vip-policy`) | Nhập liệu & Lưu trữ | Quản trị viên (Admin) | Cấu hình định mức chi tiêu, hệ số điểm, % chiết khấu cho từng hạng VIP toàn chuỗi (`membership_tier_policies`) và danh mục dùng chung | UC26, UC27 · REQ-031, REQ-032 |
| `ADM05` | Báo cáo tài chính & So sánh chi nhánh (`/admin/reports` — *dự kiến*) | Kết quả & Thông báo | Quản trị viên (Admin) | Báo cáo tài chính tổng hợp toàn chuỗi; biểu đồ cột xếp hạng doanh thu và hiệu suất kinh doanh từng khách sạn chi nhánh, xuất Excel | UC29 · REQ-034 |
| `ADM06` | Kiểm duyệt đánh giá khách hàng (`/admin/reviews`) | Xử lý giao dịch | Quản trị viên (Admin) | Danh sách bài đánh giá toàn chuỗi có lọc theo trạng thái/chi nhánh/số sao; thao tác phê duyệt (`APPROVED`) hoặc ẩn (`HIDDEN`) | UC28 · REQ-033 |

---

### 2.8 Nhóm Hệ thống & Điều hướng (Prefix `SYS` - System & Navigation)

| Mã màn hình | Tên màn hình | Loại màn hình | Actor sử dụng | Mô tả chức năng ngắn gọn | Nguồn truy vết |
|---|---|---|---|---|---|
| `SYS01` | Trang báo lỗi hệ thống (`/error/403`, `/error/404`) | Hệ thống / Điều hướng | Mọi Actor | Trang thông báo lỗi 403 (Cấm truy cập), 404 (Không tìm thấy), 500 (Lỗi máy chủ); nút quay lại trang chủ | REQ-035, REQ-036 |
| `SYS02` | Khung thông báo Realtime Toast (`#toast-box`) | Kết quả & Thông báo | Nhân viên, Quản lý, Khách hàng | Popup nổi nhận thông báo tức thì qua STOMP WebSocket (`/topic/branch/{branchId}/notifications`, `/user/queue/notifications`) | REQ-019, REQ-037 |

---

## 3. Sơ đồ Luồng Màn hình (Screen Flow Diagram) - Mermaid

```mermaid
flowchart TD
    %% Public Entry Nodes
    Home([PUB01 Trang chủ chuỗi khách sạn])
    RoomList([PUB02 Tra cứu & Lọc phòng trống])
    RoomDetail([PUB03 Chi tiết hạng phòng & Tiện nghi])
    BranchDetail([PUB04 Giới thiệu chi nhánh])
    ReviewSection[/PUB05 Khối đánh giá phòng/]
    NewsletterMini[/PUB06 Form đăng ký nhận tin/]
    ChatbotWidget[/PUB07 Trợ lý ảo Chatbot AI/]
    Lookup([BK04 Tra cứu đơn đặt bằng mã])

    %% Auth Nodes
    Login([AUTH02 Đăng nhập hệ thống])
    Register([AUTH01 Đăng ký tài khoản])
    Forgot([AUTH03 Quên & Đặt lại mật khẩu])
    Profile([AUTH04 Hồ sơ cá nhân & Đổi mật khẩu])
    AuthWall{Kiểm tra Đăng nhập & Vai trò?}

    %% Booking Flow Nodes
    Checkout([BK01 Điền thông tin đặt phòng])
    PaymentGateway([BK02 Cổng thanh toán cọc])
    BookingSuccess([BK03 Xác nhận đặt phòng thành công])

    %% Customer Portal Nodes
    CustBookings([CUST01 Lịch sử đặt phòng của tôi])
    CustDetail([CUST02 Chi tiết đơn & Yêu cầu hủy])
    Wishlist([CUST03 Phòng yêu thích])
    WriteReview([CUST04 Viết đánh giá lưu trú])

    %% Front Office Operations Nodes
    RoomGrid([FO01 Sơ đồ phòng trực quan Realtime])
    WalkIn([FO02 Đặt phòng trực tiếp tại quầy])
    CheckInAction([FO03 Thủ tục Check-in nhận phòng])
    ServiceRecord([FO04 Ghi nhận dịch vụ phòng])
    CheckOutAction([FO05 Check-out & Quyết toán hóa đơn])
    BranchBookings([FO06 Quản lý đơn đặt phòng chi nhánh])
    HousekeepingDash([FO07 Bảng điều khiển Buồng phòng])

    %% Branch Management Nodes
    MgrDash([MGR01 Tổng quan chi nhánh])
    MgrRooms([MGR02 Quản lý phòng & Hạng phòng])
    MgrPricing([MGR03 Thiết lập bảng giá mùa vụ])
    MgrServices([MGR04 Quản lý dịch vụ chi nhánh])
    MgrStaff([MGR05 Quản lý nhân viên chi nhánh])
    MgrReports([MGR06 Báo cáo doanh thu chi nhánh])
    MgrVip([MGR07 Chính sách VIP chi nhánh])

    %% Chain Admin Nodes
    AdmDash([ADM01 Dashboard toàn chuỗi])
    AdmBranches([ADM02 Quản lý danh mục chi nhánh])
    AdmAccounts([ADM03 Quản trị tài khoản & Phân quyền])
    AdmSettings([ADM04 Cấu hình tiện nghi & Chính sách])
    AdmReports([ADM05 Báo cáo doanh thu & So sánh])
    AdmReviews([ADM06 Kiểm duyệt đánh giá])

    %% Flow: Public & Guest
    Home --> RoomList
    Home --> BranchDetail
    Home --> Lookup
    Home --> NewsletterMini
    Home --> ChatbotWidget
    ChatbotWidget -. Gợi ý hạng phòng .-> RoomDetail
    RoomList --> RoomDetail
    BranchDetail --> RoomList
    RoomDetail --> ReviewSection
    RoomDetail --> Checkout

    %% Flow: Auth Wall & Login
    Home --> Login
    Login --> Register
    Login --> Forgot
    Login -- Xác thực OK --> AuthWall

    %% Flow: Role Redirects
    AuthWall -- ROLE_CUSTOMER --> CustBookings
    AuthWall -- ROLE_RECEPTIONIST --> RoomGrid
    AuthWall -- ROLE_HOUSEKEEPER --> HousekeepingDash
    AuthWall -- ROLE_MANAGER --> MgrDash
    AuthWall -- ROLE_ADMIN --> AdmDash

    %% Flow: Booking & Payment
    Checkout --> PaymentGateway
    PaymentGateway -- Thanh toán cọc OK --> BookingSuccess
    BookingSuccess -. Xem lại lịch sử .-> CustBookings

    %% Flow: Customer Portal
    CustBookings --> CustDetail
    CustBookings --> Wishlist
    CustDetail -- Sau check-out --> WriteReview
    WriteReview -. Chờ duyệt .-> AdmReviews
    Wishlist --> RoomDetail

    %% Flow: Front Office Operations
    RoomGrid --> WalkIn
    RoomGrid --> CheckInAction
    RoomGrid --> ServiceRecord
    RoomGrid --> CheckOutAction
    BranchBookings --> CheckInAction
    BranchBookings --> CheckOutAction
    WalkIn --> CheckInAction
    CheckOutAction -. Cập nhật realtime chờ dọn .-> RoomGrid
    HousekeepingDash -. Đánh dấu phòng sạch .-> RoomGrid

    %% Flow: Branch Manager
    MgrDash --> RoomGrid
    MgrDash --> MgrRooms
    MgrDash --> MgrPricing
    MgrDash --> MgrServices
    MgrDash --> MgrStaff
    MgrDash --> MgrReports
    MgrDash --> MgrVip

    %% Flow: Chain Admin
    AdmDash --> AdmBranches
    AdmDash --> AdmAccounts
    AdmDash --> AdmSettings
    AdmDash --> AdmReports
    AdmDash --> AdmReviews
```

---

## 4. Áp dụng Heuristic Evaluation (Nielsen's 10 Usability Heuristics)

Đánh giá và tối ưu trải nghiệm người dùng (UX) theo 10 nguyên lý Usability của Jakob Nielsen cho toàn bộ hệ thống giao diện chuỗi khách sạn:

| # | Nguyên tắc Nielsen | Vấn đề tiềm ẩn phát hiện trong hệ thống | Mức độ nghiêm trọng (Severity: 1-4) | Giải pháp thiết kế khắc phục cụ thể |
|---|---|---|:---:|---|
| **#1** | **Visibility of System Status** *(Trạng thái hệ thống rõ ràng)* | Lễ tân không biết phòng vừa có khách đặt online hay vừa được dọn xong; khách thanh toán cọc không rõ hệ thống đã ghi nhận chưa dẫn đến bấm nhiều lần. | **4** *(Critical)* | • Tích hợp WebSocket cập nhật màu phòng trên `FO01` tức thì không cần F5.<br>• Màn hình thanh toán `BK02` có đồng hồ đếm ngược 15 phút, spinner khi xử lý và tự động chuyển hướng sang `BK03` ngay khi webhook PayOS trả về `PAID`. |
| **#2** | **Match Between System and the Real World** *(Gần gũi với thực tế)* | Giao diện quản lý phòng chỉ hiển thị bảng danh sách phẳng làm nhân viên khó hình dung vị trí không gian các phòng trong khách sạn. | **3** *(Major)* | • Thiết kế `FO01` theo lưới ma trận phòng thực tế theo từng Tầng (Floor), số phòng trực quan (`P101`, `P201`).<br>• Dùng thuật ngữ tiêu chuẩn ngành khách sạn: *Check-in, Check-out, Minibar, Hạng phòng, Giường đôi, Khách vãng lai (Walk-in)*. |
| **#3** | **User Control and Freedom** *(Quyền kiểm soát & Khắc phục)* | Khách hàng bấm nhầm "Hủy phòng" hoặc chọn sai ngày lưu trú bị mất hết thông tin phải nhập lại từ đầu. | **3** *(Major)* | • Modal xác nhận kèm điều khoản chi tiết trước khi hủy phòng trên `CUST02`.<br>• Hệ thống Breadcrumb rõ ràng: *Trang chủ > Chi nhánh > Hạng phòng > Đặt phòng* cho phép quay lại bước trước mà không mất dữ liệu đã điền. |
| **#4** | **Consistency and Standards** *(Nhất quán và Tiêu chuẩn)* | Các chi nhánh hiển thị màu sắc trạng thái phòng và nhãn trạng thái đơn đặt phòng khác nhau gây nhầm lẫn khi luân chuyển nhân sự. | **3** *(Major)* | • Quy chuẩn mã màu Design Token toàn hệ thống: **Xanh lá** (Trống/Sẵn sàng), **Đỏ** (Đang ở), **Vàng cam** (Đã đặt trước/Chờ check-in), **Xanh lam** (Đang dọn dẹp), **Xám** (Bảo trì).<br>• Dùng chung chuẩn Bootstrap 5 UI Kit cho cả giao diện khách và trang quản trị. |
| **#5** | **Error Prevention** *(Ngăn ngừa sai sót)* | Khách chọn ngày trả phòng trước ngày nhận phòng, hoặc đặt vượt sức chứa của phòng; 2 khách đặt trùng cùng 1 phòng cùng thời điểm. | **4** *(Critical)* | • Ràng buộc Date Picker: tự động khóa các ngày trong quá khứ và không cho phép `check_out_date` ≤ `check_in_date`.<br>• Hiển thị số khách tối đa cho phép và cảnh báo đỏ nếu chọn quá số lượng.<br>• Cơ chế giữ phòng tạm thời (Locking Room 15 phút) khi bước vào màn hình thanh toán `BK02`. |
| **#6** | **Recognition Rather than Recall** *(Nhận diện thay vì ghi nhớ)* | Khách hàng phải gõ lại họ tên, SĐT, CCCD mỗi lần đặt phòng; nhân viên lễ tân không nhớ đơn giá dịch vụ minibar khi khách gọi điện. | **2** *(Minor)* | • Tự động điền (Auto-fill) thông tin cá nhân và số CCCD cho khách hàng đã đăng nhập.<br>• Trên màn hình `FO04`, hiển thị danh sách dịch vụ kèm hình ảnh, đơn vị tính và giá tiền rõ ràng để lễ tân chỉ cần chọn số lượng. |
| **#7** | **Flexibility and Efficiency of Use** *(Linh hoạt và Hiệu quả)* | Lễ tân phải qua nhiều bước click chuột để đổi trạng thái một phòng khi khách trả phòng hoặc buồng phòng dọn xong. | **3** *(Major)* | • Cung cấp menu ngữ cảnh (Right-click context menu) hoặc click trực tiếp vào ô phòng trên `FO01` để thao tác nhanh: *Đổi trạng thái dọn dẹp, Check-in nhanh, Thêm dịch vụ*.<br>• Phím tắt bàn phím (Hotkeys) cho thu ngân khi xuất hóa đơn trên `FO05`. |
| **#8** | **Aesthetic and Minimalist Design** *(Thẩm mỹ & Tối giản)* | Quá nhiều chữ và thông tin rườm rà ở màn hình đặt phòng làm khách phân tâm, tăng tỷ lệ bỏ dở đơn hàng (cart abandonment). | **2** *(Minor)* | • Thiết kế form đặt phòng `BK01` theo nguyên lý Progressive Disclosure: chia thành 2 cột gọn gàng (cột trái điền thông tin, cột phải tóm tắt chi phí & chính sách hủy).<br>• Sử dụng hình ảnh Cloudinary chất lượng cao, tối ưu tải trang responsive trên điện thoại. |
| **#9** | **Help Users Recognize and Recover from Errors** *(Khắc phục sự cố)* | Khi thanh toán cọc thất bại hoặc tài khoản bị khóa, hệ thống chỉ báo "Lỗi hệ thống" làm người dùng hoang mang. | **3** *(Major)* | • Thông báo lỗi bằng tiếng Việt rõ ràng, chỉ rõ nguyên nhân: *"Giao dịch chưa hoàn tất do thẻ không đủ số dư. Vui lòng thử lại với phương thức quét mã QR PayOS"*, giữ nguyên dữ liệu form để không phải nhập lại. |
| **#10**| **Help and Documentation** *(Trợ giúp & Hướng dẫn)* | Khách hàng không hiểu điều kiện để được nâng hạng VIP hoặc cách tính tiền cọc hoàn lại khi hủy phòng. | **2** *(Minor)* | • Đặt các Tooltip `(?)` giải thích ngắn gọn cạnh mục tiền cọc và chính sách hủy phòng.<br>• Trang Câu hỏi thường gặp (FAQ) và Hotline hỗ trợ khẩn cấp hiển thị cố định ở thanh Header/Footer. |

---

## 5. Danh Sách Ưu Tiên Cải Thiện UX/UI Trước (Priorities)

Dựa trên bảng đánh giá Heuristic, nhóm phát triển ưu tiên triển khai các giải pháp thiết kế giao diện theo 4 mức độ cấp thiết:

1. **Ưu tiên 1 - Cấp thiết ngăn chặn sự cố (Severity 4 - Critical):**
   - **#5 Error Prevention:** Chặn hoàn toàn lỗi chọn ngày sai trên bộ lịch; khóa tạm phòng 15 phút khi bước vào thanh toán cọc `BK02` để chống xung đột đặt trùng phòng (Overbooking).
   - **#1 Visibility of System Status:** Xây dựng cơ chế cập nhật Realtime qua WebSocket STOMP trên Sơ đồ phòng `FO01` và bộ đếm ngược thời gian thanh toán `BK02`.

2. **Ưu tiên 2 - Tối ưu hóa vận hành & trải nghiệm giao dịch (Severity 3 - Major):**
   - **#4 Consistency and Standards:** Chuẩn hóa toàn bộ bảng màu trạng thái phòng trên giao diện lễ tân `FO01` đồng bộ với CSS Design Tokens Bootstrap 5.
   - **#2 Match Real World:** Hoàn thiện bố cục sơ đồ phòng theo Ma trận Tầng trực quan thay vì danh sách bảng phẳng.
   - **#7 Efficiency of Use:** Thao tác click nhanh đổi trạng thái phòng và gán dịch vụ phát sinh trên màn hình lễ tân `FO01` / `FO04`.
   - **#9 Error Recovery:** Xây dựng trang báo lỗi thân thiện `SYS01` và các hộp thông báo lỗi chi tiết, giữ nguyên dữ liệu đã nhập.

3. **Ưu tiên 3 - Nâng cao độ tiện dụng & Giữ chân khách hàng (Severity 2 - Minor):**
   - **#6 Recognition Over Recall:** Tự động điền dữ liệu người đặt từ tài khoản khách hàng; hỗ trợ lưu danh sách phòng yêu thích `CUST03`.
   - **#8 Aesthetic Design:** Thiết kế responsive chuẩn Bootstrap 5 cho màn hình đặt phòng `BK01` và tối ưu tải ảnh qua CDN Cloudinary.
   - **#3 User Control:** Cung cấp Breadcrumbs điều hướng và hộp thoại xác nhận hủy phòng rõ ràng trên `CUST02`.

4. **Ưu tiên 4 - Hoàn thiện tài liệu & Hỗ trợ người dùng (Severity 1 - Low):**
   - **#10 Help and Documentation:** Bổ sung Tooltip giải thích chính sách hủy cọc và tiêu chuẩn xếp hạng thành viên VIP.
