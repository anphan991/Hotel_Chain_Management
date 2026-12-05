# Use Case Specifications - Website Quản Lý Chuỗi Khách Sạn UTEHotel

Đặc tả chi tiết từng Use Case trong `USE_CASES.md` theo **cấu trúc chuẩn 12 trường**.

**Cấu trúc 12 trường:**
1. **Use Case ID:** Mã định danh duy nhất (UC01, UC02...)
2. **Tên Use Case:** Tên theo quy ước Động từ + Danh từ
3. **Mô tả ngắn:** 1-2 câu tóm tắt mục đích nghiệp vụ của Use Case
4. **Actor chính:** Actor khởi động Use Case (1 actor)
5. **Actor phụ:** Các actor hỗ trợ (hệ thống bên ngoài, người khác)
6. **Pre-condition:** Điều kiện hệ thống PHẢI thỏa mãn TRƯỚC khi Use Case bắt đầu
7. **Trigger:** Sự kiện kích hoạt Use Case (click nút, chọn menu...)
8. **Main Flow:** Kịch bản khi mọi thứ diễn ra suôn sẻ (happy path)
9. **Alternative Flow:** Các trường hợp rẽ nhánh khác happy path nhưng vẫn hoàn tất Use Case
10. **Exception Flow:** Các lỗi, sự cố hoặc điều kiện ngoại lệ làm Use Case không hoàn tất
11. **Post-condition:** Trạng thái hệ thống SAU khi Use Case kết thúc thành công
12. **NFR liên quan:** Các yêu cầu phi chức năng áp dụng (tham chiếu mã REQ trong `requirements.md`)

> Quy ước: Các quan hệ `«include»`/`«extend»` tham chiếu Use Case liên quan; mã `REQ-xxx` tham chiếu yêu cầu tương ứng trong `requirements.md`.

---

## UC01 - Đăng ký tài khoản

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC01 |
| 2 | **Tên Use Case** | Đăng ký tài khoản |
| 3 | **Mô tả ngắn** | Khách vãng lai tạo tài khoản thành viên mới trong hệ thống để thực hiện đặt phòng và quản lý thông tin cá nhân. |
| 4 | **Actor chính** | Khách vãng lai (Guest) |
| 5 | **Actor phụ** | Dịch vụ Email (Email Service) |
| 6 | **Pre-condition** | Người dùng chưa đăng nhập; email và tên đăng nhập chưa tồn tại trong hệ thống. |
| 7 | **Trigger** | Người dùng nhấn nút "Đăng ký" tại trang `/register`. |
| 8 | **Main Flow** | 1. Người dùng mở trang đăng ký tài khoản.<br>2. Nhập họ tên, email, số điện thoại, tên đăng nhập và mật khẩu.<br>3. Hệ thống kiểm tra tính hợp lệ của dữ liệu đầu vào.<br>4. Hệ thống mã hóa mật khẩu bằng thuật toán BCrypt và tạo bản ghi tài khoản mới với vai trò `ROLE_CUSTOMER`.<br>5. Hệ thống gửi email xác nhận tài khoản (`«include»` UC31).<br>6. Hệ thống hiển thị thông báo đăng ký thành công và chuyển hướng đến trang đăng nhập. |
| 9 | **Alternative Flow** | 2a. Người dùng đã có tài khoản -> nhấn "Đăng nhập ngay" -> chuyển đến trang đăng nhập `/login`. |
| 10 | **Exception Flow** | 3a. Định dạng email không hợp lệ hoặc mật khẩu dưới 6 ký tự -> hiển thị thông báo lỗi kiểm thực dữ liệu (Validation Error).<br>4a. Tên đăng nhập hoặc email đã được sử dụng -> hiển thị thông báo lỗi trùng lặp (409 Conflict) và yêu cầu nhập thông tin khác. |
| 11 | **Post-condition** | Bản ghi tài khoản mới được lưu trong bảng `accounts` ở trạng thái kích hoạt (`is_active = true`); thông tin khách hàng được khởi tạo trong bảng `customers`. |
| 12 | **NFR liên quan** | REQ-036 (Security), REQ-040 (Usability) |

---

## UC02 - Đăng nhập

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC02 |
| 2 | **Tên Use Case** | Đăng nhập |
| 3 | **Mô tả ngắn** | Người dùng xác thực danh tính để truy cập vào các tính năng và dữ liệu tương ứng với vai trò được phân quyền. |
| 4 | **Actor chính** | Khách vãng lai, Khách hàng thành viên, Quản lý chi nhánh, Lễ tân, Buồng phòng, Chủ chuỗi / Admin |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Người dùng đã có tài khoản trong hệ thống ở trạng thái hoạt động (`is_active = true`); chưa có phiên đăng nhập hợp lệ. |
| 7 | **Trigger** | Người dùng nhấn nút "Đăng nhập" tại form đăng nhập `/login`. |
| 8 | **Main Flow** | 1. Người dùng nhập tên đăng nhập (hoặc email) và mật khẩu.<br>2. Hệ thống kiểm tra thông tin xác thực với cơ sở dữ liệu.<br>3. Hệ thống sinh mã JWT token và lưu vào HttpOnly Cookie `ACCESS_TOKEN` an toàn trên trình duyệt.<br>4. Hệ thống nhận diện vai trò và điều hướng người dùng đến trang làm việc phù hợp (`ROLE_CUSTOMER` -> `/`, `ROLE_RECEPTIONIST` -> `/reception/dashboard`, `ROLE_HOUSEKEEPER` -> `/housekeeping/dashboard`, `ROLE_MANAGER` -> `/manager/rooms`, `ROLE_ADMIN` -> `/admin/accounts`). |
| 9 | **Alternative Flow** | 1a. Người dùng chọn tùy chọn "Ghi nhớ đăng nhập" -> Cookie JWT được thiết lập thời hạn lưu trữ dài hơn (7 ngày thay vì 24 giờ). |
| 10 | **Exception Flow** | 2a. Tên đăng nhập hoặc mật khẩu không chính xác -> hiển thị thông báo lỗi "Thông tin đăng nhập không hợp lệ" (401 Unauthorized).<br>2b. Tài khoản đang bị tạm khóa (`is_active = false`) -> hiển thị thông báo tài khoản bị vô hiệu hóa và từ chối truy cập. |
| 11 | **Post-condition** | Phiên đăng nhập được thiết lập; SecurityContext chứa thông tin xác thực và danh sách quyền hạn của người dùng. |
| 12 | **NFR liên quan** | REQ-036 (Security JWT), REQ-035 (Performance) |

---

## UC03 - Đăng xuất

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC03 |
| 2 | **Tên Use Case** | Đăng xuất |
| 3 | **Mô tả ngắn** | Người dùng chủ động kết thúc phiên làm việc hiện tại để bảo mật tài khoản. |
| 4 | **Actor chính** | Khách hàng thành viên, Quản lý chi nhánh, Chủ chuỗi / Admin |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Người dùng đang có phiên đăng nhập hợp lệ trong hệ thống. |
| 7 | **Trigger** | Người dùng nhấn nút "Đăng xuất" trên thanh điều hướng hoặc menu cá nhân. |
| 8 | **Main Flow** | 1. Người dùng chọn hành động Đăng xuất.<br>2. Hệ thống xóa HttpOnly Cookie chứa JWT token khỏi trình duyệt.<br>3. Hệ thống hủy SecurityContext và dọn dẹp phiên làm việc.<br>4. Hệ thống chuyển hướng người dùng về trang chủ công khai kèm thông báo đăng xuất thành công. |
| 9 | **Alternative Flow** | - |
| 10 | **Exception Flow** | 2a. Phiên đăng nhập đã hết hạn trước đó -> hệ thống vẫn thực hiện dọn dẹp cookie và điều hướng về trang chủ bình thường. |
| 11 | **Post-condition** | Người dùng trở về trạng thái Khách vãng lai; không còn token xác thực hợp lệ trên trình duyệt. |
| 12 | **NFR liên quan** | REQ-036 (Security) |

---

## UC04 - Khôi phục mật khẩu

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC04 |
| 2 | **Tên Use Case** | Khôi phục mật khẩu |
| 3 | **Mô tả ngắn** | Người dùng thiết lập lại mật khẩu mới thông qua liên kết xác thực hoặc mã OTP gửi đến email đã đăng ký. |
| 4 | **Actor chính** | Khách vãng lai, Khách hàng thành viên |
| 5 | **Actor phụ** | Dịch vụ Email (Email Service) |
| 6 | **Pre-condition** | Người dùng đã có tài khoản trong hệ thống và có quyền truy cập vào hòm thư email đã đăng ký. |
| 7 | **Trigger** | Người dùng nhấn liên kết "Quên mật khẩu?" tại trang đăng nhập. |
| 8 | **Main Flow** | 1. Người dùng nhập email đã đăng ký vào form yêu cầu.<br>2. Hệ thống kiểm tra sự tồn tại của email trong CSDL.<br>3. Hệ thống sinh mã token/OTP đặt lại mật khẩu với thời hạn 15 phút.<br>4. Hệ thống gửi email chứa liên kết đặt lại mật khẩu (`«include»` UC31).<br>5. Người dùng nhấp vào liên kết trong email, nhập mật khẩu mới và xác nhận.<br>6. Hệ thống mã hóa mật khẩu mới bằng BCrypt và cập nhật vào CSDL.<br>7. Hệ thống thông báo thành công và chuyển hướng đến trang đăng nhập. |
| 9 | **Alternative Flow** | 5a. Người dùng nhập trực tiếp mã OTP 6 số trên trang xác nhận thay vì nhấn vào liên kết. |
| 10 | **Exception Flow** | 2a. Email không tồn tại -> hệ thống hiển thị thông báo kiểm tra hòm thư chung để bảo mật thông tin người dùng.<br>5a. Token hoặc OTP đã hết thời hạn 15 phút -> thông báo lỗi và yêu cầu người dùng gửi lại yêu cầu mới. |
| 11 | **Post-condition** | Mật khẩu tài khoản được cập nhật mới; token đặt lại mật khẩu cũ bị vô hiệu hóa hoàn toàn. |
| 12 | **NFR liên quan** | REQ-036 (Security), REQ-041 (Auditing) |

