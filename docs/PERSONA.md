# Personas - Website Quản Lý Chuỗi Khách Sạn UTEHotel

Tài liệu mô tả các nhóm người dùng chính của hệ thống quản lý chuỗi khách sạn UTEHotel, dùng cho phân tích yêu cầu, thiết kế kiến trúc và hiện thực hóa tính năng hệ thống (Spring Boot, Thymeleaf, Bootstrap, JPA, JWT, WebSocket, Cloudinary).

---

## 1. Khách vãng lai (Guest)

### Persona A - Nam (Khách du lịch tự do trẻ tuổi)

- **Tên:** Nguyễn Hải Nam
- **Tuổi:** 24
- **Giới tính:** Nam
- **Nghề nghiệp:** Kỹ sư phần mềm / Freelancer
- **Hành vi:** Lướt web bằng điện thoại để tìm phòng nghỉ dưỡng kết hợp làm việc từ xa (workation), so sánh giá và phòng trống giữa các khách sạn trước khi quyết định đặt.
- **Goals:**
  - Tìm kiếm phòng nhanh chóng theo địa điểm chi nhánh, khoảng ngày đến/đi và mức giá mà không bắt buộc đăng nhập.
  - Xem bộ sưu tập hình ảnh phòng chất lượng cao, rõ nét, tải nhanh trên mobile (tối ưu qua Cloudinary).
  - Tra cứu chính xác tình trạng phòng còn trống theo thời gian thực (Room Availability).
  - Xem tiện nghi cụ thể (Wi-Fi tốc độ cao, bàn làm việc, ban công, máy lạnh).
  - Đăng ký tài khoản dễ dàng, xác thực nhanh chóng khi chọn được phòng ưng ý.
- **Pain Points:**
  - Bị ép buộc phải đăng nhập/đăng ký mới cho xem giá phòng hoặc xem chi tiết tiện nghi.
  - Web tải chậm, hình ảnh bị vỡ nét hoặc dung lượng quá nặng làm đơ trình duyệt điện thoại.
  - Thông tin phòng không rõ ràng, phòng hiển thị trên web nhưng thực tế đã hết chỗ.

### Persona B - Hương (Người tìm phòng cho gia đình / Chuyến đi công tác)

- **Tên:** Lê Thu Hương
- **Tuổi:** 35
- **Giới tính:** Nữ
- **Nghề nghiệp:** Nhân viên văn phòng
- **Hành vi:** Tìm kiếm phòng khách sạn trên máy tính công ty trong giờ nghỉ, cần thông tin chi tiết về vị trí chi nhánh, dịch vụ đi kèm và phản hồi từ khách cũ.
- **Goals:**
  - Tra cứu danh sách các chi nhánh UTEHotel ở các tỉnh/thành phố, xem địa chỉ cụ thể và hotline liên hệ.
  - Lọc phòng có sức chứa gia đình (2 người lớn, 1-2 trẻ em) hoặc có giường phụ.
  - Xem đánh giá, nhận xét thực tế (review, số sao) của các khách hàng đã từng lưu trú.
  - Chuyển đổi ngôn ngữ Tiếng Việt / Tiếng Anh linh hoạt.
- **Pain Points:**
  - Khó tìm thấy địa chỉ chính xác hoặc thông tin liên hệ của từng chi nhánh.
  - Không có bộ lọc theo số lượng người hoặc loại giường.
  - Không đọc được đánh giá thực tế của khách hàng trước đó.

---

## 2. Người dùng Web (User / Customer)

### Persona C - Tuấn (Doanh nhân / Khách công tác thường xuyên)

- **Tên:** Trần Anh Tuấn
- **Tuổi:** 32
- **Giới tính:** Nam
- **Nghề nghiệp:** Trưởng phòng Kinh doanh
- **Hành vi:** Đã có tài khoản thành viên, thường xuyên đặt phòng trước các chuyến công tác từ 1–2 tuần, sử dụng thanh toán online và cần xuất hóa đơn công tác.
- **Goals:**
  - Đăng nhập an toàn, tiện lợi (JWT HttpOnly cookie) và lưu phiên làm việc.
  - Đặt phòng trực tuyến nhanh gọn, chọn thêm các dịch vụ bổ sung (đưa đón sân bay, giặt ủi đồ công sở).
  - Thanh toán cọc trực tuyến an toàn, nhận xác nhận tức thì (PayOS / chuyển khoản ngân hàng).
  - Quản lý hồ sơ cá nhân: cập nhật số CCCD/Passport để rút ngắn thời gian làm thủ tục nhận phòng tại quầy lễ tân.
  - Tích lũy điểm để nâng hạng thành viên (VIP Rank: Standard, Silver, Gold, Platinum) hưởng chiết khấu tự động.
  - Xem lịch sử đặt phòng và tải hóa đơn điện tử chi tiết về thanh toán với công ty.
