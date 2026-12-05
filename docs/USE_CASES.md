# Use Case - Website Quản Lý Chuỗi Khách Sạn UTEHotel

Chuyển đổi các yêu cầu trong `requirements.md` thành Use Case theo quy trình chuẩn phân tích thiết kế phần mềm.

---

## 📌 Nguyên tắc chuyển đổi (Giải thích quy trình)

- **Một yêu cầu KHÔNG nhất thiết là một Use Case:** Nhiều yêu cầu chi tiết có thể được gộp vào 1 Use Case lớn hơn (ví dụ: yêu cầu "gán tiện nghi" và "cấu hình số phòng" được gộp vào Use Case "Quản lý phòng và loại phòng").
- **Chỉ FUNCTIONAL REQUIREMENT mới tạo thành Use Case:** Các yêu cầu phi chức năng (Non-Functional Requirements - REQ-035 đến REQ-041 như bảo mật JWT, tốc độ tải trang, WebSocket realtime, tương thích đa CSDL...) đóng vai trò là tiêu chí ràng buộc chất lượng của các Use Case, không tạo thành Use Case độc lập.

---

## Bước 1: Xác định Actor

### 1.1 Primary Actors (Vai trò khởi động Use Case)

Liệt kê từ cột "As a [vai trò]" trong các User Story của `REQUIREMENTS.md` và đối chiếu với `PERSONA.md` (4 nhóm Persona chính + 2 vai trò tác nghiệp chi nhánh trong RBAC):

| # | Actor | Mô tả | Nguồn truy vết |
|---|---|---|---|
| A1 | **Khách vãng lai (Guest)** | Người dùng chưa đăng nhập; tìm kiếm phòng, xem chi nhánh, tiện nghi, kiểm tra phòng trống, xem đánh giá, hỏi Chatbot AI, tra cứu đơn theo mã, đăng ký tài khoản | Persona A, Persona B |
| A2 | **Khách hàng thành viên (Customer / User)** | Người dùng đã đăng nhập (`ROLE_CUSTOMER`); đặt phòng online, thanh toán cọc, quản lý lịch sử, hủy phòng, đổi mật khẩu, viết đánh giá, tích điểm VIP, hỏi Chatbot AI | Persona C, Persona D |
| A3 | **Quản lý chi nhánh (Branch Manager)** | Nhân sự quản lý một chi nhánh cụ thể (`ROLE_MANAGER`); theo dõi sơ đồ phòng realtime, quản lý phòng, bảng giá mùa vụ, dịch vụ, chính sách VIP chi nhánh, nhân viên chi nhánh, báo cáo doanh thu chi nhánh và giám sát vận hành quầy | Persona E |
| A3a | **Lễ tân (Receptionist)** *(vai trò vận hành chi nhánh)* | Nhân sự quầy lễ tân chi nhánh (`ROLE_RECEPTIONIST`); theo dõi sơ đồ phòng realtime, đặt phòng tại quầy (Walk-in), check-in, ghi nhận dịch vụ phòng, check-out và xuất hóa đơn | Mở rộng từ Persona E (RBAC) |
| A3b | **Buồng phòng (Housekeeper)** *(vai trò vận hành chi nhánh)* | Nhân sự buồng phòng chi nhánh (`ROLE_HOUSEKEEPER`); theo dõi danh sách phòng cần dọn và xác nhận hoàn tất dọn phòng realtime (`/housekeeping/dashboard`) | Mở rộng từ Persona E (RBAC) |
| A4 | **Chủ chuỗi / Quản trị viên (Admin)** | Người quản trị cấp cao nhất (`ROLE_ADMIN`); mở mới chi nhánh, quản lý tài khoản & phân quyền toàn hệ thống, cấu hình chính sách VIP toàn chuỗi, kiểm duyệt đánh giá, xem báo cáo tài chính toàn chuỗi | Persona F |

### 1.2 Secondary Actors (Hệ thống bên ngoài tương tác)

Hệ thống bên thứ ba tương tác mang ý nghĩa nghiệp vụ (dùng tên gọi chung theo vai trò dịch vụ):