---

## UC05 - Tìm kiếm phòng

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC05 |
| 2 | **Tên Use Case** | Tìm kiếm phòng |
| 3 | **Mô tả ngắn** | Khách hàng tra cứu danh sách phòng trống theo chi nhánh, khoảng ngày lưu trú, số lượng khách và tầm giá. |
| 4 | **Actor chính** | Khách vãng lai, Khách hàng thành viên |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Hệ thống đang hoạt động; không yêu cầu đăng nhập. |
| 7 | **Trigger** | Người dùng nhấn nút "Tìm phòng" trên thanh công cụ tìm kiếm tại trang chủ. |
| 8 | **Main Flow** | 1. Người dùng chọn chi nhánh khách sạn, ngày check-in, ngày check-out và số khách.<br>2. Hệ thống kiểm tra tính hợp lệ của khoảng ngày (check-out > check-in và check-in >= ngày hiện tại).<br>3. Hệ thống truy vấn CSDL tìm các loại phòng còn phòng vật lý trống trong khoảng thời gian đã chọn.<br>4. Hệ thống hiển thị danh sách các loại phòng thỏa mãn kèm ảnh đại diện, giá niêm yết, tiện nghi và số phòng khả dụng. |
| 9 | **Alternative Flow** | 1a. Người dùng không chọn chi nhánh cụ thể -> hệ thống tự động tìm kiếm phòng trên toàn bộ các chi nhánh.<br>4a. Người dùng áp dụng thêm bộ lọc khoảng giá hoặc tiện nghi -> danh sách kết quả tự động cập nhật lại. |
| 10 | **Exception Flow** | 2a. Ngày check-out nhỏ hơn hoặc bằng ngày check-in -> hiển thị thông báo lỗi "Ngày trả phòng phải sau ngày nhận phòng".<br>3a. Không có phòng trống thỏa mãn tiêu chí -> hiển thị thông báo "Rất tiếc, không còn phòng trống trong khoảng thời gian này" và gợi ý ngày khác. |
| 11 | **Post-condition** | Danh sách các hạng phòng khả dụng được kết xuất và hiển thị trực quan cho người dùng. |
| 12 | **NFR liên quan** | REQ-035 (Performance response < 300ms), REQ-040 (Usability) |

---

## UC06 - Xem thông tin chi nhánh

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC06 |
| 2 | **Tên Use Case** | Xem thông tin chi nhánh |
| 3 | **Mô tả ngắn** | Khách hàng khám phá danh sách chi nhánh trong chuỗi UTEHotel, xem địa chỉ, hotline, bản đồ và cơ sở vật chất. |
| 4 | **Actor chính** | Khách vãng lai, Khách hàng thành viên |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Không yêu cầu đăng nhập. |
| 7 | **Trigger** | Người dùng chọn menu "Chi nhánh" trên thanh điều hướng hoặc nhấp vào thẻ chi nhánh. |
| 8 | **Main Flow** | 1. Người dùng mở trang danh sách chi nhánh (`/branches`).<br>2. Hệ thống hiển thị danh sách toàn bộ các chi nhánh đang hoạt động kèm ảnh đại diện, số sao, địa chỉ ngắn.<br>3. Người dùng nhấp chọn xem chi tiết một chi nhánh (`/branches/{id}`).<br>4. Hệ thống hiển thị đầy đủ thông tin: mô tả chi nhánh, hotline, email hỗ trợ, định vị bản đồ và danh sách các hạng phòng trực thuộc chi nhánh đó. |
| 9 | **Alternative Flow** | - |
| 10 | **Exception Flow** | 3a. Chi nhánh không tồn tại hoặc đang tạm ngưng hoạt động (`is_active = false`) -> hiển thị trang lỗi 404 Not Found. |
| 11 | **Post-condition** | Thông tin chi tiết và cơ sở vật chất của chi nhánh được hiển thị đầy đủ cho khách hàng. |
| 12 | **NFR liên quan** | REQ-035 (Performance), REQ-039 (Media Storage CDN) |

---

## UC07 - Xem chi tiết loại phòng

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC07 |
| 2 | **Tên Use Case** | Xem chi tiết loại phòng |
| 3 | **Mô tả ngắn** | Khách hàng xem thông tin chi tiết một hạng phòng gồm diện tích, tiện nghi, bảng giá niêm yết và thư viện ảnh. |
| 4 | **Actor chính** | Khách vãng lai, Khách hàng thành viên |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Loại phòng tồn tại và đang ở trạng thái hoạt động trong hệ thống. |
| 7 | **Trigger** | Người dùng nhấp vào tên hoặc hình ảnh phòng trong danh sách kết quả tìm kiếm. |
| 8 | **Main Flow** | 1. Người dùng mở trang chi tiết loại phòng (`/rooms/{typeId}`).<br>2. Hệ thống truy vấn thông tin: diện tích m², số giường, sức chứa tối đa, giá cơ bản theo đêm.<br>3. Hệ thống tải danh mục tiện nghi phòng kèm icon Bootstrap Icons trực quan.<br>4. Hệ thống tải bộ sưu tập hình ảnh phòng chất lượng cao từ Cloud Storage CDN.<br>5. Hệ thống hiển thị điểm đánh giá sao trung bình và số lượng nhận xét của khách hàng. |
| 9 | **Alternative Flow** | 5a. Người dùng nhấp xem danh sách chi tiết các bài đánh giá (`«extend»` UC08).<br>5b. Người dùng đã đăng nhập nhấn icon trái tim để lưu vào danh sách yêu thích (`«extend»` UC16). |
| 10 | **Exception Flow** | 2a. Mã loại phòng không tồn tại trong hệ thống -> hiển thị trang lỗi 404 Not Found. |
| 11 | **Post-condition** | Thông tin đầy đủ của loại phòng được hiển thị rõ ràng trên màn hình người dùng. |
| 12 | **NFR liên quan** | REQ-035 (Performance), REQ-039 (Cloud Storage), REQ-040 (Usability) |

---

## UC08 - Xem đánh giá phòng

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC08 |
| 2 | **Tên Use Case** | Xem đánh giá phòng |
| 3 | **Mô tả ngắn** | Khách hàng xem các phản hồi, nhận xét và điểm số sao của những khách hàng đã từng lưu trú tại phòng/chi nhánh. |
| 4 | **Actor chính** | Khách vãng lai, Khách hàng thành viên |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Người dùng đang ở màn hình xem chi tiết loại phòng (UC07). |
| 7 | **Trigger** | Người dùng cuộn xuống phần đánh giá hoặc bấm chọn tab "Đánh giá & Nhận xét". |
| 8 | **Main Flow** | 1. Người dùng kích hoạt phần xem đánh giá.<br>2. Hệ thống truy vấn danh sách các đánh giá đã được kiểm duyệt của loại phòng/chi nhánh đó.<br>3. Hiển thị điểm số sao trung bình (1-5 sao), tỷ lệ phân bổ các mức sao, nội dung bình luận, ngày đánh giá và hình ảnh thực tế đính kèm.<br>4. Hỗ trợ phân trang nếu số lượng nhận xét nhiều. |
| 9 | **Alternative Flow** | 3a. Người dùng áp dụng bộ lọc đánh giá (vd: chỉ xem đánh giá 5 sao, hoặc đánh giá có kèm hình ảnh). |
| 10 | **Exception Flow** | 2a. Loại phòng chưa có đánh giá nào -> hiển thị thông báo "Chưa có đánh giá nào cho loại phòng này". |
| 11 | **Post-condition** | Danh sách phản hồi và trải nghiệm thực tế của khách cũ được hiển thị minh bạch. |
| 12 | **NFR liên quan** | REQ-035 (Performance), REQ-040 (Usability) |

---