- **Pain Points:**
  - Thủ tục hủy phòng hoặc đổi ngày rườm rà, chính sách hoàn tiền cọc không minh bạch.
  - Không tải được hóa đơn chi tiết tách rõ tiền phòng và phí dịch vụ.
  - Hệ thống không tự động tính ưu đãi giảm giá theo cấp bậc thành viên khi đặt phòng.

### Persona D - Mai (Khách du lịch nghỉ dưỡng gia đình)

- **Tên:** Phạm Phương Mai
- **Tuổi:** 29
- **Giới tính:** Nữ
- **Nghề nghiệp:** Chuyên viên Marketing
- **Hành vi:** Thường xuyên lên kế hoạch du lịch cho gia đình vào dịp lễ hoặc mùa hè, quan tâm đến dịch vụ tiện ích, thích chụp ảnh và chia sẻ trải nghiệm.
- **Goals:**
  - Đặt nhiều phòng cùng lúc hoặc đặt phòng gia đình kèm suất ăn sáng buffet hàng ngày.
  - Lưu các phòng hoặc chi nhánh yêu thích vào danh sách Wishlist để theo dõi giá.
  - Nhận thông báo xác nhận và nhắc nhở ngày nhận phòng qua Email và chuông thông báo trên website.
  - Viết đánh giá, chấm điểm sao và tải ảnh thực tế sau khi hoàn thành kỳ nghỉ (trạng thái Checked-out).
  - Dễ dàng yêu cầu hủy phòng trực tuyến nếu lịch trình gia đình thay đổi đột xuất theo chính sách của khách sạn.
- **Pain Points:**
  - Phải gọi điện thoại nhiều lần để xác nhận đơn đặt phòng hoặc hỏi về tiền cọc.
  - Không thể chỉnh sửa thông tin yêu cầu đặc biệt (ví dụ: phòng tầng cao, giường đơn ghép) trên web.
  - Không nhận được thông báo kịp thời khi trạng thái đơn đặt thay đổi.

---

## 3. Người quản lý chi nhánh (Manager)

### Persona E - Hoàng (Quản lý chi nhánh khách sạn)

- **Tên:** Lê Huy Hoàng
- **Tuổi:** 38
- **Giới tính:** Nam
- **Nghề nghiệp:** Giám đốc Điều hành Chi nhánh UTEHotel Đà Nẵng
- **Hành vi:** Sử dụng laptop và tablet tại văn phòng chi nhánh để giám sát toàn bộ hoạt động vận hành phòng ốc, bảng giá, dịch vụ và nhân sự thuộc chi nhánh mình quản lý.
- **Goals:**
  - Theo dõi sơ đồ phòng trực quan thời gian thực (Room Matrix) cập nhật qua WebSocket: biết ngay phòng nào trống, phòng đang có khách, phòng bẩn cần dọn, phòng bảo trì.
  - Quản lý danh mục loại phòng, cấu hình số phòng vật lý và gán tiện nghi tương ứng của chi nhánh.
  - Tải lên và quản lý thư viện hình ảnh phòng chi nhánh trên Cloudinary (chọn ảnh đại diện, tối ưu hiển thị).
  - Thiết lập bảng giá linh hoạt theo thời điểm: mùa cao điểm, ngày lễ Tết, giá cuối tuần để tối ưu doanh thu.
  - Quản lý danh mục dịch vụ phục vụ tại chi nhánh (ăn uống, minibar, giặt ủi, tour).
  - Quản lý tài khoản nhân viên chi nhánh (Lễ tân, Buồng phòng), cấp lại mật khẩu hoặc khóa tài khoản khi nghỉ việc.
  - Xem báo cáo doanh thu chi nhánh, tỷ lệ lấp đầy phòng (Occupancy Rate) theo ngày/tuần/tháng bằng biểu đồ trực quan.
- **Pain Points:**
  - Thông tin giữa Lễ tân và Buồng phòng bị lệch pha: khách đến nhưng hệ thống chưa cập nhật phòng đã dọn xong.
  - Rủi ro bị đặt trùng phòng (Overbooking) nếu trạng thái phòng không được đồng bộ tức thời giữa online và tại quầy.
  - Phải tổng hợp báo cáo doanh thu và đối soát tiền cọc thủ công bằng file Excel cuối ngày mất nhiều thời gian.

---

## 4. Chủ quản lý toàn bộ khách sạn (Admin) - Duy nhất 1 Persona

### Persona F - Tuấn (Chủ chuỗi / Tổng quản trị viên hệ thống UTEHotel)