| # | Actor | Mô tả | Tương tác với Use Case |
|---|---|---|---|
| S1 | **Dịch vụ Email (Email Service)** | Hệ thống gửi thư điện tử tự động (email xác nhận tài khoản, xác nhận đặt phòng kèm QR, mã OTP khôi phục mật khẩu, thông báo hủy phòng) | Tương tác qua sub-UC `Gửi email thông báo` («include» từ UC01, UC04, UC09, UC14) |
| S2 | **Cổng thanh toán (Payment Gateway)** | Hệ thống xử lý giao dịch thanh toán trực tuyến (tạo mã QR, tiếp nhận thanh toán cọc 50%, gửi Webhook đối soát giao dịch) | Tương tác trực tiếp với `UC10: Thanh toán cọc trực tuyến` |
| S3 | **Dịch vụ lưu trữ đám mây (Cloud Storage)** | Hệ thống lưu trữ và tối ưu hóa hình ảnh đám mây qua CDN (ảnh đại diện chi nhánh, ảnh phòng, avatar người dùng, ảnh bài đánh giá; có fallback lưu cục bộ khi dev/test) | Tương tác qua sub-UC `Tải lên hình ảnh` («include» từ UC11, UC15, UC18, UC24) |
| S4 | **Dịch vụ AI (AI Service)** | Dịch vụ mô hình ngôn ngữ lớn hỗ trợ tư vấn phòng trống, giải đáp chính sách khách sạn và gợi ý đặt phòng tự nhiên | Tương tác trực tiếp với `UC35: Tư vấn đặt phòng qua Chatbot AI` |

### 1.3 Phân loại Actor

- **Primary Actors (4 nhóm chính + 2 vai trò vận hành chi nhánh):** Khách vãng lai, Khách hàng thành viên, Quản lý chi nhánh *(cùng Lễ tân, Buồng phòng)*, Chủ chuỗi / Quản trị viên.
- **Secondary Actors:** Dịch vụ Email (Email Service), Cổng thanh toán (Payment Gateway), Dịch vụ lưu trữ đám mây (Cloud Storage), Dịch vụ AI (AI Service).

### 1.4 Quyết định: "Cơ sở dữ liệu nội bộ" có phải là Actor không?

**Không.** Cơ sở dữ liệu nội bộ (PostgreSQL / MySQL / SQL Server) **không được** xem là một Actor trong sơ đồ Use Case. Lý do:
- **Actor phải nằm NGOÀI ranh giới hệ thống:** CSDL là thành phần lưu trữ nội bộ (internal component) nằm bên trong ranh giới hệ thống cần xây dựng.
- **Actor là thực thể ở mức nghiệp vụ (Business-level):** CSDL là chi tiết cài đặt kỹ thuật (implementation detail); nó không chủ động "khởi động" hành vi nghiệp vụ, cũng không phải đối tượng thụ hưởng giá trị nghiệp vụ cuối cùng.
- ➜ **Kết luận:** Giữ **Email Service**, **Payment Gateway**, **Cloud Storage** làm Secondary Actors (các hệ thống bên ngoài độc lập có API/giao thức riêng). Tuyệt đối **không** đưa CSDL nội bộ vào sơ đồ Use Case.

---

## Bước 2: Trích xuất Use Case

Với mỗi yêu cầu Functional (REQ-001 → REQ-034), xác định mục tiêu nghiệp vụ độc lập hoặc gộp các chi tiết nghiệp vụ liên quan:

| REQ | Mục tiêu nghiệp vụ | Phân loại | Use Case trích xuất | Ghi chú xử lý |
|---|---|---|---|---|
| REQ-001 | Đăng ký tài khoản thành viên | Độc lập | **UC01: Đăng ký tài khoản** | «include» UC31 (Gửi email) |
| REQ-002 | Đăng nhập hệ thống | Độc lập | **UC02: Đăng nhập** | Dùng chung cho cả 4 vai trò |
| REQ-003 | Đăng xuất khỏi hệ thống | Độc lập | **UC03: Đăng xuất** | Xóa phiên và cookie bảo mật |
| REQ-004 | Khôi phục mật khẩu qua email | Độc lập | **UC04: Khôi phục mật khẩu** | «include» UC31 (Gửi email) |
| REQ-005 | Tìm kiếm và lọc phòng trống | Độc lập | **UC05: Tìm kiếm phòng** | Bộ lọc theo ngày, chi nhánh, giá |
| REQ-006 | Xem danh sách & chi tiết chi nhánh | Độc lập | **UC06: Xem thông tin chi nhánh** | Danh sách và trang chi tiết chi nhánh |
| REQ-007 | Xem chi tiết loại phòng & tiện nghi | Độc lập | **UC07: Xem chi tiết loại phòng** | Bao gồm tiện nghi, ảnh và giá niêm yết |
| REQ-008 | Xem đánh giá & nhận xét phòng | Chi tiết | **UC08: Xem đánh giá phòng** | «extend» từ UC07 (mở rộng khi xem phòng) |
| REQ-009 | Chuyển đổi đa ngôn ngữ | Chi tiết | → Gộp vào UC05, UC06, UC07 | Thuộc tính giao diện người dùng (i18n) |
| REQ-010 | Đặt phòng trực tuyến | Độc lập | **UC09: Đặt phòng trực tuyến** | «include» UC10, «include» UC31 |
| REQ-011 | Thanh toán cọc trực tuyến | Độc lập | **UC10: Thanh toán cọc trực tuyến** | Tương tác Secondary Actor: Payment Gateway |
| REQ-012 | Quản lý hồ sơ cá nhân | Độc lập | **UC11: Quản lý hồ sơ cá nhân** | «include» UC30 (Tải ảnh avatar) |
| REQ-013 | Đổi mật khẩu tài khoản | Độc lập | **UC12: Đổi mật khẩu** | Chức năng người dùng đã đăng nhập |
| REQ-014 | Quản lý lịch sử đặt phòng & hóa đơn | Độc lập | **UC13: Quản lý lịch sử đặt phòng** | Xem danh sách đơn và tải hóa đơn PDF |
| REQ-015 | Hủy đặt phòng trực tuyến | Chi tiết | **UC14: Hủy đặt phòng** | «extend» từ UC13 (thực hiện trên đơn cụ thể) |
| REQ-016 | Đánh giá sau lưu trú kèm ảnh | Độc lập | **UC15: Đánh giá và phản hồi** | «include» UC30 (Tải ảnh chụp thực tế) |
| REQ-017 | Tích lũy điểm VIP & chiết khấu | Chi tiết | → Gộp vào UC09 & UC11 | Logic tự động tính chiết khấu khi đặt |
| REQ-018 | Quản lý phòng yêu thích (Wishlist) | Chi tiết | **UC16: Quản lý phòng yêu thích** | «extend» từ UC07 |
| REQ-019 | Nhận thông báo realtime & email | Chi tiết | → Gộp vào UC09, UC10, UC14 | Thông qua UC31 (Gửi email) & WebSocket |
| REQ-020 | Sơ đồ phòng tương tác thời gian thực | Độc lập | **UC17: Theo dõi sơ đồ phòng thời gian thực** | Lưới phòng realtime cho Manager |
| REQ-021 | Quản lý loại phòng & phòng vật lý | Độc lập | **UC18: Quản lý phòng và loại phòng** | Bao gồm CRUD loại phòng và phòng vật lý |
| REQ-022 | Gán tiện nghi cho loại phòng | Chi tiết | → Gộp vào UC18 | Bước cấu hình tiện nghi cho loại phòng |
| REQ-023 | Tải lên hình ảnh phòng | Chi tiết | → Tách thành UC30 (Sub-UC) | «include» từ UC18 |
| REQ-024 | Thiết lập bảng giá phòng linh hoạt | Độc lập | **UC19: Quản lý bảng giá phòng** | Tạo gói giá theo mùa vụ, lễ Tết |
| REQ-025 | Quản lý dịch vụ chi nhánh | Độc lập | **UC20: Quản lý dịch vụ chi nhánh** | CRUD dịch vụ và đơn giá của chi nhánh |
| REQ-026 | Quản lý nhân viên chi nhánh | Độc lập | **UC21: Quản lý nhân viên chi nhánh** | Tạo và quản lý tài khoản lễ tân, buồng phòng |
| REQ-027 | Báo cáo doanh thu chi nhánh | Độc lập | **UC22: Xem báo cáo doanh thu chi nhánh** | Thống kê doanh thu và tỷ lệ lấp đầy |
| REQ-028 | Executive Dashboard toàn chuỗi | Độc lập | **UC23: Xem báo cáo tổng quan toàn chuỗi** | Dashboard điều hành vĩ mô cho Admin |
| REQ-029 | Quản lý chuỗi chi nhánh | Độc lập | **UC24: Quản lý chi nhánh** | CRUD chi nhánh, «include» UC30 |
| REQ-030 | Quản trị tài khoản toàn hệ thống & RBAC | Độc lập | **UC25: Quản trị tài khoản và phân quyền** | Quản lý người dùng, gán role và chi nhánh |
| REQ-031 | Thiết lập chính sách cấp bậc VIP | Độc lập | **UC26: Thiết lập chính sách VIP** | Cấu hình mức chi tiêu và % chiết khấu |
| REQ-032 | Quản lý danh mục dùng chung toàn chuỗi | Độc lập | **UC27: Quản lý danh mục dùng chung** | Quản lý tiện nghi chuẩn và nhóm dịch vụ mẫu |
| REQ-033 | Kiểm duyệt đánh giá khách hàng | Độc lập | **UC28: Kiểm duyệt đánh giá** | Ẩn/xóa review vi phạm tiêu chuẩn |
| REQ-034 | Báo cáo tài chính & so sánh toàn chuỗi | Độc lập | **UC29: Xem báo cáo tài chính toàn chuỗi** | So sánh doanh số đa chi nhánh, xuất Excel |
| - | Tải lên hình ảnh (Dùng chung) | Chi tiết | **UC30: Tải lên hình ảnh *(sub-UC)*** | Tương tác Secondary Actor: Cloud Storage |
| - | Gửi email thông báo (Dùng chung) | Chi tiết | **UC31: Gửi email thông báo *(sub-UC)*** | Tương tác Secondary Actor: Email Service |
| REQ-042 | Đặt phòng tại quầy & Thực hiện check-in | Độc lập | **UC32: Đặt phòng tại quầy & Thực hiện check-in** | Walk-in (`/reception/walk-in`) và Check-in (`/reception/check-in/{id}`) |
| REQ-042 | Ghi nhận dịch vụ phát sinh tại phòng | Độc lập | **UC33: Ghi nhận dịch vụ phòng** | Ghi nhận minibar, giặt ủi, ăn uống trong lúc lưu trú |
| REQ-042 | Check-out, quyết toán & in hóa đơn | Độc lập | **UC34: Thực hiện check-out và quyết toán** | Tổng hợp tiền phòng + dịch vụ + VAT - ưu đãi/cọc và in hóa đơn |
| REQ-043 | Tư vấn phòng & chính sách qua Chatbot AI | Độc lập | **UC35: Tư vấn đặt phòng qua Chatbot AI** | Tương tác Secondary Actor: AI Service (`ChatbotGuardrail` + gợi ý phòng) |
| REQ-044 | Đăng ký nhận bản tin khuyến mãi | Chi tiết | → Gộp vào UC06 (Trang công khai) | Form đăng ký nhanh ở Footer (`newsletter_subscribers`) |