## UC09 - Đặt phòng trực tuyến

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC09 |
| 2 | **Tên Use Case** | Đặt phòng trực tuyến |
| 3 | **Mô tả ngắn** | Khách hàng thực hiện đặt phòng qua website, chọn dịch vụ kèm theo, thanh toán cọc và nhận xác nhận giữ phòng. |
| 4 | **Actor chính** | Khách hàng thành viên (Customer), Khách vãng lai (Guest) |
| 5 | **Actor phụ** | Dịch vụ Email (Email Service) |
| 6 | **Pre-condition** | Loại phòng còn phòng vật lý trống trong khoảng ngày chọn (hỗ trợ cả khách hàng đã đăng nhập lẫn đặt phòng khách vãng lai tại `/booking/checkout`). |
| 7 | **Trigger** | Khách hàng nhấn nút "Đặt phòng ngay" trên trang chi tiết phòng hoặc kết quả tìm kiếm. |
| 8 | **Main Flow** | 1. Khách hàng chọn hạng phòng, khoảng ngày nhận/trả phòng, số lượng phòng và số người.<br>2. Hệ thống kiểm tra tính khả dụng của phòng, áp dụng giá mùa vụ (nếu có) và tự động tính ưu đãi/chiết khấu theo hạng thành viên VIP cùng điểm thưởng quy đổi (nếu khách đã đăng nhập).<br>3. Khách hàng lựa chọn các dịch vụ gia tăng (ăn sáng buffet, đưa đón sân bay...).<br>4. Khách hàng điền thông tin người nhận phòng và ghi chú yêu cầu đặc biệt.<br>5. Hệ thống tạo phiếu đặt phòng mới với trạng thái `PENDING`, cấp mã `booking_code` duy nhất và khóa tạm giữ phòng trong **15 phút** (`app.payos.hold-minutes=15`).<br>6. Hệ thống chuyển tiếp sang bước thanh toán tiền cọc trực tuyến (`«include»` UC10).<br>7. Sau khi cọc thành công, hệ thống gửi email xác nhận đặt phòng kèm mã QR (`«include»` UC31).<br>8. Hiển thị thông báo đặt phòng thành công kèm mã đặt phòng. |
| 9 | **Alternative Flow** | 3a. Khách hàng không chọn thêm dịch vụ gia tăng -> hệ thống chuyển thẳng đến bước xác nhận thông tin.<br>4a. Khách vãng lai không đăng nhập vẫn có thể nhập thông tin liên hệ để đặt phòng (không áp dụng tích/quy đổi điểm VIP). |
| 10 | **Exception Flow** | 2a. Phòng đã hết do có khách khác vừa đặt trong lúc thao tác -> thông báo lỗi hết phòng (409 Conflict) và đề xuất hạng phòng khác.<br>6a. Khách hàng không hoàn tất thanh toán cọc trong **15 phút** -> `PendingPaymentExpirationScheduler` tự động hủy phiếu đặt sang `CANCELLED`, hoàn điểm thưởng đã tạm giữ và giải phóng phòng. |
| 11 | **Post-condition** | Phiên đặt phòng được tạo trong bảng `bookings`; sau thanh toán cọc trạng thái chuyển thành `CONFIRMED`; phòng vật lý được khóa giữ chỗ chính thức. |
| 12 | **NFR liên quan** | REQ-036 (Security), REQ-037 (Realtime), REQ-041 (Auditing) |

---

## UC10 - Thanh toán cọc trực tuyến

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC10 |
| 2 | **Tên Use Case** | Thanh toán cọc trực tuyến |
| 3 | **Mô tả ngắn** | Khách hàng thanh toán khoản tiền cọc đặt phòng (50% tổng tiền) qua cổng thanh toán PayOS (VietQR). |
| 4 | **Actor chính** | Khách hàng thành viên (Customer), Khách vãng lai (Guest) |
| 5 | **Actor phụ** | Cổng thanh toán (Payment Gateway — PayOS/VietQR) |
| 6 | **Pre-condition** | Phiên đặt phòng đang ở trạng thái `PENDING` và còn trong thời hạn giữ chỗ **15 phút**. |
| 7 | **Trigger** | Khách hàng nhấn nút "Tiến hành thanh toán cọc" tại màn hình đặt phòng (UC09) hoặc truy cập `/booking/payment`. |
| 8 | **Main Flow** | 1. Hệ thống tính toán số tiền cọc quy định (**50%** tổng tiền đặt phòng).<br>2. Hệ thống gọi API Cổng thanh toán (`POST /api/payments/create-payos-url`) để khởi tạo giao dịch và lấy mã QR/liên kết thanh toán PayOS.<br>3. Khách hàng thực hiện quét mã QR VietQR ngân hàng để thanh toán trong thời hạn đếm ngược 15 phút.<br>4. Cổng thanh toán xử lý thành công và gửi tín hiệu Webhook IPN (`POST /api/payments/payos-webhook`) kèm chữ ký HMAC-SHA256 về hệ thống UTEHotel.<br>5. Hệ thống xác thực chữ ký Webhook, ghi nhận giao dịch trong bảng `payments` và cập nhật hóa đơn `invoices`.<br>6. Hệ thống cập nhật trạng thái phiếu đặt phòng sang `CONFIRMED`, gửi email xác nhận (`«include»` UC31) và đẩy thông báo WebSocket tới lễ tân chi nhánh.<br>7. Màn hình tự động cập nhật (qua polling trạng thái) và chuyển hướng sang trang `/booking/success`. |
| 9 | **Alternative Flow** | 3a. Khách hàng chọn phương thức chuyển khoản ngân hàng thủ công kèm mã giao dịch -> hiển thị thông tin STK và chuyển trạng thái chờ đối soát tại quầy. |
| 10 | **Exception Flow** | 3b. Khách hàng chủ động hủy giao dịch tại cổng thanh toán -> hệ thống cho phép thử thanh toán lại bằng phương thức khác.<br>4a. Giao dịch thanh toán bị lỗi (tài khoản không đủ tiền, lỗi cổng thanh toán) -> hiển thị thông báo lỗi thanh toán thất bại. |
| 11 | **Post-condition** | Bản ghi thanh toán được lưu trữ trong bảng `payments`; tiền cọc được khấu trừ vào hóa đơn; đơn đặt phòng chuyển thành `CONFIRMED`. |
| 12 | **NFR liên quan** | REQ-036 (Security), REQ-035 (Performance) |

---

## UC11 - Quản lý hồ sơ cá nhân

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC11 |
| 2 | **Tên Use Case** | Quản lý hồ sơ cá nhân |
| 3 | **Mô tả ngắn** | Khách hàng xem và cập nhật thông tin cá nhân, số CCCD/Passport và tải ảnh đại diện để rút ngắn thủ tục nhận phòng. |
| 4 | **Actor chính** | Khách hàng thành viên (Customer) |
| 5 | **Actor phụ** | Dịch vụ lưu trữ đám mây (Cloud Storage) |
| 6 | **Pre-condition** | Khách hàng đã đăng nhập vào hệ thống. |
| 7 | **Trigger** | Khách hàng chọn menu "Hồ sơ cá nhân" (`/customer/profile`). |
| 8 | **Main Flow** | 1. Hệ thống hiển thị thông tin hồ sơ hiện tại: họ tên, email, SĐT, CCCD/Passport, địa chỉ, ảnh đại diện, cấp bậc VIP hiện tại.<br>2. Khách hàng chỉnh sửa các trường thông tin cần cập nhật.<br>3. (Tùy chọn) Khách hàng tải ảnh đại diện mới (`«include»` UC30).<br>4. Khách hàng nhấn nút "Lưu thay đổi".<br>5. Hệ thống kiểm tra hợp lệ và cập nhật dữ liệu vào bảng `customers` và `accounts`.<br>6. Hiển thị thông báo cập nhật hồ sơ thành công. |
| 9 | **Alternative Flow** | 2a. Khách hàng chỉ xem thông tin hạng VIP, điểm tích lũy và quyền lợi mà không thay đổi dữ liệu cá nhân. |
| 10 | **Exception Flow** | 5a. Số điện thoại hoặc số CCCD không đúng định dạng chuẩn -> hiển thị thông báo lỗi kiểm thực dữ liệu. |
| 11 | **Post-condition** | Dữ liệu cá nhân được cập nhật vào CSDL; ảnh đại diện mới được lưu trên Cloud Storage. |
| 12 | **NFR liên quan** | REQ-036 (Security), REQ-040 (Usability) |

---

## UC12 - Đổi mật khẩu

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC12 |
| 2 | **Tên Use Case** | Đổi mật khẩu |
| 3 | **Mô tả ngắn** | Người dùng đã đăng nhập thực hiện đổi mật khẩu định kỳ để nâng cao tính bảo mật cho tài khoản. |
| 4 | **Actor chính** | Khách hàng thành viên, Quản lý chi nhánh, Chủ chuỗi / Admin |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Người dùng đã đăng nhập vào hệ thống. |
| 7 | **Trigger** | Người dùng chọn mục "Đổi mật khẩu" trong phần cài đặt bảo mật. |
| 8 | **Main Flow** | 1. Người dùng nhập mật khẩu hiện tại, mật khẩu mới và xác nhận mật khẩu mới.<br>2. Hệ thống kiểm tra mật khẩu hiện tại khớp với mã băm lưu trong CSDL.<br>3. Hệ thống kiểm tra độ mạnh của mật khẩu mới (tối thiểu 6 ký tự, có chữ và số).<br>4. Hệ thống mã hóa mật khẩu mới bằng BCrypt và cập nhật vào bảng `accounts`.<br>5. Hiển thị thông báo đổi mật khẩu thành công. |
| 9 | **Alternative Flow** | - |
| 10 | **Exception Flow** | 2a. Mật khẩu hiện tại nhập không chính xác -> hiển thị thông báo lỗi "Mật khẩu hiện tại không đúng".<br>3a. Mật khẩu mới trùng với mật khẩu cũ hoặc xác nhận mật khẩu không khớp -> hiển thị thông báo lỗi kiểm thực. |
| 11 | **Post-condition** | Mật khẩu tài khoản được cập nhật mới trong CSDL; các phiên đăng nhập cũ bị hủy (yêu cầu xác thực lại nếu cần). |
| 12 | **NFR liên quan** | REQ-036 (Security BCrypt) |

---

## UC13 - Quản lý lịch sử đặt phòng

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC13 |
| 2 | **Tên Use Case** | Quản lý lịch sử đặt phòng |
| 3 | **Mô tả ngắn** | Khách hàng theo dõi danh sách các đơn đặt phòng trong quá khứ và hiện tại, xem chi tiết và tải hóa đơn điện tử. |
| 4 | **Actor chính** | Khách hàng thành viên (Customer) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Khách hàng đã đăng nhập vào hệ thống. |
| 7 | **Trigger** | Khách hàng chọn menu "Đơn đặt phòng của tôi" (`/customer/bookings`). |
| 8 | **Main Flow** | 1. Người dùng mở trang lịch sử đặt phòng.<br>2. Hệ thống truy vấn danh sách toàn bộ phiếu đặt phòng của tài khoản sắp xếp theo ngày mới nhất.<br>3. Hiển thị danh sách đơn kèm mã đặt phòng, tên chi nhánh, loại phòng, ngày đến/đi, tổng tiền và trạng thái đơn.<br>4. Khách hàng nhấp xem chi tiết từng đơn hoặc tải hóa đơn điện tử chi tiết dạng PDF. |
| 9 | **Alternative Flow** | 3a. Khách hàng lọc đơn theo trạng thái (`PENDING`, `CONFIRMED`, `CHECKED_IN`, `CHECKED_OUT`, `CANCELLED`).<br>4a. Khách hàng kích hoạt hủy đơn đặt phòng đối với đơn thỏa điều kiện (`«extend»` UC14). |
| 10 | **Exception Flow** | 2a. Khách hàng chưa có đơn đặt phòng nào -> hiển thị giao diện trống kèm nút điều hướng đến trang tìm phòng. |
| 11 | **Post-condition** | Toàn bộ thông tin lịch sử lưu trú và chi tiết thanh toán được kết xuất đầy đủ cho khách hàng. |
| 12 | **NFR liên quan** | REQ-035 (Performance), REQ-040 (Usability) |

