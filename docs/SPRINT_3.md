# ⚡ Kế Hoạch Sprint 3: Realtime WebSocket, Báo Cáo Thống Kê, Hoàn Thiện & Nghiệm Thu
### Dự án: Website Quản Lý Chuỗi Khách Sạn UTEHotel
- **Thời gian thực hiện:** Tuần 5 & Tuần 6 (14 ngày).
- **Mục tiêu Sprint (Sprint Goal):**
  - Tích hợp thành công **Sơ đồ phòng Realtime Room Grid (`FO01`) qua WebSocket STOMP**: các ô phòng tự động chuyển màu trực quan (Xanh/Đỏ/Vàng/Lam/Xám) tức thì trên màn hình Lễ tân mà không cần F5.
  - Xây dựng hệ thống **Báo cáo thống kê & Biểu đồ Chart.js**: Báo cáo công suất & doanh thu chi nhánh (`MGR06`), Báo cáo so sánh doanh thu các chi nhánh toàn chuỗi cho Admin (`ADM05`).
  - Hoàn thiện Cổng tiện ích Khách hàng (`Customer`): Lịch sử đặt phòng (`CUST01`), Hủy phòng tự động hoàn cọc trước 48h (`CUST02`), Danh sách phòng yêu thích (`CUST03`), Đánh giá sau lưu trú kèm ảnh Cloudinary (`CUST04`).
  - Tinh chỉnh Chatbot AI: bổ sung gợi ý câu hỏi nhanh (Quick Prompts), cải thiện tốc độ phản hồi.
  - Kiểm thử toàn diện (E2E Testing), rà soát bảo mật, đóng gói Docker Compose và chuẩn bị kịch bản thuyết trình bảo vệ đồ án.
- **Tiêu chuẩn hoàn thành (Definition of Done - DoD):**
  - Sơ đồ phòng cập nhật realtime mượt mà giữa 2 trình duyệt khác nhau.
  - Toàn bộ dữ liệu báo cáo biểu đồ khớp 100% với các giao dịch thanh toán trong Database.
  - Đóng gói Docker Compose chạy thành công chỉ với một câu lệnh `docker-compose up`.
  - Tài liệu báo cáo, Slide thuyết trình và mã Sequence Diagram hoàn thiện đầy đủ.

---

## 1. Phân Công Chi Tiết & Hướng Dẫn Từng Người

---

### 👤 THÀNH VIÊN C (Front Office & Sơ Đồ Phòng Realtime WebSocket)

#### 🎯 Mục tiêu công việc trong Sprint 3:
Hoàn thiện tính năng công nghệ ấn tượng nhất của phân hệ Lễ tân: Sơ đồ phòng trực quan thời gian thực (Realtime Room Grid).

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task C3.1: Thiết Kế Giao Diện Sơ Đồ Phòng Theo Tầng (Ngày 29 – Ngày 32)
- **Thư mục làm việc:** `src/main/resources/templates/reception/room-grid.html` (`FO01`)
- **Các bước thực hiện:**
  1. Xây dựng giao diện ma trận phòng theo từng Tầng (Floor 1, Floor 2, Floor 3):
     - Mỗi phòng là một Card ô vuông trực quan hiển thị: Số phòng (`P101`, `P205`), Tên hạng phòng viết tắt, Tên khách đang ở (nếu có).
     - Quy chuẩn màu sắc theo Design Token:
       - 🟢 **Xanh lá (`bg-success`):** Phòng trống, sạch sẽ sẵn sàng đón khách (`AVAILABLE` + `CLEAN`).
       - 🔴 **Đỏ (`bg-danger`):** Phòng đang có khách lưu trú (`OCCUPIED`).
       - 🟡 **Vàng cam (`bg-warning`):** Phòng đã được đặt trước/chờ check-in (`RESERVED`).
       - 🔵 **Xanh lam (`bg-info`):** Phòng đang được dọn dẹp sau khi khách check-out (`CLEANING`).
       - ⚫ **Xám (`bg-secondary`):** Phòng đang bảo trì hỏng hóc (`MAINTENANCE`).
  2. Tích hợp menu thao tác nhanh khi click chuột vào ô phòng:
     - Click phòng Trống $\rightarrow$ Mở popup Check-in nhanh hoặc Đặt phòng tại quầy.
     - Click phòng Đang ở $\rightarrow$ Mở popup Thêm dịch vụ minibar hoặc Check-out.
     - Click phòng Đang dọn $\rightarrow$ Nút bấm "Đã dọn xong" đổi ngay về Xanh lá.