---

### Danh sách Use Case tổng hợp (35 Use Cases — Mã Chuẩn Toàn Dự Án)

| ID | Tên Use Case | Primary Actor | Secondary Actor |
|---|---|---|---|
| **UC01** | Đăng ký tài khoản | Khách vãng lai | Dịch vụ Email (qua UC31) |
| **UC02** | Đăng nhập | Khách vãng lai, Khách hàng, Quản lý chi nhánh, Lễ tân, Buồng phòng, Quản trị viên | - |
| **UC03** | Đăng xuất | Khách hàng, Quản lý chi nhánh, Lễ tân, Buồng phòng, Quản trị viên | - |
| **UC04** | Khôi phục mật khẩu | Khách vãng lai, Khách hàng | Dịch vụ Email (qua UC31) |
| **UC05** | Tìm kiếm phòng | Khách vãng lai, Khách hàng | - |
| **UC06** | Xem thông tin chi nhánh | Khách vãng lai, Khách hàng | - |
| **UC07** | Xem chi tiết loại phòng | Khách vãng lai, Khách hàng | - |
| **UC08** | Xem đánh giá phòng *(extend UC07)* | Khách vãng lai, Khách hàng | - |
| **UC09** | Đặt phòng trực tuyến | Khách hàng thành viên, Khách vãng lai | Dịch vụ Email (qua UC31) |
| **UC10** | Thanh toán cọc trực tuyến | Khách hàng thành viên, Khách vãng lai | Cổng thanh toán |
| **UC11** | Quản lý hồ sơ cá nhân | Khách hàng thành viên, Nhân sự | Dịch vụ lưu trữ đám mây (qua UC30) |
| **UC12** | Đổi mật khẩu | Khách hàng, Quản lý chi nhánh, Lễ tân, Buồng phòng, Quản trị viên | - |
| **UC13** | Quản lý lịch sử đặt phòng & Tra cứu đơn | Khách hàng thành viên, Khách vãng lai | - |
| **UC14** | Hủy đặt phòng *(extend UC13)* | Khách hàng thành viên | Dịch vụ Email (qua UC31) |
| **UC15** | Đánh giá và phản hồi | Khách hàng thành viên | Dịch vụ lưu trữ đám mây (qua UC30) |
| **UC16** | Quản lý phòng yêu thích *(extend UC07)* | Khách hàng thành viên | - |
| **UC17** | Theo dõi sơ đồ phòng thời gian thực & dọn phòng | Quản lý chi nhánh, Lễ tân, Buồng phòng | - |
| **UC18** | Quản lý phòng và loại phòng | Quản lý chi nhánh | Dịch vụ lưu trữ đám mây (qua UC30) |
| **UC19** | Quản lý bảng giá phòng | Quản lý chi nhánh | - |
| **UC20** | Quản lý dịch vụ chi nhánh | Quản lý chi nhánh | - |
| **UC21** | Quản lý nhân viên chi nhánh | Quản lý chi nhánh | - |
| **UC22** | Xem báo cáo doanh thu chi nhánh | Quản lý chi nhánh | - |
| **UC23** | Xem báo cáo tổng quan toàn chuỗi | Chủ chuỗi / Quản trị viên | - |
| **UC24** | Quản lý chi nhánh | Chủ chuỗi / Quản trị viên | Dịch vụ lưu trữ đám mây (qua UC30) |
| **UC25** | Quản trị tài khoản và phân quyền | Chủ chuỗi / Quản trị viên | Dịch vụ Email (qua UC31) |
| **UC26** | Thiết lập chính sách VIP | Chủ chuỗi / Quản trị viên, Quản lý chi nhánh | - |
| **UC27** | Quản lý danh mục dùng chung | Chủ chuỗi / Quản trị viên | - |
| **UC28** | Kiểm duyệt đánh giá | Chủ chuỗi / Quản trị viên | - |
| **UC29** | Xem báo cáo tài chính toàn chuỗi | Chủ chuỗi / Quản trị viên | - |
| **UC30** | Tải lên hình ảnh *(sub-UC)* | Quản lý chi nhánh, Quản trị viên, Khách hàng | Dịch vụ lưu trữ đám mây |
| **UC31** | Gửi email thông báo *(sub-UC)* | Hệ thống | Dịch vụ Email |
| **UC32** | Đặt phòng tại quầy & Thực hiện check-in | Lễ tân, Quản lý chi nhánh | - |
| **UC33** | Ghi nhận dịch vụ phòng | Lễ tân, Quản lý chi nhánh | - |
| **UC34** | Thực hiện check-out và quyết toán | Lễ tân, Quản lý chi nhánh | - |
| **UC35** | Tư vấn đặt phòng qua Chatbot AI | Khách vãng lai, Khách hàng thành viên | Dịch vụ AI |