---

## UC14 - Hủy đặt phòng

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC14 |
| 2 | **Tên Use Case** | Hủy đặt phòng |
| 3 | **Mô tả ngắn** | Khách hàng yêu cầu hủy đơn đặt phòng trực tuyến khi kế hoạch lưu trú thay đổi và nhận hoàn cọc theo chính sách. |
| 4 | **Actor chính** | Khách hàng thành viên (Customer) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Đơn đặt phòng đang ở trạng thái `PENDING` hoặc `CONFIRMED`; thuộc sở hữu của khách hàng đang đăng nhập. |
| 7 | **Trigger** | Khách hàng nhấn nút "Hủy đơn" trên phiếu đặt phòng tại trang quản lý lịch sử (UC13). |
| 8 | **Main Flow** | 1. Khách hàng chọn yêu cầu Hủy đặt phòng.<br>2. Hệ thống kiểm tra thời hạn hủy phòng (thời gian trước giờ check-in > 48 giờ) và hiển thị thông tin chính sách hoàn cọc.<br>3. Khách hàng nhập lý do hủy và xác nhận hủy.<br>4. Hệ thống cập nhật trạng thái đơn đặt phòng sang `CANCELLED`.<br>5. Hệ thống giải phóng trạng thái giữ chỗ của phòng vật lý về `AVAILABLE`.<br>6. Hệ thống tạo bản ghi trạng thái hoàn tiền cọc (nếu đủ điều kiện) và gửi email thông báo hủy thành công.<br>7. Hiển thị thông báo hủy đặt phòng thành công. |
| 9 | **Alternative Flow** | 2a. Thời gian trước giờ check-in < 48 giờ -> hệ thống cảnh báo khấu trừ phí phạt hủy cọc theo quy định và yêu cầu khách hàng xác nhận tiếp tục. |
| 10 | **Exception Flow** | 2b. Đơn đặt phòng đang ở trạng thái `CHECKED_IN` hoặc đã hoàn tất `CHECKED_OUT` -> nút hủy bị vô hiệu hóa, thông báo khách hàng liên hệ trực tiếp lễ tân. |
| 11 | **Post-condition** | Đơn đặt phòng chuyển trạng thái `CANCELLED`; phòng vật lý được giải phóng để khách khác có thể đặt. |
| 12 | **NFR liên quan** | REQ-036 (Security), REQ-037 (Realtime) |

---

## UC15 - Đánh giá và phản hồi

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC15 |
| 2 | **Tên Use Case** | Đánh giá và phản hồi |
| 3 | **Mô tả ngắn** | Khách hàng chấm điểm số sao, viết nhận xét và tải hình ảnh thực tế sau khi hoàn thành kỳ nghỉ. |
| 4 | **Actor chính** | Khách hàng thành viên (Customer) |
| 5 | **Actor phụ** | Dịch vụ lưu trữ đám mây (Cloud Storage) |
| 6 | **Pre-condition** | Khách hàng đã hoàn thành lưu trú tại khách sạn (đơn đặt phòng ở trạng thái `CHECKED_OUT`) và chưa từng đánh giá đơn này. |
| 7 | **Trigger** | Khách hàng nhấn nút "Đánh giá kỳ nghỉ" tại đơn đặt phòng tương ứng. |
| 8 | **Main Flow** | 1. Khách hàng mở biểu mẫu đánh giá.<br>2. Khách chọn điểm đánh giá số sao (từ 1 đến 5 sao).<br>3. Khách nhập nội dung nhận xét chi tiết về trải nghiệm phục vụ và phòng ốc.<br>4. (Tùy chọn) Khách tải lên các hình ảnh chụp thực tế (`«include»` UC30).<br>5. Khách hàng nhấn "Gửi đánh giá".<br>6. Hệ thống kiểm tra dữ liệu và lưu bản ghi vào bảng `reviews`.<br>7. Hiển thị thông báo cảm ơn phản hồi của khách hàng. |
| 9 | **Alternative Flow** | 4a. Khách hàng chỉ gửi nhận xét bằng văn bản mà không đính kèm hình ảnh. |
| 10 | **Exception Flow** | 2a. Khách hàng chưa chọn số sao hoặc nội dung nhận xét để trống -> hiển thị thông báo lỗi bắt buộc nhập.<br>6a. Đơn đặt phòng chưa hoàn tất check-out -> hệ thống từ chối quyền gửi đánh giá (403 Forbidden). |
| 11 | **Post-condition** | Bản ghi đánh giá mới được lưu trong CSDL; ảnh được tải lên Cloud Storage; điểm sao trung bình của loại phòng được cập nhật lại. |
| 12 | **NFR liên quan** | REQ-036 (Security), REQ-039 (Media CDN) |

---

## UC16 - Quản lý phòng yêu thích

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC16 |
| 2 | **Tên Use Case** | Quản lý phòng yêu thích |
| 3 | **Mô tả ngắn** | Khách hàng lưu lại các hạng phòng yêu thích vào danh sách Wishlist để thuận tiện theo dõi giá và đặt phòng sau. |
| 4 | **Actor chính** | Khách hàng thành viên (Customer) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Khách hàng đã đăng nhập vào tài khoản (`ROLE_CUSTOMER`). |
| 7 | **Trigger** | Khách hàng nhấp vào biểu tượng bookmark/trái tim tại phòng đang xem (UC07) hoặc chọn menu "Yêu thích". |
| 8 | **Main Flow** | 1. Khách hàng nhấn biểu tượng yêu thích tại một hạng phòng.<br>2. Hệ thống kiểm tra và thêm loại phòng vào danh sách yêu thích của người dùng trong CSDL.<br>3. Biểu tượng chuyển sang trạng thái đã lưu kèm thông báo toast "Đã lưu vào danh sách yêu thích".<br>4. Khách hàng mở trang `/customer/wishlist` để xem toàn bộ danh sách các phòng đã lưu kèm giá cập nhật. |
| 9 | **Alternative Flow** | 1a. Khách hàng nhấp lại vào biểu tượng phòng đã lưu -> hệ thống xóa phòng khỏi danh sách yêu thích. |
| 10 | **Exception Flow** | 1b. Khách hàng chưa đăng nhập -> chuyển hướng người dùng đến trang đăng nhập kèm thông báo. |
| 11 | **Post-condition** | Danh sách phòng yêu thích của tài khoản được cập nhật chính xác trong CSDL. |
| 12 | **NFR liên quan** | REQ-040 (Usability) |

---

## UC17 - Theo dõi sơ đồ phòng thời gian thực & dọn phòng

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC17 |
| 2 | **Tên Use Case** | Theo dõi sơ đồ phòng thời gian thực & dọn phòng |
| 3 | **Mô tả ngắn** | Quản lý chi nhánh, Lễ tân và Buồng phòng theo dõi sơ đồ phòng trực quan cập nhật tự động qua WebSocket và xác nhận hoàn tất dọn phòng. |
| 4 | **Actor chính** | Quản lý chi nhánh (Manager), Lễ tân (Receptionist), Buồng phòng (Housekeeper) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Người dùng đã đăng nhập với vai trò `ROLE_MANAGER`, `ROLE_RECEPTIONIST`, `ROLE_HOUSEKEEPER` (hoặc `ROLE_ADMIN`). |
| 7 | **Trigger** | Mở `/reception/room-grid` (Quản lý/Lễ tân) hoặc `/housekeeping/dashboard` (Buồng phòng). |
| 8 | **Main Flow** | 1. Nhân sự mở giao diện sơ đồ phòng (`/reception/room-grid`) hoặc danh sách phòng cần dọn (`/housekeeping/dashboard`).<br>2. Hệ thống truy vấn danh sách phòng của chi nhánh phân bố theo từng tầng.<br>3. Hiển thị lưới phòng với màu sắc phân biệt trạng thái (`AVAILABLE`, `OCCUPIED`, `RESERVED`, `MAINTENANCE`) và vệ sinh (`CLEAN`, `DIRTY`, `CLEANING`).<br>4. Trình duyệt kết nối WebSocket STOMP tới kênh `/topic/branch/{branchId}/rooms`.<br>5. Khi lễ tân check-in/out hoặc buồng phòng bấm "Đã dọn sạch" (`POST /housekeeping/rooms/{roomId}/clean` hoặc `POST /reception/room-grid/{roomId}/clean`), hệ thống cập nhật trạng thái sang `CLEAN` và đẩy sự kiện WebSocket cập nhật lưới phòng tức thì mà không cần tải lại trang.<br>6. Quản lý có thể nhấp vào ô phòng để xem chi tiết hoặc chuyển trạng thái bảo trì. |
| 9 | **Alternative Flow** | 4a. Mất kết nối mạng tạm thời -> thư viện SockJS tự động thực hiện tái kết nối ngầm khi mạng phục hồi. |
| 10 | **Exception Flow** | 1a. Tài khoản không có quyền trên chi nhánh này -> hệ thống chặn truy cập và trả về lỗi 403 Forbidden. |
| 11 | **Post-condition** | Trạng thái phòng và vệ sinh được đồng bộ thời gian thực trên toàn bộ máy trạm của chi nhánh. |
| 12 | **NFR liên quan** | REQ-037 (Realtime WebSocket STOMP), REQ-035 (Performance) |