- **Tên:** Đặng Minh Tuấn
- **Tuổi:** 46
- **Giới tính:** Nam
- **Nghề nghiệp:** Chủ tịch HĐQT kiêm Tổng Giám đốc Chuỗi Khách sạn UTEHotel Group
- **Hành vi:** Sử dụng laptop cá nhân để giám sát vĩ mô tình hình kinh doanh toàn bộ chuỗi, đưa ra quyết định mở rộng chi nhánh và kiểm soát an ninh hệ thống.
- **Goals:**
  - Xem Executive Dashboard toàn chuỗi: tổng doanh thu toàn hệ thống, so sánh doanh thu và công suất phòng giữa các chi nhánh qua biểu đồ.
  - Mở mới chi nhánh khách sạn vào hệ thống (tên, mã chi nhánh, địa chỉ, hotline, ảnh Cloudinary) và bổ nhiệm Quản lý chi nhánh (`ROLE_MANAGER`).
  - Quản lý tập trung toàn bộ tài khoản trong hệ thống và phân quyền truy cập chặt chẽ (RBAC).
  - Thiết lập chính sách cấp bậc khách hàng VIP (Standard, Silver, Gold, Platinum) và tỷ lệ chiết khấu giảm giá thống nhất toàn chuỗi.
  - Quản lý danh mục tiện nghi chuẩn và danh mục nhóm dịch vụ mẫu dùng chung cho toàn hệ thống.
  - Kiểm duyệt, ẩn/xóa các đánh giá tiêu cực sai sự thật hoặc bình luận spam để bảo vệ uy tín thương hiệu.
  - Giám sát an toàn hệ thống, theo dõi nhật ký giao dịch thanh toán và hỗ trợ chuyển đổi linh hoạt cơ sở dữ liệu (PostgreSQL / MySQL / SQL Server) qua cấu hình hệ thống.
- **Pain Points:**
  - Dữ liệu giữa các chi nhánh bị phân mảnh, thiếu báo cáo tổng hợp thời gian thực để so sánh hiệu quả kinh doanh.
  - Mất nhiều thời gian khi mở rộng chi nhánh mới nếu hệ thống không hỗ trợ cấu hình đa chi nhánh linh hoạt.
  - Lo ngại rủi ro bảo mật tài khoản quản trị và sai lệch số liệu doanh thu tài chính nếu không có phân quyền và nhật ký kiểm toán rõ ràng.

---

## Tóm tắt nhóm người dùng

| Nhóm | Vai trò chính | Tính năng liên quan |
|---|---|---|
| **Guest (Khách vãng lai)** | Tìm kiếm, tra cứu chi nhánh, xem loại phòng, tiện nghi, kiểm tra phòng trống, xem review, hỏi Chatbot AI, tra cứu đơn theo mã, đăng ký/đăng nhập | Search API, multi-filter, branch & room view, availability check, review view, AI Chatbot, booking lookup, newsletter, register & JWT login |
| **User (Người dùng Web)** | Đặt phòng online, chọn dịch vụ, thanh toán cọc, quản lý lịch sử, đổi/hủy phòng, đánh giá, tích điểm VIP, hỏi Chatbot AI | Booking workflow, add-on services, online payment (PayOS VietQR), booking history & QR/PDF invoice, cancel & refund, review CRUD, wishlist, VIP ranking & loyalty points |
| **Manager (Quản lý chi nhánh)** | Quản lý phòng, sơ đồ phòng realtime, bảng giá mùa vụ, dịch vụ chi nhánh, nhân viên chi nhánh, xem doanh thu chi nhánh, phối hợp Lễ tân & Buồng phòng | Realtime room grid (WebSocket), room & room type CRUD, Cloudinary upload, price list rules, branch VIP override, staff management, branch revenue analytics, Front Office (`ROLE_RECEPTIONIST`) & Housekeeping (`ROLE_HOUSEKEEPER`) |
| **Admin (Chủ chuỗi / Quản trị viên)** | Quản trị chuỗi chi nhánh, tài khoản & phân quyền, chính sách VIP, kiểm duyệt review, báo cáo tài chính toàn chuỗi, giám sát hệ thống | Branch CRUD, global RBAC, VIP level policy, global amenities & service master, review moderation, chain-wide analytics, multi-DB profile config |

> **Lưu ý về phân quyền vận hành (RBAC):** Từ 4 nhóm Persona chính trên, hệ thống triển khai 5 vai trò bảo mật trong mã nguồn: `ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_RECEPTIONIST` (Lễ tân chi nhánh), `ROLE_HOUSEKEEPER` (Buồng phòng chi nhánh) và `ROLE_CUSTOMER`. Trong đó, Lễ tân và Buồng phòng là 2 vai trò tác nghiệp trực thuộc chi nhánh do Manager quản lý.
