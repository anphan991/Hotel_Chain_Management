# 💳 Kế Hoạch Sprint 2: Luồng Giao Dịch Cốt Lõi, Check-in/Check-out & Chatbot AI
### Dự án: Website Quản Lý Chuỗi Khách Sạn UTEHotel
- **Thời gian thực hiện:** Tuần 3 & Tuần 4 (14 ngày).
- **Mục tiêu Sprint (Sprint Goal):**
  - Hoàn thiện 100% **Kịch bản "Vàng" (End-to-End Golden Flow)** của chuỗi khách sạn:
    1. Khách hàng đặt phòng trực tuyến và thanh toán cọc tự động qua **Cổng PayOS** (Mã QR VietQR, Webhook callback, tự động gửi email xác nhận).
    2. Lễ tân thực hiện thủ tục **Check-in** trên máy tính: đối chiếu CCCD, gán số phòng vật lý cụ thể, bàn giao phòng.
    3. Ghi nhận dịch vụ phát sinh tại phòng (Minibar, nước ngọt, giặt ủi).
    4. Lễ tân thực hiện thủ tục **Check-out**: hệ thống tự động tổng hợp chi phí, khấu trừ tiền cọc, xuất và **in hóa đơn thanh toán VAT**.
  - Admin hoàn thiện quản lý chi nhánh toàn quốc và tích hợp **Cloudinary** upload ảnh kéo thả.
  - Nhúng **Trợ lý ảo Chatbot AI** (Google Gemini) vào góc màn hình website, trả lời tự nhiên về chính sách và gợi ý phòng trống.
- **Tiêu chuẩn hoàn thành (Definition of Done - DoD):**
  - Chạy được luồng thanh toán cọc PayOS thật (sử dụng tài khoản PayOS Sandbox/Test) có webhook kích hoạt đổi trạng thái đơn.
  - Check-out in được hóa đơn đầy đủ các khoản mục chi phí; phòng được giải phóng sang trạng thái `CLEANING`.
  - Chatbot AI phản hồi trong vòng < 3 giây khi được hỏi về phòng và quy định khách sạn.

---

## 1. Phân Công Chi Tiết & Hướng Dẫn Từng Người

---

### 👤 THÀNH VIÊN A (Tech Lead / Core Backend, Admin & Cloudinary)

#### 🎯 Mục tiêu công việc trong Sprint 2:
Hoàn thiện phân hệ Quản trị chuỗi cho Admin, xây dựng dịch vụ upload ảnh Cloudinary cho các thành viên gọi dùng chung.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task A2.1: Tích Hợp Cloudinary Upload Ảnh Kéo Thả (Ngày 15 – Ngày 17)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/storage/`, `controller/api/`
- **Các bước thực hiện:**
  1. Tạo tài khoản Cloudinary miễn phí, lấy `cloud-name`, `api-key`, `api-secret` điền vào `application.yml`.
  2. Viết `CloudinaryStorageService.java`:
     - Hàm `uploadImage(MultipartFile file, String folder)`: Kiểm tra định dạng (jpg/png/webp), kích thước (≤ 5MB), upload lên Cloudinary và trả về `secure_url` cùng `public_id`.
     - Hàm `deleteImage(String publicId)`: Xóa ảnh khỏi Cloudinary khi người dùng xóa phòng/ảnh.
  3. Viết REST API `UploadApiController.java` (`/api/upload/image`) để Bạn D (quản lý phòng) và Bạn B (upload ảnh review) gọi bằng AJAX.

##### Task A2.2: Phân Hệ Quản Trị Chuỗi Chi Nhánh Admin (Ngày 18 – Ngày 22)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/controller/web/admin/`, `templates/admin/`
- **Các bước thực hiện:**
  1. Viết `AdminBranchController.java` (`/admin/branches`):
     - Hiển thị danh sách toàn bộ các chi nhánh khách sạn trong chuỗi (`ADM02`).
     - Form thêm mới / cập nhật chi nhánh: Tên chi nhánh, Mã chi nhánh, Tỉnh/Thành phố, Địa chỉ, Số Hotline, Email, Hạng sao (1-5), Ảnh đại diện (tích hợp upload Cloudinary).
     - Bật / Tắt trạng thái kinh doanh của chi nhánh (`isActive`).
  2. Viết `AdminAccountController.java` (`/admin/accounts` — `ADM03`):
     - Danh sách người dùng và nhân sự toàn hệ thống có phân trang và bộ lọc theo vai trò (`Role`).
     - Tạo tài khoản Quản lý chi nhánh (`Manager`) và gán trực thuộc một chi nhánh cụ thể (`branch_id`).
     - Khóa / Mở khóa tài khoản nhân sự có dấu hiệu vi phạm.