##### Task C3.2: Tích Hợp WebSocket STOMP Đổi Màu Phòng Tức Thì (Ngày 33 – Ngày 37)
- **Thư mục làm việc:** `src/main/resources/static/js/pages/room-grid-socket.js`, `websocket/`
- **Các bước thực hiện:**
  1. Phía Backend: Trong các hàm Check-in, Check-out, Đổi trạng thái dọn dẹp, hoặc khi Webhook PayOS cọc thành công, gọi `SimpMessagingTemplate`:
     ```java
     // Gửi sự kiện cập nhật trạng thái phòng tới toàn bộ lễ tân tại chi nhánh:
     messagingTemplate.convertAndSend(
         "/topic/branch/" + branchId + "/rooms",
         new RoomStatusMessage(roomId, roomNumber, newStatus, cleaningStatus, guestName)
     );
     ```
  2. Phía Frontend JavaScript: Kết nối SockJS vào endpoint `/ws` và subscribe lắng nghe:
     ```javascript
     const socket = new SockJS('/ws');
     const stompClient = Stomp.over(socket);
     stompClient.connect({}, function (frame) {
         stompClient.subscribe('/topic/branch/' + currentBranchId + '/rooms', function (message) {
             const data = JSON.parse(message.body);
             updateRoomCardUI(data.roomId, data.newStatus, data.cleaningStatus);
         });
     });
     ```
  3. Viết thông báo Toast nổi (`SYS02`): Khi có đơn đặt phòng online mới, góc dưới màn hình Lễ tân bật popup thông báo kèm âm thanh thông báo nhẹ.

---

### 👤 THÀNH VIÊN D (Branch Management & Hoàn Thiện Chatbot AI)

#### 🎯 Mục tiêu công việc trong Sprint 3:
Hoàn thiện Dashboard báo cáo doanh thu biểu đồ Chart.js cho Manager và nâng cấp tính năng Chatbot AI.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task D3.1: Báo Cáo Doanh Thu & Công Suất Phòng Chart.js (Ngày 29 – Ngày 33)
- **Thư mục làm việc:** `src/main/java/com/hotel/chain/controller/web/manager/`, `templates/manager/reports.html`
- **Các bước thực hiện:**
  1. Viết Repository Query trong `InvoiceRepository` và `BookingRepository`:
     - Thống kê tổng doanh thu theo từng ngày trong tháng được chọn.
     - Phân rã doanh thu: Doanh thu tiền phòng vs. Doanh thu tiền dịch vụ (minibar, ăn uống).
     - Thống kê tỷ lệ lấp đầy phòng (Công suất phòng % = `Tổng số đêm có khách` / `Tổng số đêm khả dụng` × 100).
  2. Tích hợp thư viện **Chart.js** vào trang `templates/manager/reports.html` (`MGR06`):
     - **Biểu đồ 1 (Line Chart):** Xu hướng doanh thu qua các ngày trong tháng.
     - **Biểu đồ 2 (Doughnut Chart):** Cơ cấu tỷ trọng doanh thu (Tiền phòng chiếm bao nhiêu %, Dịch vụ chiếm bao nhiêu %).
     - **Biểu đồ 3 (Bar Chart):** Công suất phòng theo từng hạng phòng.
  3. Thêm nút "Xuất file báo cáo Excel" hoặc "In báo cáo PDF".

##### Task D3.2: Hoàn Thiện & Tối Ưu Hóa Chatbot AI (Ngày 34 – Ngày 38)
- **Thư mục làm việc:** `src/main/resources/static/js/pages/chatbot.js`
- **Các bước thực hiện:**
  1. Thêm danh sách các **Nút gợi ý nhanh (Quick Prompt Pills)** ngay khi khách mở Chatbot:
     - *"Giờ nhận/trả phòng?"*
     - *"Chính sách hủy phòng hoàn cọc?"*
     - *"Tìm phòng đôi giá rẻ tại Đà Nẵng"*
     - *"Khách sạn có dịch vụ giặt ủi không?"*
  2. Bổ sung bộ nhớ ngữ cảnh ngắn (Session Memory): Chatbot ghi nhớ câu hỏi trước đó để trả lời mượt mà (VD: Khách hỏi *"Phòng đó có bồn tắm không?"* sau khi vừa hỏi về phòng Deluxe).
  3. Xử lý trường hợp mất mạng hoặc Gemini API quá tải: Trả về câu thông báo thân thiện kèm số Hotline hỗ trợ khẩn cấp.

---