---

## UC18 - Quản lý phòng và loại phòng

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC18 |
| 2 | **Tên Use Case** | Quản lý phòng và loại phòng |
| 3 | **Mô tả ngắn** | Quản lý chi nhánh thiết lập, chỉnh sửa danh mục loại phòng, gán tiện nghi, tải ảnh và cấu hình danh sách phòng vật lý. |
| 4 | **Actor chính** | Quản lý chi nhánh (Branch Manager) |
| 5 | **Actor phụ** | Dịch vụ lưu trữ đám mây (Cloud Storage) |
| 6 | **Pre-condition** | Quản lý đã đăng nhập; dữ liệu thao tác thuộc chi nhánh được phân công phụ trách. |
| 7 | **Trigger** | Quản lý chọn menu "Quản lý loại phòng" hoặc "Danh sách phòng" (`/manager/room-types`). |
| 8 | **Main Flow** | 1. Quản lý xem danh sách các loại phòng và phòng hiện có của chi nhánh.<br>2. Quản lý chọn thêm mới hoặc chỉnh sửa loại phòng: nhập tên hạng phòng, mã, diện tích, sức chứa, số giường, giá cơ bản.<br>3. Quản lý chọn gán danh sách tiện nghi phòng tương ứng.<br>4. Quản lý tải lên và chọn ảnh đại diện chính của loại phòng qua Cloud Storage (`«include»` UC30).<br>5. Quản lý thêm danh sách số phòng vật lý theo tầng (vd: P101, P102...).<br>6. Hệ thống validate và lưu thay đổi vào CSDL.<br>7. Hiển thị thông báo cập nhật thành công. |
| 9 | **Alternative Flow** | 5a. Quản lý chuyển một phòng vật lý sang trạng thái `MAINTENANCE` khi cần sửa chữa thiết bị. |
| 10 | **Exception Flow** | 2a. Trùng mã loại phòng hoặc số phòng trong cùng chi nhánh -> báo lỗi trùng lặp dữ liệu.<br>1a. Quản lý cố tình sửa dữ liệu của chi nhánh khác -> hệ thống chặn và trả về lỗi 403 Forbidden. |
| 11 | **Post-condition** | Dữ liệu cấu trúc loại phòng, phòng vật lý, tiện nghi và hình ảnh của chi nhánh được cập nhật chuẩn xác. |
| 12 | **NFR liên quan** | REQ-036 (Security RBAC), REQ-039 (Cloud Storage) |

---

## UC19 - Quản lý bảng giá phòng

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC19 |
| 2 | **Tên Use Case** | Quản lý bảng giá phòng |
| 3 | **Mô tả ngắn** | Quản lý chi nhánh cấu hình bảng giá phòng linh hoạt theo mùa cao điểm, dịp lễ Tết hoặc cuối tuần để tối ưu doanh thu. |
| 4 | **Actor chính** | Quản lý chi nhánh (Branch Manager) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Quản lý chi nhánh đã đăng nhập vào hệ thống (`ROLE_MANAGER`). |
| 7 | **Trigger** | Quản lý chọn menu "Bảng giá phòng" (`/manager/price-lists`). |
| 8 | **Main Flow** | 1. Quản lý xem danh sách các bảng giá phòng hiện có của chi nhánh.<br>2. Quản lý nhấn "Tạo bảng giá mới".<br>3. Chọn loại phòng áp dụng, đặt tên gói giá (Mùa hè, Lễ 30/4, Giá cuối tuần), nhập ngày bắt đầu, ngày kết thúc và mức giá áp dụng mới.<br>4. Hệ thống kiểm tra khoảng ngày hợp lệ (`start_date <= end_date`).<br>5. Hệ thống lưu bản ghi vào bảng `price_lists`.<br>6. Hiển thị thông báo thiết lập bảng giá thành công. |
| 9 | **Alternative Flow** | 1a. Quản lý chỉnh sửa mức giá hoặc tạm tắt kích hoạt (`is_active = false`) của gói giá đã tạo. |
| 10 | **Exception Flow** | 4a. Ngày kết thúc trước ngày bắt đầu -> hiển thị thông báo lỗi ngày không hợp lệ.<br>4b. Khoảng thời gian bị trùng lặp hoàn toàn với gói giá khác của cùng loại phòng -> hệ thống cảnh báo xung đột giá. |
| 11 | **Post-condition** | Bảng giá mới được kích hoạt; hệ thống tự động ưu tiên tính giá này khi khách đặt phòng trong khoảng ngày tương ứng. |
| 12 | **NFR liên quan** | REQ-036 (Security), REQ-041 (Auditing) |

---

## UC20 - Quản lý dịch vụ chi nhánh

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC20 |
| 2 | **Tên Use Case** | Quản lý dịch vụ chi nhánh |
| 3 | **Mô tả ngắn** | Quản lý chi nhánh thiết lập danh mục dịch vụ phục vụ tại khách sạn (ăn uống, minibar, giặt ủi, tour) và đơn giá bán. |
| 4 | **Actor chính** | Quản lý chi nhánh (Branch Manager) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Quản lý chi nhánh đã đăng nhập vào hệ thống. |
| 7 | **Trigger** | Quản lý chọn menu "Dịch vụ khách sạn" (`/manager/services`). |
| 8 | **Main Flow** | 1. Quản lý xem danh sách dịch vụ hiện có của chi nhánh.<br>2. Quản lý nhấn nút "Thêm dịch vụ mới".<br>3. Chọn nhóm danh mục dịch vụ (Ẩm thực, Giặt ủi, Spa), nhập mã dịch vụ, tên dịch vụ, đơn vị tính (lon, suất, lượt, giờ) và đơn giá.<br>4. Hệ thống kiểm tra hợp lệ và lưu vào bảng `hotel_services`.<br>5. Hiển thị thông báo tạo dịch vụ thành công. |
| 9 | **Alternative Flow** | 1a. Quản lý chỉnh sửa đơn giá bán hoặc chuyển trạng thái tạm ngừng phục vụ (`is_active = false`). |
| 10 | **Exception Flow** | 3a. Trùng mã dịch vụ trong chi nhánh hoặc đơn giá nhập số âm -> hiển thị thông báo lỗi kiểm thực. |
| 11 | **Post-condition** | Danh mục dịch vụ và đơn giá của chi nhánh được cập nhật; lễ tân có thể ghi nhận cho khách sử dụng. |
| 12 | **NFR liên quan** | REQ-036 (Security) |

---

## UC21 - Quản lý nhân viên chi nhánh

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC21 |
| 2 | **Tên Use Case** | Quản lý nhân viên chi nhánh |
| 3 | **Mô tả ngắn** | Quản lý chi nhánh tạo tài khoản và phân quyền cho nhân viên Lễ tân và Buồng phòng thuộc chi nhánh quản lý. |
| 4 | **Actor chính** | Quản lý chi nhánh (Branch Manager) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Quản lý chi nhánh đã đăng nhập với vai trò `ROLE_MANAGER`. |
| 7 | **Trigger** | Quản lý chọn menu "Nhân viên chi nhánh" (`/manager/staff`). |
| 8 | **Main Flow** | 1. Quản lý xem danh sách nhân sự trực thuộc chi nhánh.<br>2. Quản lý nhấn nút "Thêm nhân viên mới".<br>3. Nhập họ tên, email, số điện thoại, tên đăng nhập, mật khẩu tạm thời và chọn vai trò (`ROLE_RECEPTIONIST` hoặc `ROLE_HOUSEKEEPER`).<br>4. Hệ thống tự động gán `branch_id` của chi nhánh cho tài khoản mới.<br>5. Hệ thống mã hóa mật khẩu và tạo tài khoản trong bảng `accounts`.<br>6. Hiển thị thông báo tạo tài khoản nhân viên thành công. |
| 9 | **Alternative Flow** | 1a. Quản lý cấp lại mật khẩu tạm thời cho nhân viên.<br>1b. Quản lý tạm khóa tài khoản (`is_active = false`) khi nhân viên nghỉ phép dài ngày hoặc nghỉ việc. |
| 10 | **Exception Flow** | 3a. Tên đăng nhập hoặc email đã tồn tại trong hệ thống -> báo lỗi trùng lặp dữ liệu.<br>3b. Quản lý cố tình cấp quyền `ROLE_ADMIN` hoặc can thiệp nhân viên chi nhánh khác -> hệ thống chặn và trả về lỗi 403 Forbidden. |
| 11 | **Post-condition** | Tài khoản nhân sự mới được tạo thành công và gắn cố định với chi nhánh quản lý. |
| 12 | **NFR liên quan** | REQ-036 (Security RBAC) |

---