---

## Bước 3: Mapping Actor ↔ Use Case

### 3.1 Mapping theo Actor

| Actor | Danh sách Use Case khởi động (Primary Actor) |
|---|---|
| **Khách vãng lai (Guest)** | UC01, UC02, UC04, UC05, UC06, UC07, UC08, UC09, UC10, UC13 (tra cứu mã), UC35 |
| **Khách hàng thành viên (Customer)** | UC02, UC03, UC04, UC05, UC06, UC07, UC08, UC09, UC10, UC11, UC12, UC13, UC14, UC15, UC16, UC35 |
| **Quản lý chi nhánh (Manager)** | UC02, UC03, UC11, UC12, UC17, UC18, UC19, UC20, UC21, UC22, UC26 (override chi nhánh), UC32, UC33, UC34 |
| **Lễ tân (Receptionist)** | UC02, UC03, UC11, UC12, UC17, UC32, UC33, UC34 |
| **Buồng phòng (Housekeeper)** | UC02, UC03, UC11, UC12, UC17 (dọn phòng) |
| **Chủ chuỗi / Quản trị viên (Admin)** | UC02, UC03, UC11, UC12, UC23, UC24, UC25, UC26, UC27, UC28, UC29 |

### 3.2 Quan hệ Include / Extend giữa các Use Case