### 👤 THÀNH VIÊN B (Hoàn Thiện Cổng Khách Hàng: Wishlist & Review)

#### 🎯 Mục tiêu công việc trong Sprint 3:
Hoàn thiện toàn bộ các tính năng tương tác của khách hàng thành viên sau lưu trú.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task B3.1: Quản Lý Lịch Sử Đặt Phòng & Hủy Hoàn Cọc Tự Động (Ngày 29 – Ngày 32)
- **Thư mục làm việc:** `src/main/resources/templates/customer/`
- **Các bước thực hiện:**
  1. Viết trang Danh sách đơn đặt của tôi `templates/customer/bookings.html` (`CUST01`):
     - Phân loại theo tab: *Sắp tới, Đang lưu trú, Đã hoàn tất, Đã hủy*.
     - Hiển thị huy hiệu hạng thành viên VIP (Standard, Silver, Gold, Platinum) dựa trên tổng chi tiêu tích lũy.
  2. Viết chức năng **Hủy phòng hoàn cọc tự động (`CUST02`)**:
     - Khi khách bấm "Hủy đặt phòng", hệ thống so sánh thời điểm hiện tại với `check_in_date`:
       - Nếu hủy **trước 48 giờ**: Đơn chuyển sang `CANCELLED`, hệ thống đánh dấu đủ điều kiện hoàn 100% tiền cọc và gửi thông báo xác nhận.
       - Nếu hủy **dưới 48 giờ**: Hiển thị cảnh báo mất tiền cọc theo quy định trước khi khách xác nhận hủy.

##### Task B3.2: Danh Sách Phòng Yêu Thích (Wishlist) (Ngày 33 – Ngày 35)
- **Thư mục làm việc:** `templates/customer/wishlist.html` (`CUST03`)
- **Các bước thực hiện:**
  1. Nút icon Trái tim trên mỗi thẻ phòng ở Trang chủ và Trang tìm kiếm: Click để Thêm/Xóa phòng yêu thích qua AJAX (`POST /api/customer/wishlist/toggle`).
  2. Trang Wishlist hiển thị danh sách các hạng phòng khách đã lưu kèm nút "Đặt ngay".

##### Task B3.3: Viết Đánh Giá Sau Lưu Trú & Tải Ảnh Cloudinary (Ngày 36 – Ngày 38)
- **Thư mục làm việc:** `templates/customer/write-review.html` (`CUST04`)
- **Các bước thực hiện:**
  1. Chỉ các đơn đặt phòng có trạng thái `CHECKED_OUT` mới xuất hiện nút "Viết đánh giá".
  2. Form đánh giá: Chấm điểm 1 đến 5 sao (sao tương tác hover đẹp mắt), viết nhận xét chi tiết, tải lên tối đa 3 ảnh trải nghiệm thực tế lên Cloudinary.
  3. Đánh giá được lưu vào bảng `reviews` với trạng thái `PENDING` chờ Admin duyệt hoặc tự động hiển thị trên `PUB05`.

---

### 👤 THÀNH VIÊN A (Admin Toàn Chuỗi, Báo Cáo Chuỗi & DevOps)

#### 🎯 Mục tiêu công việc trong Sprint 3:
Hoàn thiện Dashboard Admin toàn chuỗi, kiểm duyệt nội dung, tối ưu bảo mật và đóng gói ứng dụng.

#### 📝 Danh sách công việc (Tasks & Step-by-Step Guide):

##### Task A3.1: Dashboard Thống Kê Chuỗi & So Sánh Chi Nhánh (Ngày 29 – Ngày 33)
- **Thư mục làm việc:** `src/main/resources/templates/admin/`
- **Các bước thực hiện:**
  1. Viết `AdminReportController.java` (`/admin/reports` - `ADM05`).
  2. Bảng xếp hạng doanh thu giữa các chi nhánh: Chi nhánh nào kinh doanh tốt nhất, tỷ lệ đặt phòng trực tuyến vs. trực tiếp.
  3. Màn hình Kiểm duyệt đánh giá của khách hàng (`ADM06`): Cho phép Admin xem các nhận xét mới gửi, bấm "Phê duyệt" để công khai lên trang chủ hoặc "Ẩn" nếu chứa từ ngữ vi phạm.