## UC22 - Xem báo cáo doanh thu chi nhánh

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC22 |
| 2 | **Tên Use Case** | Xem báo cáo doanh thu chi nhánh |
| 3 | **Mô tả ngắn** | Quản lý chi nhánh xem thống kê doanh thu tiền phòng, doanh thu dịch vụ và tỷ lệ lấp đầy phòng theo chu kỳ thời gian. |
| 4 | **Actor chính** | Quản lý chi nhánh (Branch Manager) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Quản lý chi nhánh đã đăng nhập vào hệ thống. |
| 7 | **Trigger** | Quản lý chọn menu "Báo cáo doanh thu" (`/manager/reports/revenue`). |
| 8 | **Main Flow** | 1. Quản lý chọn khoảng thời gian cần thống kê (hôm nay, tuần này, tháng này, hoặc khoảng ngày tùy chọn).<br>2. Hệ thống tổng hợp số liệu doanh thu tiền phòng, doanh thu dịch vụ, số lượng đơn hoàn tất và tính công suất phòng bình quân (Occupancy Rate).<br>3. Hệ thống kết xuất dữ liệu và hiển thị các biểu đồ Chart.js trực quan (biểu đồ đường tăng trưởng doanh thu, biểu đồ cột so sánh theo hạng phòng).<br>4. Quản lý có thể nhấn "Xuất Excel" để tải file báo cáo số liệu chi tiết về máy. |
| 9 | **Alternative Flow** | - |
| 10 | **Exception Flow** | 1a. Khoảng ngày tra cứu không hợp lệ -> hệ thống cảnh báo và tự động đặt lại phạm vi 30 ngày gần nhất. |
| 11 | **Post-condition** | Báo cáo tài chính và công suất phòng của chi nhánh được hiển thị trực quan và hỗ trợ xuất file lưu trữ. |
| 12 | **NFR liên quan** | REQ-035 (Performance), REQ-040 (Usability) |

---

## UC23 - Xem báo cáo tổng quan toàn chuỗi

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC23 |
| 2 | **Tên Use Case** | Xem báo cáo tổng quan toàn chuỗi |
| 3 | **Mô tả ngắn** | Chủ chuỗi / Admin theo dõi Executive Dashboard tổng quan tình hình kinh doanh, doanh số và công suất của toàn bộ chuỗi UTEHotel. |
| 4 | **Actor chính** | Chủ chuỗi / Quản trị viên (Admin) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Quản trị viên đã đăng nhập với vai trò `ROLE_ADMIN`. |
| 7 | **Trigger** | Admin đăng nhập thành công hoặc nhấn chọn mục "Dashboard tổng quan" (`/admin/dashboard`). |
| 8 | **Main Flow** | 1. Hệ thống tổng hợp các chỉ số vĩ mô toàn chuỗi: Tổng doanh thu toàn hệ thống, tổng số chi nhánh đang hoạt động, tổng số phòng, số lượt đặt phòng mới và tỷ lệ lấp đầy phòng bình quân toàn chuỗi.<br>2. Hiển thị bảng xếp hạng và biểu đồ so sánh doanh thu giữa các chi nhánh.<br>3. Hiển thị danh sách các đơn đặt phòng mới phát sinh trên toàn chuỗi theo thời gian thực. |
| 9 | **Alternative Flow** | - |
| 10 | **Exception Flow** | 1a. Lỗi kết nối CSDL hoặc dịch vụ tổng hợp dữ liệu -> hiển thị thông báo lỗi và ghi nhật ký hệ thống. |
| 11 | **Post-condition** | Bức tranh tài chính và vận hành tổng thể toàn chuỗi được hiển thị đầy đủ cho cấp lãnh đạo. |
| 12 | **NFR liên quan** | REQ-035 (Performance), REQ-041 (Auditing) |

---

## UC24 - Quản lý chi nhánh

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC24 |
| 2 | **Tên Use Case** | Quản lý chi nhánh |
| 3 | **Mô tả ngắn** | Chủ chuỗi / Admin mở mới chi nhánh khách sạn, cập nhật thông tin và quản lý trạng thái hoạt động của các chi nhánh. |
| 4 | **Actor chính** | Chủ chuỗi / Quản trị viên (Admin) |
| 5 | **Actor phụ** | Dịch vụ lưu trữ đám mây (Cloud Storage) |
| 6 | **Pre-condition** | Quản trị viên đã đăng nhập với quyền `ROLE_ADMIN`. |
| 7 | **Trigger** | Admin chọn menu "Quản lý chi nhánh" (`/admin/branches`). |
| 8 | **Main Flow** | 1. Admin xem danh sách toàn bộ các chi nhánh khách sạn trong chuỗi UTEHotel.<br>2. Admin nhấn nút "Mở chi nhánh mới".<br>3. Nhập mã chi nhánh, tên chi nhánh, địa chỉ, thành phố, số hotline, email và số sao xếp hạng.<br>4. Tải lên hình ảnh đại diện thương hiệu chi nhánh qua Cloud Storage (`«include»` UC30).<br>5. Hệ thống kiểm tra mã chi nhánh duy nhất và lưu vào bảng `hotel_branches`.<br>6. Hiển thị thông báo mở mới chi nhánh thành công. |
| 9 | **Alternative Flow** | 1a. Admin chỉnh sửa thông tin chi nhánh hiện có hoặc chuyển trạng thái sang tạm ngừng hoạt động (`is_active = false`). |
| 10 | **Exception Flow** | 3a. Trùng mã chi nhánh (`branch_code`) -> hiển thị thông báo lỗi trùng lặp mã chi nhánh. |
| 11 | **Post-condition** | Chi nhánh mới được tạo lập trong hệ thống; sẵn sàng để phân công Quản lý chi nhánh và cấu hình phòng ốc. |
| 12 | **NFR liên quan** | REQ-036 (Security RBAC), REQ-039 (Cloud Storage) |

---

## UC25 - Quản trị tài khoản và phân quyền

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC25 |
| 2 | **Tên Use Case** | Quản trị tài khoản và phân quyền |
| 3 | **Mô tả ngắn** | Chủ chuỗi / Admin quản lý tập trung toàn bộ tài khoản người dùng, phân quyền vai trò (RBAC) và chỉ định chi nhánh công tác. |
| 4 | **Actor chính** | Chủ chuỗi / Quản trị viên (Admin) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Quản trị viên đã đăng nhập với quyền hạn cao nhất `ROLE_ADMIN`. |
| 7 | **Trigger** | Admin chọn menu "Quản lý tài khoản & Phân quyền" (`/admin/accounts`). |
| 8 | **Main Flow** | 1. Admin xem danh sách toàn bộ tài khoản có phân trang và bộ lọc theo vai trò (`Admin`, `Manager`, `Receptionist`, `Housekeeper`, `Customer`) và chi nhánh.<br>2. Admin tạo tài khoản mới hoặc chỉnh sửa vai trò của tài khoản. **Chỉ với vai trò `ROLE_MANAGER`**, Admin mới được chọn và chỉnh sửa chi nhánh công tác tương ứng; các vai trò còn lại (Receptionist, Housekeeper, Customer...) được hiển thị thông tin chi nhánh ở chế độ **chỉ xem** trên dashboard và không thể thay đổi chi nhánh.<br>3. Hệ thống kiểm tra và cập nhật bảng `accounts`.<br>4. Hiển thị thông báo phân quyền thành công. |
| 9 | **Alternative Flow** | 1a. Admin thực hiện tạm khóa/mở khóa tài khoản vi phạm chính sách (`is_active`).<br>1b. Admin cấp lại mật khẩu cho tài khoản: Admin nhập **mật khẩu tạm mới** cho tài khoản, hệ thống ghi nhận và gửi email chứa **liên kết đổi mật khẩu**.<br>1c. Người dùng mở liên kết trong email, **dùng mật khẩu tạm do Admin cấp để xác nhận**, sau đó đặt mật khẩu riêng của mình. Liên kết chỉ có hiệu lực trong 24 giờ và bị vô hiệu hóa ngay sau khi đổi mật khẩu thành công. |
| 10 | **Exception Flow** | 2a. Admin vô tình thao tác tự khóa tài khoản của chính mình -> hệ thống cảnh báo và từ chối thao tác để đảm bảo an toàn vận hành.<br>2b. Admin gán vai trò `ROLE_MANAGER` mà không chọn chi nhánh công tác -> hệ thống từ chối và yêu cầu chọn chi nhánh.<br>1b. Liên kết đổi mật khẩu không tồn tại hoặc đã hết hạn -> hệ thống báo lỗi và đề nghị liên hệ Admin để cấp lại.<br>1c. Mật khẩu tạm nhập vào không khớp với mật khẩu Admin đã cấp -> hệ thống từ chối xác nhận. |
| 11 | **Post-condition** | Vai trò, chi nhánh công tác (đối với Quản lý chi nhánh) và trạng thái hoạt động của tài khoản được cập nhật tức thì; mật khẩu mới do người dùng tự đặt được ghi nhận an toàn. |
| 12 | **NFR liên quan** | REQ-036 (Security RBAC), REQ-041 (Auditing) |

---

## UC26 - Thiết lập chính sách VIP

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC26 |
| 2 | **Tên Use Case** | Thiết lập chính sách VIP |
| 3 | **Mô tả ngắn** | Chủ chuỗi / Admin cấu hình hạn mức chi tiêu tích lũy, hệ số tích điểm và tỷ lệ chiết khấu cho từng hạng thành viên VIP toàn chuỗi; Quản lý chi nhánh có thể ghi đè ưu đãi riêng cho chi nhánh mình. |
| 4 | **Actor chính** | Chủ chuỗi / Quản trị viên (Admin), Quản lý chi nhánh (Manager) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Người dùng đã đăng nhập với quyền `ROLE_ADMIN` (cấu hình toàn chuỗi) hoặc `ROLE_MANAGER` (ghi đè riêng chi nhánh). |
| 7 | **Trigger** | Chọn menu "Chính sách VIP" tại `/admin/vip-policy` (Admin) hoặc `/manager/vip-policy` (Manager). |
| 8 | **Main Flow** | 1. Xem bảng định mức các hạng thành viên hiện tại (`STANDARD`, `SILVER`, `GOLD`, `PLATINUM`) trong bảng `membership_tier_policies`.<br>2. Điều chỉnh các tiêu chí: mức tổng chi tiêu tối thiểu, % giảm giá phòng, hệ số nhân điểm, giá trị quy đổi điểm, tín dụng dịch vụ (service credit) và quyền lợi giờ check-in/out linh hoạt.<br>3. Nhấn "Lưu chính sách".<br>4. Hệ thống kiểm tra dữ liệu và cập nhật bản ghi trong `membership_tier_policies`.<br>5. Hiển thị thông báo cập nhật chính sách VIP thành công. |
| 9 | **Alternative Flow** | 2a. Quản lý chi nhánh chọn "Khôi phục theo mặc định chuỗi" (`/manager/vip-policy/reset/{rank}`) để gỡ bỏ cấu hình ghi đè của chi nhánh. |
| 10 | **Exception Flow** | 2a. Tỷ lệ % giảm giá nhập số âm hoặc vượt quá 100% -> hiển thị thông báo lỗi kiểm thực dữ liệu. |
| 11 | **Post-condition** | Chính sách VIP mới được lưu và áp dụng tự động cho toàn bộ các đơn đặt phòng mới trong chuỗi. |
| 12 | **NFR liên quan** | REQ-036 (Security) |