- **UC01 «include» UC31:** Đăng ký tài khoản bao gồm hành động gửi email xác thực tài khoản.
- **UC04 «include» UC31:** Khôi phục mật khẩu bao gồm gửi email chứa mã OTP/liên kết đặt lại mật khẩu.
- **UC09 «include» UC10:** Đặt phòng trực tuyến bao gồm bước thanh toán cọc trực tuyến (50%, giữ chỗ 15 phút) để xác nhận đơn đặt.
- **UC09 «include» UC31:** Đặt phòng trực tuyến bao gồm gửi email xác nhận đặt phòng kèm mã QR.
- **UC14 «include» UC31:** Hủy đặt phòng bao gồm gửi email xác nhận hủy và thông tin hoàn cọc (nếu đủ điều kiện trước 48h).
- **UC11 «include» UC30:** Quản lý hồ sơ cá nhân bao gồm tải lên ảnh đại diện cá nhân (avatar).
- **UC15 «include» UC30:** Đánh giá sau lưu trú bao gồm tải lên hình ảnh chụp thực tế.
- **UC18 «include» UC30:** Quản lý phòng và loại phòng bao gồm tải lên bộ sưu tập ảnh phòng.
- **UC24 «include» UC30:** Quản lý chi nhánh bao gồm tải lên ảnh đại diện chi nhánh.
- **UC08 «extend» UC07:** Xem đánh giá là bước mở rộng tùy chọn khi khách hàng đang xem chi tiết loại phòng.
- **UC14 «extend» UC13:** Hủy đặt phòng là hành vi mở rộng phát sinh từ danh sách quản lý lịch sử đặt phòng.
- **UC16 «extend» UC07:** Lưu phòng yêu thích (Wishlist) là hành vi mở rộng tùy chọn khi đang xem chi tiết phòng.

---

## Sơ đồ Use Case Tổng Thể (Mermaid Diagram)

Dưới đây là khung sườn sơ đồ Use Case bằng mã Mermaid tiêu chuẩn bao quát đủ **35 Use Cases (`UC01`–`UC35`)** để nhóm tham khảo và vẽ chuẩn hóa trên công cụ thiết kế (draw.io):