##### Task A3.2: Đóng Gói Docker Compose & Tối Ưu Bảo Mật (Ngày 34 – Ngày 38)
- **Thư mục làm việc:** `docker/`, `Dockerfile`, `docker-compose.yml`
- **Các bước thực hiện:**
  1. Viết `Dockerfile` đa tầng (Multi-stage build) đóng gói file JAR ứng dụng Spring Boot nhẹ và tối ưu.
  2. Viết file `docker/docker-compose.yml` khởi chạy trọn gói:
     - 1 Container Cơ sở dữ liệu (PostgreSQL / MySQL) tự động nạp `schema.sql` và `seed_data.sql`.
     - 1 Container Ứng dụng UTEHotel Spring Boot.
     - Cấu hình biến môi trường qua `.env`.
  3. Rà soát bảo mật: Bật chống tấn công XSS, CSRF, kiểm tra chặt chẽ quyền truy cập URL theo Role (tránh tình trạng gõ URL trực tiếp vượt quyền).

---

## 2. Kế Hoạch Tuần Cuối (Ngày 39 – Ngày 42): Kiểm Thử E2E & Đóng Gói Nghiệm Thu

Trong 4 ngày cuối cùng, cả 4 thành viên tạm dừng viết tính năng mới và tập trung vào **chất lượng sản phẩm**:

### Ngày 39: Chạy Kiểm Thử Liên Hoàn Toàn Hệ Thống (End-to-End Testing)
Cả nhóm ngồi lại cùng nhau chạy qua 3 kịch bản lớn:
1. **Kịch bản Khách hàng:** Khách vãng lai dùng Chatbot hỏi phòng $\rightarrow$ Tìm kiếm phòng $\rightarrow$ Đăng ký tài khoản $\rightarrow$ Đặt phòng cọc PayOS thành công $\rightarrow$ Nhận email $\rightarrow$ Tra cứu đơn $\rightarrow$ Thêm phòng vào Wishlist.
2. **Kịch bản Lễ tân:** Lễ tân mở sơ đồ phòng Realtime $\rightarrow$ Thấy thông báo đơn cọc mới $\rightarrow$ Làm thủ tục Check-in gán phòng $P101$ $\rightarrow$ Ô phòng trên sơ đồ đổi sang Đỏ $\rightarrow$ Thêm 2 lon nước ngọt $\rightarrow$ Khách trả phòng, Check-out $\rightarrow$ In hóa đơn VAT $\rightarrow$ Ô phòng tự đổi sang Lam (đang dọn).
3. **Kịch bản Quản trị:** Admin vào xem báo cáo doanh thu toàn chuỗi tăng lên đúng số tiền vừa thanh toán $\rightarrow$ Khách viết đánh giá 5 sao $\rightarrow$ Admin duyệt đánh giá hiển thị lên web.

### Ngày 40: Chuẩn Bị Dữ Liệu Demo "Đẹp" (`seed_data.sql`)
- Tạo sẵn ít nhất 3 chi nhánh (Hồ Chí Minh, Đà Nẵng, Nha Trang).
- Mỗi chi nhánh có ít nhất 4 hạng phòng (Standard, Superior, Deluxe, Suite) kèm bộ ảnh thật sắc nét từ Unsplash/Cloudinary.
- Mỗi hạng phòng tạo sẵn 5 - 10 phòng cụ thể trải dài từ Tầng 1 đến Tầng 3.
- Tạo sẵn một số đơn đặt phòng mẫu ở các trạng thái khác nhau để sơ đồ phòng nhìn đầy đặn, trực quan.

### Ngày 41: Xuất Bản Báo Cáo & Sequence Diagrams
- Hoàn thiện tài liệu Báo cáo Word / PDF theo chuẩn đồ án môn học.
- Đưa các sơ đồ Sequence Diagram (từ `docs/UC_SPECIFICATIONS.md`) và ERD (từ `docs/ERD.md`) vào phụ lục báo cáo.

### Ngày 42: Tổng Duyệt Thuyết Trình (Dry-Run Presentation)
- Thiết kế Slide PowerPoint đẹp mắt, chia đều phần thuyết trình cho cả 4 bạn:
  - **Bạn A:** Trình bày Kiến trúc tổng thể, Công nghệ, Bảo mật & Quản trị chuỗi.
  - **Bạn B:** Trình bày Phân hệ Khách hàng, Thuật toán tìm kiếm & Cổng thanh toán PayOS.
  - **Bạn C:** Trình bày Nghiệp vụ Lễ tân, Màn hình Desktop Check-in/Check-out & WebSocket Realtime.
  - **Bạn D:** Trình bày Quản lý chi nhánh, Báo cáo biểu đồ Chart.js & Tính năng Chatbot AI.
- Tập dượt demo thực tế không quá 10 phút, tự tin bảo vệ trước hội đồng giảng viên.