---

## UC27 - Quản lý danh mục dùng chung

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC27 |
| 2 | **Tên Use Case** | Quản lý danh mục dùng chung |
| 3 | **Mô tả ngắn** | Chủ chuỗi / Admin chuẩn hóa danh mục tiện nghi phòng và nhóm dịch vụ mẫu để các chi nhánh áp dụng đồng bộ. |
| 4 | **Actor chính** | Chủ chuỗi / Quản trị viên (Admin) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Quản trị viên đã đăng nhập vào hệ thống. |
| 7 | **Trigger** | Admin chọn mục "Danh mục chuẩn toàn hệ thống" (`/admin/master-data`). |
| 8 | **Main Flow** | 1. Admin xem danh mục tiện nghi phòng chuẩn (Wi-Fi, Tivi 4K, Điều hòa, Bồn tắm...) và nhóm dịch vụ (Spa, Ẩm thực, Đưa đón...).<br>2. Admin thêm mới tiện nghi: nhập tên, mã tiện nghi và chọn mã icon class Bootstrap Icons tương ứng.<br>3. Hệ thống lưu vào bảng `amenities`.<br>4. Tiện nghi mới ngay lập tức hiển thị khả dụng trong danh sách lựa chọn của tất cả các chi nhánh khi cấu hình loại phòng. |
| 9 | **Alternative Flow** | 1a. Admin thêm mới hoặc sửa đổi nhóm danh mục dịch vụ trong bảng `service_categories`. |
| 10 | **Exception Flow** | 2a. Trùng mã tiện nghi (`amenity_code`) -> hiển thị thông báo lỗi trùng lặp mã. |
| 11 | **Post-condition** | Danh mục tiện ích và dịch vụ chuẩn toàn hệ thống được cập nhật đồng bộ cho toàn bộ các chi nhánh. |
| 12 | **NFR liên quan** | REQ-038 (Maintainability) |

---

## UC28 - Kiểm duyệt đánh giá

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC28 |
| 2 | **Tên Use Case** | Kiểm duyệt đánh giá |
| 3 | **Mô tả ngắn** | Chủ chuỗi / Admin rà soát và ẩn/xóa các nhận xét của khách hàng vi phạm tiêu chuẩn cộng đồng để bảo vệ uy tín thương hiệu. |
| 4 | **Actor chính** | Chủ chuỗi / Quản trị viên (Admin) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Quản trị viên đã đăng nhập vào hệ thống. |
| 7 | **Trigger** | Admin chọn menu "Kiểm duyệt nhận xét & Đánh giá" (`/admin/reviews`). |
| 8 | **Main Flow** | 1. Admin xem danh sách toàn bộ đánh giá của khách hàng gửi về từ mọi chi nhánh trong chuỗi.<br>2. Admin rà soát các đánh giá bị báo cáo spam hoặc chứa nội dung tiêu cực bất thường.<br>3. Khi phát hiện bình luận chứa từ ngữ thô tục, công kích cá nhân hoặc quảng cáo spam, Admin chọn "Ẩn đánh giá" hoặc "Xóa đánh giá".<br>4. Hệ thống cập nhật trạng thái hiển thị của bản ghi trong bảng `reviews`.<br>5. Đánh giá bị ẩn sẽ không còn hiển thị trên giao diện công khai của khách hàng. |
| 9 | **Alternative Flow** | 3a. Đánh giá phản ánh đúng thực tế -> Admin giữ nguyên hiển thị và nhắc nhở chi nhánh cải thiện dịch vụ. |
| 10 | **Exception Flow** | - |
| 11 | **Post-condition** | Trạng thái hiển thị của đánh giá được cập nhật; môi trường phản hồi văn minh và uy tín thương hiệu chuỗi được bảo vệ. |
| 12 | **NFR liên quan** | REQ-036 (Security), REQ-041 (Auditing) |

---

## UC29 - Xem báo cáo tài chính toàn chuỗi

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC29 |
| 2 | **Tên Use Case** | Xem báo cáo tài chính toàn chuỗi |
| 3 | **Mô tả ngắn** | Chủ chuỗi / Admin phân tích doanh thu hợp nhất, so sánh hiệu quả kinh doanh giữa các chi nhánh và xuất báo cáo tài chính. |
| 4 | **Actor chính** | Chủ chuỗi / Quản trị viên (Admin) |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Quản trị viên đã đăng nhập với vai trò `ROLE_ADMIN`. |
| 7 | **Trigger** | Admin chọn menu "Báo cáo tài chính toàn chuỗi" (`/admin/reports/financial`). |
| 8 | **Main Flow** | 1. Admin chọn khoảng thời gian báo cáo (tháng, quý, năm) và tiêu chí so sánh.<br>2. Hệ thống tổng hợp dữ liệu doanh thu tiền phòng, doanh thu dịch vụ và tỷ lệ lấp đầy từ toàn bộ các chi nhánh.<br>3. Hiển thị bảng số liệu so sánh đa chi nhánh cùng các biểu đồ phân tích cơ cấu doanh thu (Donut Chart) và xu hướng tăng trưởng (Line Chart).<br>4. Admin nhấn "Xuất báo cáo" để kết xuất file Excel/PDF chi tiết phục vụ cuộc họp ban điều hành. |
| 9 | **Alternative Flow** | - |
| 10 | **Exception Flow** | 1a. Lỗi truy vấn tổng hợp dữ liệu quy mô lớn -> hệ thống hiển thị thông báo lỗi và tự động giới hạn phạm vi truy vấn. |
| 11 | **Post-condition** | Báo cáo tài chính hợp nhất toàn chuỗi được hiển thị đầy đủ và hỗ trợ xuất file lưu trữ chính thức. |
| 12 | **NFR liên quan** | REQ-035 (Performance), REQ-041 (Auditing) |

---

## UC30 - Tải lên hình ảnh (Sub-UC)

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC30 |
| 2 | **Tên Use Case** | Tải lên hình ảnh |
| 3 | **Mô tả ngắn** | Use Case con hỗ trợ tải file ảnh lên dịch vụ đám mây, tối ưu hóa định dạng, kích thước và trả về URL CDN. |
| 4 | **Actor chính** | Khách hàng thành viên, Quản lý chi nhánh, Chủ chuỗi / Admin |
| 5 | **Actor phụ** | Dịch vụ lưu trữ đám mây (Cloud Storage) |
| 6 | **Pre-condition** | Được gọi thông qua quan hệ `«include»` từ các Use Case nghiệp vụ chính (UC11, UC15, UC18, UC24). |
| 7 | **Trigger** | Người dùng nhấn chọn tải tệp ảnh lên từ thiết bị. |
| 8 | **Main Flow** | 1. Hệ thống tiếp nhận file ảnh tải lên từ client.<br>2. Hệ thống kiểm tra dung lượng (<= 5MB) và định dạng tệp (JPG, PNG, WebP).<br>3. Hệ thống gọi Cloud Storage API (`CloudinaryStorageService`) để đẩy ảnh lên kho lưu trữ đám mây.<br>4. Dịch vụ đám mây xử lý tối ưu và trả về `ImageUploadResultDTO` (`imageUrl`, `cloudinaryPublicId`, `format`, `bytes`).<br>5. Hệ thống lưu đường dẫn ảnh vào bản ghi tương ứng trong CSDL. |
| 9 | **Alternative Flow** | 3a. Khi biến môi trường Cloudinary chưa được cấu hình (môi trường dev/test) -> hệ thống tự động fallback lưu tệp vào thư mục đĩa cục bộ (`app.upload.local-dir`) và trả về URL `/uploads/...`. |
| 10 | **Exception Flow** | 2a. Dung lượng tệp vượt quá 5MB -> trả về lỗi 413 Payload Too Large.<br>2b. Tệp không phải là định dạng hình ảnh hợp lệ -> trả về lỗi 415 Unsupported Media Type.<br>3a. Dịch vụ lưu trữ đám mây gặp sự cố kết nối -> báo lỗi tải ảnh thất bại và ghi log hệ thống. |
| 11 | **Post-condition** | File ảnh được lưu trữ an toàn trên đám mây; đường dẫn URL được ghi nhận vào CSDL. |
| 12 | **NFR liên quan** | REQ-039 (Performance Media Storage) |

---