##### Task A2.3: Bắt Lỗi Toàn Cục & Cấu Hình Giao Diện Lỗi (Ngày 23 – Ngày 28)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/exception/`, `templates/error/`
- **Các bước thực hiện:**
  1. Viết `GlobalExceptionHandler.java` sử dụng `@ControllerAdvice`: Bắt các lỗi `ResourceNotFoundException`, `BadRequestException`, `RoomUnavailableException` trả về JSON nếu là request `/api/**`, chuyển hướng sang trang lỗi thân thiện nếu là web request.
  2. Tạo các trang lỗi `templates/error/403.html`, `404.html`, `500.html` (`SYS01`) có nút bấm "Quay lại trang chủ" rõ ràng.

---

### 👤 THÀNH VIÊN B (Booking Flow Online & Tích Hợp Cổng Thanh Toán PayOS)

#### 🎯 Mục tiêu công việc trong Sprint 2:
Hoàn thiện toàn bộ luồng khách hàng đặt phòng trực tuyến, thanh toán tiền cọc qua cổng PayOS và tự động gửi email.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task B2.1: Màn Hình Điền Thông Tin Đặt Phòng & Khóa Phòng (Ngày 15 – Ngày 18)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/controller/web/customer/`, `templates/public/rooms/`
- **Các bước thực hiện:**
  1. Viết view `templates/customer/checkout.html` (`BK01`):
     - Cột trái: Form nhập thông tin người liên hệ (Họ tên, SĐT, Email, CCCD, Ghi chú đặc biệt). Nếu khách đã đăng nhập, tự động điền (Auto-fill) dữ liệu từ hồ sơ `Customer`.
     - Cột phải: Bảng tóm tắt lịch trình (Chi nhánh, Hạng phòng, Ngày nhận/trả phòng, Số đêm, Tạm tính tổng tiền phòng, Số tiền cọc quy định 50%).
  2. Viết API `/api/bookings/hold`: Khi khách bấm sang bước thanh toán, hệ thống tạo một phiên giữ phòng tạm thời trong 15 phút để đảm bảo không bị khách khác đặt mất.

##### Task B2.2: Tích Hợp Cổng Thanh Toán PayOS (Ngày 19 – Ngày 23)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/service/`, `controller/api/`
- **Các bước thực hiện:**
  1. Đăng ký tài khoản trên [PayOS.vn](https://payos.vn/), lấy `PAYOS_CLIENT_ID`, `PAYOS_API_KEY`, `PAYOS_CHECKSUM_KEY`.
  2. Thêm dependency PayOS Java SDK hoặc viết HTTP Client gọi REST API của PayOS tạo link thanh toán:
     ```java
     // Tạo payment link PayOS với số tiền cọc (depositAmount)
     ItemData item = new ItemData("Cọc phòng " + roomTypeName, 1, depositAmount);
     PaymentData paymentData = new PaymentData(orderCode, depositAmount, "Coc phong " + bookingCode, List.of(item), cancelUrl, returnUrl);
     String checkoutUrl = payOS.createPaymentLink(paymentData).getCheckoutUrl();
     ```
  3. Viết view `templates/customer/payment.html` (`BK02`): Hiển thị mã QR PayOS (VietQR) kèm bộ đếm ngược 15 phút.
  4. Viết Webhook Controller `PaymentApiController.java` (`POST /api/payments/payos-webhook`):
     - Xác thực chữ ký webhook (HMAC SHA256) từ PayOS.
     - Khi nhận trạng thái `code = "00"` (Thành công): Cập nhật bản ghi `Payment`, nâng trạng thái đơn `Booking` sang `CONFIRMED`.
     - Kích hoạt gửi email xác nhận cho khách.
  5. Viết màn hình Đặt phòng thành công `templates/customer/success.html` (`BK03`).

##### Task B2.3: Tích Hợp Email Xác Nhận & Tra Cứu Đơn (Ngày 24 – Ngày 28)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/service/impl/EmailServiceImpl.java`
- **Các bước thực hiện:**
  1. Cấu hình Spring Mail (`spring.mail.host=smtp.gmail.com`, port 587).
  2. Tạo mẫu email HTML `templates/email/booking-confirmed.html`: Hiển thị Logo UTEHotel, Mã đặt phòng, Chi nhánh, Thời gian nhận phòng và mã QR tra cứu đơn.
  3. Viết trang Tra cứu đơn đặt phòng công khai `templates/public/lookup.html` (`BK04`): Khách vãng lai nhập `Mã đơn` + `SĐT` để xem trạng thái đơn và tải hóa đơn.

---

### 👤 THÀNH VIÊN C (Front Office / Nghiệp Vụ Lễ Tân Máy Tính & Quyết Toán Hóa Đơn)

#### 🎯 Mục tiêu công việc trong Sprint 2:
Xây dựng trọn vẹn bộ công cụ trên máy tính cho Lễ tân: Đón khách Check-in, Ghi nhận dịch vụ và Check-out in hóa đơn.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task C2.1: Màn Hình Thủ Tục Check-in Nhận Phòng (Ngày 15 – Ngày 18)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/controller/web/reception/`, `templates/reception/`
- **Các bước thực hiện:**
  1. Viết `CheckInController.java` (`GET /reception/check-in/{bookingId}`).
  2. Thiết kế view `templates/reception/check-in.html` (`FO03`):
     - Hiển thị thông tin đơn: Tên khách, SĐT, Khoảng ngày, Số tiền đã cọc.
     - Ô nhập/quét số CCCD/Hộ chiếu thực tế của khách khi đến quầy.
     - **Bộ gán phòng thông minh:** Hệ thống lọc ra danh sách các phòng vật lý (`Room`) đang ở trạng thái `AVAILABLE` và `CLEAN` thuộc đúng hạng phòng khách đã đặt.
     - Lễ tân chọn phòng (vd: `P102`) $\rightarrow$ Bấm nút "Xác nhận Nhận phòng".
  3. Xử lý nghiệp vụ backend:
     - Cập nhật bản ghi `BookingDetail`: gán `room_id = 102`, ghi nhận `actual_check_in = NOW()`.
     - Đổi trạng thái `Booking` sang `CHECKED_IN`.
     - Đổi trạng thái `Room` sang `OCCUPIED`.

##### Task C2.2: Ghi Nhận Sử Dụng Dịch Vụ Phòng (Ngày 19 – Ngày 22)
- **Thư mục làm việc:** `templates/reception/service-record.html` (`FO04`)
- **Các bước thực hiện:**
  1. Tạo Modal / Màn hình nhanh: Lễ tân chọn số phòng đang có khách ở (vd: `P102`).
  2. Hiển thị danh mục dịch vụ của chi nhánh: Nước suối, Coca-cola minibar, Dịch vụ giặt ủi, Suất ăn sáng.
  3. Lễ tân tick chọn và nhập số lượng $\rightarrow$ Hệ thống tự động tính thành tiền và lưu vào bảng `service_usages`.
  4. Thông báo toast: *"Đã ghi nhận 2 lon Coca cho phòng P102"*.

##### Task C2.3: Thủ Tục Check-out & Quyết Toán In Hóa Đơn (Ngày 23 – Ngày 28)
- **Thư mục làm việc:** `templates/reception/check-out.html` (`FO05`), `invoice-print.html`
- **Các bước thực hiện:**
  1. Viết `CheckOutController.java` (`GET /reception/check-out/{bookingId}`).
  2. Thiết kế màn hình tổng kết chi phí thanh toán:
     - **Tiền phòng:** `Số đêm thực tế` × `Đơn giá phòng`.
     - **Tiền dịch vụ phát sinh:** Bảng kê chi tiết các lần dùng minibar/giặt ủi.
     - **Khấu trừ:** Số tiền cọc đã đóng trước đó qua PayOS/tiền mặt.
     - **Tổng cộng còn lại phải thu:** Hiển thị số tiền lớn, rõ ràng.
  3. Lễ tân chọn phương thức thu tiền còn lại: `Tiền mặt`, `Quẹt thẻ POS`, hoặc `Chuyển khoản`.
  4. Bấm "Hoàn tất Trả phòng & In hóa đơn":
     - Cập nhật `invoices` sang `PAID`, `bookings` sang `CHECKED_OUT`.
     - Đổi trạng thái phòng vật lý `rooms` sang `status = 'AVAILABLE'`, `cleaning_status = 'CLEANING'` (chờ buồng phòng dọn).
     - Mở trang in hóa đơn VAT `invoice-print.html` tối ưu cho lệnh in trình duyệt (`window.print()`).

---

### 👤 THÀNH VIÊN D (Branch Management & Xây Dựng Chatbot AI)

#### 🎯 Mục tiêu công việc trong Sprint 2:
Hoàn thiện quản lý dịch vụ chi nhánh và xây dựng Chatbot AI tư vấn đặt phòng hoạt động trực tiếp trên website.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task D2.1: Quản Lý Danh Mục Dịch Vụ Chi Nhánh (Ngày 15 – Ngày 18)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/controller/web/manager/`, `templates/manager/`
- **Các bước thực hiện:**
  1. Viết `ManagerServiceController.java` (`/manager/services` — `MGR04`).
  2. Quản lý danh mục nhóm dịch vụ (`ServiceCategory`): Ẩm thực, Đồ uống minibar, Giặt là, Thư giãn Spa.
  3. Thêm mới / Chỉnh sửa dịch vụ chi nhánh (`HotelService`): Tên dịch vụ, Mã dịch vụ, Đơn vị tính (`lon`, `bộ`, `lượt`), Đơn giá (VNĐ), Bật/Tắt trạng thái phục vụ.

##### Task D2.2: Xây Dựng Trợ Lý Ảo Chatbot AI (Ngày 19 – Ngày 24)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/chatbot/`
- **Các bước thực hiện:**
  1. Thiết kế System Prompt cho Gemini AI đóng vai trò là "Nhân viên chăm sóc khách hàng ảo của UTEHotel":
     - Cung cấp kiến thức về chuỗi khách sạn: Giờ nhận phòng 14:00, giờ trả phòng 12:00, trẻ em dưới 6 tuổi miễn phí, chính sách hoàn cọc trước 48 giờ.
     - Dạy AI cách phản hồi lịch sự, văn phong khách sạn cao cấp.
  2. Viết Service tích hợp dữ liệu động: Khi khách hỏi tìm phòng (vd: *"Tìm phòng ở Đà Nẵng"*), Chatbot tự động truy vấn DB lấy danh sách hạng phòng và chèn vào câu trả lời của AI.
  3. Viết REST API `ChatbotApiController.java` (`POST /api/chatbot/chat`): Nhận `{ "message": "..." }`, trả về `{ "reply": "...", "suggestedRooms": [...] }`.

##### Task D2.3: Thiết Kế Chat Widget Nhúng Website (Ngày 25 – Ngày 28)
- **Thư mục làm việc:** `src/main/resources/templates/fragments/chatbot-widget.html`, `static/js/pages/chatbot.js`
- **Các bước thực hiện:**
  1. Thiết kế nút tròn nổi (Floating Action Button) có icon Chatbot ở góc dưới bên phải màn hình.
  2. Khi bấm vào, mở ra hộp chat mini (Chat Box) mượt mà có animation.
  3. Hiển thị tin nhắn dạng bóng thoại (Bên trái: Bot, Bên phải: Khách), có hiệu ứng "đang gõ..." (typing indicator).
  4. Nếu Bot trả về gợi ý phòng, hiển thị Card phòng mini kèm ảnh, giá tiền và nút bấm "Xem phòng" nhảy thẳng đến `PUB03`.

---

## 2. Điểm Bàn Giao & Phối Hợp Giữa Các Thành Viên

| Thời điểm | Người bàn giao | Người tiếp nhận | Nội dung bàn giao (Handover Artifact) |
|---|:---:|:---:|---|
| **Cuối Ngày 17** | **Bạn A** | **Bạn D** | API Upload ảnh Cloudinary. Bạn D gắn nút upload ảnh vào trang quản lý hạng phòng. |
| **Cuối Ngày 23** | **Bạn B** | **Bạn C** | Đơn đặt phòng đã thanh toán cọc thành công qua PayOS (`status = 'CONFIRMED'`). Bạn C dùng đơn này để thực hiện quy trình Check-in. |
| **Cuối Ngày 24** | **Bạn D** | **Bạn B** | Danh mục dịch vụ chi nhánh (`HotelService`). Bạn C tích hợp vào màn hình ghi nhận minibar cho phòng. |
| **Cuối Ngày 28** | **Bạn D** | **Bạn B** | Fragment Chatbot hoàn chỉnh. Bạn B nhúng fragment này vào `layout/main.html` để Chatbot xuất hiện toàn bộ các trang công khai. |

---

## 3. Kịch Bản Nghiệm Thu Cuối Sprint 2 (Sprint 2 Review / Demo Checklist)

Cả nhóm họp nghiệm thu toàn bộ **Kịch bản "Vàng" liên hoàn** vào **Ngày 28**:

- [ ] **Test 1 (Bạn A demo):** Đăng nhập Admin, tạo thêm một chi nhánh mới, tải ảnh đại diện mặt tiền lên Cloudinary thành công. Tạo 1 tài khoản Quản lý cho chi nhánh đó.
- [ ] **Test 2 (Bạn D demo Chatbot):** Mở Trang chủ, bấm mở Chatbot ở góc phải $\rightarrow$ Hỏi: *"Khách sạn có quy định giờ nhận phòng và trả phòng thế nào?"* $\rightarrow$ Chatbot trả lời chuẩn xác: Nhận phòng 14:00, Trả phòng 12:00.
- [ ] **Test 3 (Bạn B demo Booking & PayOS):** Khách chọn phòng *Deluxe*, chọn ngày từ *24/12* đến *26/12* $\rightarrow$ Điền thông tin cá nhân $\rightarrow$ Hệ thống chuyển sang màn hình thanh toán PayOS hiển thị mã QR VietQR $\rightarrow$ Giả lập quét mã thanh toán thành công $\rightarrow$ Đơn hàng chuyển sang `CONFIRMED` $\rightarrow$ Hòm thư email của khách nhận được thư xác nhận đặt phòng.
- [ ] **Test 4 (Bạn C demo Check-in Lễ tân):** Mở giao diện Lễ tân máy tính, thấy đơn phòng vừa đặt xuất hiện $\rightarrow$ Bấm nút "Check-in" $\rightarrow$ Nhập số CCCD khách, chọn gán vào phòng *P102* $\rightarrow$ Đơn chuyển sang `CHECKED_IN`, phòng chuyển sang `OCCUPIED`.
- [ ] **Test 5 (Bạn C demo Thêm dịch vụ):** Chọn phòng *P102*, ghi nhận thêm 2 lon nước ngọt Coca và 1 lần giặt ủi.
- [ ] **Test 6 (Bạn C demo Check-out & In hóa đơn):** Bấm "Check-out" cho phòng *P102* $\rightarrow$ Bảng tổng hợp hiển thị: Tiền phòng (3.000.000đ) + Dịch vụ (150.000đ) - Tiền cọc đã trả (1.500.000đ) = Thu thêm 1.650.000đ $\rightarrow$ Bấm thanh toán $\rightarrow$ Hóa đơn VAT in ra đẹp mắt $\rightarrow$ Phòng tự chuyển về trạng thái `CLEANING`.