```mermaid
flowchart LR
    classDef actor fill:none,stroke:none,color:#000,font-weight:bold;
    classDef uc fill:#F5DEB3,stroke:#000,color:#000;

    subgraph SYS["HỆ THỐNG QUẢN LÝ CHUỖI KHÁCH SẠN UTEHOTEL"]
        %% Nhóm Xác thực & Tài khoản chung
        UC01(["UC01: Đăng ký tài khoản"]):::uc
        UC02(["UC02: Đăng nhập"]):::uc
        UC03(["UC03: Đăng xuất"]):::uc
        UC04(["UC04: Khôi phục mật khẩu"]):::uc
        UC12(["UC12: Đổi mật khẩu"]):::uc

        %% Nhóm Tra cứu & Xem thông tin công khai + AI Chatbot
        UC05(["UC05: Tìm kiếm phòng"]):::uc
        UC06(["UC06: Xem thông tin chi nhánh"]):::uc
        UC07(["UC07: Xem chi tiết loại phòng"]):::uc
        UC08(["UC08: Xem đánh giá phòng"]):::uc
        UC35(["UC35: Tư vấn qua Chatbot AI"]):::uc

        %% Nhóm Nghiệp vụ Khách hàng
        UC09(["UC09: Đặt phòng trực tuyến"]):::uc
        UC10(["UC10: Thanh toán cọc trực tuyến"]):::uc
        UC11(["UC11: Quản lý hồ sơ cá nhân"]):::uc
        UC13(["UC13: Lịch sử & Tra cứu đơn"]):::uc
        UC14(["UC14: Hủy đặt phòng"]):::uc
        UC15(["UC15: Đánh giá và phản hồi"]):::uc
        UC16(["UC16: Quản lý phòng yêu thích"]):::uc

        %% Nhóm Vận hành Lễ tân & Buồng phòng
        UC17(["UC17: Sơ đồ phòng realtime & dọn phòng"]):::uc
        UC32(["UC32: Walk-in & Thực hiện check-in"]):::uc
        UC33(["UC33: Ghi nhận dịch vụ phòng"]):::uc
        UC34(["UC34: Check-out và quyết toán"]):::uc

        %% Nhóm Nghiệp vụ Quản lý chi nhánh
        UC18(["UC18: Quản lý phòng và loại phòng"]):::uc
        UC19(["UC19: Quản lý bảng giá phòng"]):::uc
        UC20(["UC20: Quản lý dịch vụ chi nhánh"]):::uc
        UC21(["UC21: Quản lý nhân viên chi nhánh"]):::uc
        UC22(["UC22: Xem báo cáo doanh thu chi nhánh"]):::uc

        %% Nhóm Nghiệp vụ Chủ chuỗi / Admin
        UC23(["UC23: Xem báo cáo tổng quan toàn chuỗi"]):::uc
        UC24(["UC24: Quản lý chi nhánh"]):::uc
        UC25(["UC25: Quản trị tài khoản và phân quyền"]):::uc
        UC26(["UC26: Thiết lập chính sách VIP"]):::uc
        UC27(["UC27: Quản lý danh mục dùng chung"]):::uc
        UC28(["UC28: Kiểm duyệt đánh giá"]):::uc
        UC29(["UC29: Xem báo cáo tài chính toàn chuỗi"]):::uc

        %% Sub-Use Cases kết nối hệ thống ngoài
        UC30(["UC30: Tải lên hình ảnh"]):::uc
        UC31(["UC31: Gửi email thông báo"]):::uc
    end

    %% Primary Actors
    Guest["👤 Khách vãng lai"]:::actor
    Customer["👤 Khách hàng thành viên"]:::actor
    Receptionist["🛎️ Lễ tân chi nhánh"]:::actor
    Housekeeper["🧹 Buồng phòng"]:::actor
    Manager["👔 Quản lý chi nhánh"]:::actor
    Admin["👑 Chủ chuỗi / Admin"]:::actor

    %% Secondary Actors
    EmailSvc["📨 Dịch vụ Email (Email Service)"]:::actor
    PayGateway["💳 Cổng thanh toán (Payment Gateway)"]:::actor
    CloudStorage["☁️ Dịch vụ lưu trữ (Cloud Storage)"]:::actor
    AISvc["🤖 Dịch vụ AI (AI Service)"]:::actor

    %% Liên kết Khách vãng lai
    Guest --- UC01
    Guest --- UC02
    Guest --- UC04
    Guest --- UC05
    Guest --- UC06
    Guest --- UC07
    Guest --- UC09
    Guest --- UC13
    Guest --- UC35

    %% Liên kết Khách hàng
    Customer --- UC02
    Customer --- UC03
    Customer --- UC04
    Customer --- UC05
    Customer --- UC06
    Customer --- UC07
    Customer --- UC09
    Customer --- UC10
    Customer --- UC11
    Customer --- UC12
    Customer --- UC13
    Customer --- UC15
    Customer --- UC35

    %% Liên kết Lễ tân & Buồng phòng
    Receptionist --- UC02
    Receptionist --- UC03
    Receptionist --- UC17
    Receptionist --- UC32
    Receptionist --- UC33
    Receptionist --- UC34
    Housekeeper --- UC02
    Housekeeper --- UC03
    Housekeeper --- UC17

    %% Liên kết Quản lý chi nhánh
    Manager --- UC02
    Manager --- UC03
    Manager --- UC12
    Manager --- UC17
    Manager --- UC18
    Manager --- UC19
    Manager --- UC20
    Manager --- UC21
    Manager --- UC22
    Manager --- UC26
    Manager --- UC32
    Manager --- UC33
    Manager --- UC34

    %% Liên kết Admin
    Admin --- UC02
    Admin --- UC03
    Admin --- UC12
    Admin --- UC23
    Admin --- UC24
    Admin --- UC25
    Admin --- UC26
    Admin --- UC27
    Admin --- UC28
    Admin --- UC29

    %% Liên kết Secondary Actors
    EmailSvc --- UC31
    PayGateway --- UC10
    CloudStorage --- UC30
    AISvc --- UC35

    %% Quan hệ Include
    UC01 -.->|"«include»"| UC31
    UC04 -.->|"«include»"| UC31
    UC09 -.->|"«include»"| UC10
    UC09 -.->|"«include»"| UC31
    UC14 -.->|"«include»"| UC31
    UC11 -.->|"«include»"| UC30
    UC15 -.->|"«include»"| UC30
    UC18 -.->|"«include»"| UC30
    UC24 -.->|"«include»"| UC30

    %% Quan hệ Extend
    UC08 -.->|"«extend»"| UC07
    UC14 -.->|"«extend»"| UC13
    UC16 -.->|"«extend»"| UC07
```