## UC31 - Gửi email thông báo (Sub-UC)

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC31 |
| 2 | **Tên Use Case** | Gửi email thông báo |
| 3 | **Mô tả ngắn** | Use Case con tự động khởi tạo và phát thư điện tử thông báo đến hòm thư người dùng khi phát sinh sự kiện nghiệp vụ. |
| 4 | **Actor chính** | Hệ thống (System) |
| 5 | **Actor phụ** | Dịch vụ Email (Email Service) |
| 6 | **Pre-condition** | Được gọi tự động thông qua quan hệ `«include»` từ các Use Case nghiệp vụ chính (UC01, UC04, UC09, UC14). |
| 7 | **Trigger** | Sự kiện nghiệp vụ tương ứng hoàn thành thành công trong hệ thống. |
| 8 | **Main Flow** | 1. Hệ thống chuẩn bị dữ liệu sự kiện và nạp mẫu email Thymeleaf tương ứng (chào mừng thành viên, OTP khôi phục mật khẩu, xác nhận đặt phòng, thông báo hủy phòng).<br>2. Hệ thống điền các thông tin cá nhân hóa (họ tên khách, mã đơn, số tiền, thời gian nhận/trả phòng).<br>3. Hệ thống đưa email vào hàng đợi xử lý bất đồng bộ (Async Task).<br>4. Dịch vụ Email tiếp nhận và chuyển phát thư điện tử đến địa chỉ email của người nhận.<br>5. Hệ thống ghi nhận nhật ký gửi email thành công. |
| 9 | **Alternative Flow** | - |
| 10 | **Exception Flow** | 4a. Địa chỉ email người nhận không tồn tại hoặc máy chủ SMTP gặp sự cố kết nối -> ghi nhật ký lỗi gửi thư; không làm gián đoạn hay rollback giao dịch nghiệp vụ chính. |
| 11 | **Post-condition** | Thư điện tử thông báo được gửi thành công đến hòm thư người dùng; bản ghi nhật ký gửi mail được lưu trữ. |
| 12 | **NFR liên quan** | REQ-037 (Reliability) |

---

## UC32 - Đặt phòng tại quầy & Thực hiện check-in (FO02, FO03)

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC32 |
| 2 | **Tên Use Case** | Đặt phòng tại quầy & Thực hiện check-in |
| 3 | **Mô tả ngắn** | Lễ tân tạo đơn đặt trực tiếp cho khách vãng lai tại quầy (Walk-in) hoặc xác minh giấy tờ và bàn giao phòng vật lý đúng hạng cho đơn đã xác nhận. |
| 4 | **Actor chính** | Lễ tân / Quản lý chi nhánh |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Đơn thuộc chi nhánh đang đăng nhập, ở trạng thái `CONFIRMED` (với Check-in) hoặc có phòng trống sạch cùng hạng (với Walk-in). |
| 7 | **Trigger** | Chọn Check-in tại `/reception/bookings` (`/reception/check-in/{bookingId}`) hoặc mở tạo đơn tại `/reception/walk-in`. |
| 8 | **Main Flow** | Mở `/reception/check-in/{bookingId}`; đối chiếu CCCD/Hộ chiếu; chọn phòng sạch cho từng chi tiết đặt; xác nhận. Hệ thống gán phòng, ghi `actual_check_in`, chuyển đơn sang `CHECKED_IN`, phòng sang `OCCUPIED` và phát sóng sự kiện WebSocket. |
| 9 | **Alternative Flow** | 1a. Khách đến trực tiếp chưa đặt trước (Walk-in): Lễ tân mở `/reception/walk-in`, nhập thông tin khách (không cần tài khoản web), chọn phòng trống, thu cọc tại quầy và tạo đơn kênh `DIRECT`.<br>2a. Giữ phòng đã gán sẵn hoặc đổi sang phòng sạch khác cùng hạng khi check-in. |
| 10 | **Exception Flow** | Giấy tờ không khớp, phòng sai hạng/bẩn/bị giữ, đơn không thuộc chi nhánh hoặc đã check-in: từ chối thao tác. |
| 11 | **Post-condition** | Đơn và mọi chi tiết đặt phòng đã nhận phòng; sơ đồ phòng chi nhánh cập nhật realtime sang `OCCUPIED`. |
| 12 | **NFR liên quan** | Phân quyền chi nhánh, khóa giao dịch chống gán trùng, REQ-037 (WebSocket). |

---

## UC33 - Ghi nhận dịch vụ phòng (FO04, Sprint 2 C2.2)

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC33 |
| 2 | **Tên Use Case** | Ghi nhận dịch vụ phòng |
| 3 | **Mô tả ngắn** | Lễ tân ghi số lượng dịch vụ cho phòng đang có khách. |
| 4 | **Actor chính** | Lễ tân / Quản lý chi nhánh |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Phòng thuộc chi nhánh và đơn ở trạng thái `CHECKED_IN`; dịch vụ đang hoạt động tại chi nhánh. |
| 7 | **Trigger** | Mở `/reception/services/record`. |
| 8 | **Main Flow** | Chọn phòng, dịch vụ, số lượng; hệ thống chụp đơn giá hiện tại, tính thành tiền và lưu `service_usages`. |
| 9 | **Alternative Flow** | Ghi nhiều lượt dịch vụ cho cùng phòng; mỗi lượt là một bản ghi riêng. |
| 10 | **Exception Flow** | Phòng đã trả, dịch vụ thuộc chi nhánh khác hoặc số lượng không hợp lệ: từ chối thao tác. |
| 11 | **Post-condition** | Dịch vụ xuất hiện trong bảng kê check-out. |
| 12 | **NFR liên quan** | Phân quyền chi nhánh, tính tiền bằng số thập phân. |

---

## UC34 - Thực hiện check-out và quyết toán (FO05, Sprint 2 C2.3)

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC34 |
| 2 | **Tên Use Case** | Thực hiện check-out và quyết toán |
| 3 | **Mô tả ngắn** | Lễ tân tổng hợp chi phí và thu khoản còn lại để trả phòng. |
| 4 | **Actor chính** | Lễ tân / Quản lý chi nhánh |
| 5 | **Actor phụ** | - |
| 6 | **Pre-condition** | Đơn thuộc chi nhánh, đang `CHECKED_IN`; lễ tân đã xác nhận nhận đủ tiền còn phải thu. |
| 7 | **Trigger** | Chọn Check-out tại `/reception/bookings`. |
| 8 | **Main Flow** | Xem tiền phòng theo đêm thực tế và dịch vụ; trừ ưu đãi, credit, cọc; chọn phương thức đã thu; xác nhận. Hệ thống ghi thanh toán cuối, đóng hóa đơn, chuyển đơn sang `CHECKED_OUT`, phòng sang `AVAILABLE/CLEANING` và mở bản in. |
| 9 | **Alternative Flow** | Cọc đã đủ toàn bộ khoản phải trả: không tạo thêm giao dịch thanh toán cuối. |
| 10 | **Exception Flow** | Cọc vượt tổng hóa đơn cần hoàn tiền, hoặc đơn đã trả: từ chối tất toán lặp. |
| 11 | **Post-condition** | Hóa đơn `PAID`; phòng chờ buồng phòng dọn. |
| 12 | **NFR liên quan** | Giao dịch nguyên tử, bản in A4; tỷ lệ VAT cấu hình được và bản in nội bộ không thay hóa đơn điện tử hợp lệ. |

---

## UC35 - Tư vấn đặt phòng qua Chatbot AI

| # | Trường | Nội dung |
|---|---|---|
| 1 | **Use Case ID** | UC35 |
| 2 | **Tên Use Case** | Tư vấn đặt phòng qua Chatbot AI |
| 3 | **Mô tả ngắn** | Khách vãng lai và khách hàng thành viên trao đổi tự nhiên với trợ lý ảo AI để hỏi chính sách khách sạn và nhận gợi ý hạng phòng phù hợp. |
| 4 | **Actor chính** | Khách vãng lai (Guest), Khách hàng thành viên (Customer) |
| 5 | **Actor phụ** | Dịch vụ AI (AI Service — Gemini API) |
| 6 | **Pre-condition** | Website đang hoạt động và widget Chatbot (`fragments/chatbot-widget.html`) sẵn sàng trên giao diện công khai. |
| 7 | **Trigger** | Người dùng mở hộp chat ở góc màn hình và gửi câu hỏi tới `POST /api/chatbot/chat`. |
| 8 | **Main Flow** | 1. Người dùng nhập câu hỏi hoặc chọn câu hỏi gợi ý nhanh (Quick Prompt).<br>2. `ChatbotApiController` chuyển yêu cầu tới `HotelChatbotService`.<br>3. `ChatbotGuardrail` kiểm tra nội dung nằm trong phạm vi nghiệp vụ khách sạn và không có dấu hiệu prompt injection.<br>4. Hệ thống nạp ngữ cảnh từ cơ sở dữ liệu (danh sách chi nhánh, hạng phòng, mức giá, chính sách cọc 50% / giữ phòng 15 phút / hủy trước 48h).<br>5. `GeminiClient` gọi Gemini API (`gemini-2.5-flash`) để tổng hợp câu trả lời tự nhiên.<br>6. Hệ thống trả về phản hồi văn bản kèm danh sách thẻ gợi ý phòng (`suggestedRooms`) có liên kết xem chi tiết. |
| 9 | **Alternative Flow** | 5a. Khi chưa cấu hình `GEMINI_API_KEY` hoặc AI API gặp sự cố tạm thời -> hệ thống trả về câu trả lời dự phòng dựa trên tri thức nội bộ và gợi ý phòng từ CSDL. |
| 10 | **Exception Flow** | 1a. Nội dung câu hỏi rỗng hoặc vượt quá độ dài cho phép -> trả về lỗi 400 Bad Request.<br>3a. Câu hỏi ngoài phạm vi khách sạn hoặc vi phạm guardrail -> từ chối lịch sự và điều hướng về các câu hỏi liên quan đến UTEHotel. |
| 11 | **Post-condition** | Người dùng nhận được câu trả lời rõ ràng và có thể nhấp trực tiếp vào thẻ hạng phòng được gợi ý để tiến hành đặt phòng. |
| 12 | **NFR liên quan** | REQ-035 (Performance), REQ-036 (Security Guardrail), REQ-040 (Usability) |
