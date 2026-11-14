# Use Case Specifications — Web Blog (FastAPI Backend)

Đặc tả chi tiết từng Use Case trong `use_case.md` theo **cấu trúc 12 trường**.

**Cấu trúc 12 trường:** (1) Use Case ID · (2) Tên Use Case · (3) Mô tả ngắn · (4) Actor chính · (5) Actor phụ · (6) Pre-condition · (7) Trigger · (8) Main Flow · (9) Alternative Flow · (10) Exception Flow · (11) Post-condition · (12) NFR liên quan.

> Quy ước: `«include»`/`«extend»` tham chiếu use case liên quan; mã `REQ-xxx` tham chiếu yêu cầu trong `requirements.md`.

---

## UC01 — Đăng ký tài khoản

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC01 |
| 2 | Tên Use Case | Đăng ký tài khoản |
| 3 | Mô tả ngắn | Người dùng tạo tài khoản mới để có thể bình luận, bookmark và nhận newsletter. |
| 4 | Actor chính | Người đọc |
| 5 | Actor phụ | Hệ thống Email |
| 6 | Pre-condition | Người dùng chưa đăng nhập; email chưa tồn tại trong hệ thống. |
| 7 | Trigger | Người dùng nhấn nút "Đăng ký". |
| 8 | Main Flow | 1. Người dùng mở trang đăng ký.<br>2. Nhập email và mật khẩu.<br>3. Hệ thống kiểm tra định dạng dữ liệu.<br>4. Hệ thống hash mật khẩu (bcrypt/argon2) và tạo tài khoản.<br>5. Hệ thống gửi email xác nhận (`«include»` UC21).<br>6. Hệ thống trả về 201 Created. |
| 9 | Alternative Flow | 2a. Người dùng đăng ký qua nhà cung cấp OAuth (nếu được bật) → bỏ qua nhập mật khẩu. |
| 10 | Exception Flow | 3a. Email hoặc mật khẩu sai định dạng → trả về 422 Validation Error.<br>4a. Email đã được sử dụng → trả về 409 Conflict. |
| 11 | Post-condition | Tài khoản được lưu trong CSDL ở trạng thái active; email xác nhận đã được xếp hàng gửi. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-026 (Rate limiting), REQ-028 (Observability) |

---

## UC02 — Đăng nhập

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC02 |
| 2 | Tên Use Case | Đăng nhập |
| 3 | Mô tả ngắn | Người dùng xác thực để truy cập các tính năng yêu cầu đăng nhập. |
| 4 | Actor chính | Người đọc, Tác giả, Quản trị viên |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Người dùng đã có tài khoản active; chưa có phiên đăng nhập hợp lệ. |
| 7 | Trigger | Người dùng nhấn nút "Đăng nhập". |
| 8 | Main Flow | 1. Người dùng nhập email và mật khẩu.<br>2. Hệ thống xác minh thông tin đăng nhập.<br>3. Hệ thống sinh access token + refresh token (JWT).<br>4. Trả về token và thông tin người dùng (200 OK). |
| 9 | Alternative Flow | 3a. Người dùng yêu cầu "ghi nhớ đăng nhập" → refresh token có TTL dài hơn. |
| 10 | Exception Flow | 2a. Thông tin đăng nhập sai → trả về 401 Unauthorized.<br>2b. Vượt quá 5 lần/phút → trả về 429 Too Many Requests. |
| 11 | Post-condition | Người dùng có phiên đăng nhập hợp lệ với token còn hiệu lực. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-026 (Rate limiting), REQ-023 (Performance) |

---

## UC03 — Tạo bài viết

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC03 |
| 2 | Tên Use Case | Tạo bài viết |
| 3 | Mô tả ngắn | Tác giả tạo bài viết mới và lưu ở trạng thái nháp. |
| 4 | Actor chính | Tác giả |
| 5 | Actor phụ | Dịch vụ lưu trữ file ngoài (tùy chọn) |
| 6 | Pre-condition | Tác giả đã đăng nhập với quyền ghi bài viết. |
| 7 | Trigger | Tác giả nhấn nút "Tạo bài viết". |
| 8 | Main Flow | 1. Tác giả mở trình soạn thảo.<br>2. Nhập tiêu đề và nội dung (Markdown).<br>3. (Tùy chọn) Tải lên ảnh bìa (`«include»` UC20).<br>4. Hệ thống validate dữ liệu.<br>5. Hệ thống lưu bài viết với status = draft.<br>6. Trả về 201 Created kèm slug. |
| 9 | Alternative Flow | 2a. Tác giả nhập trực tiếp nội dung từ file Markdown có sẵn → hệ thống import. |
| 10 | Exception Flow | 4a. Thiếu tiêu đề → 422.<br>4b. Chưa xác thực → 401.<br>3a. Ảnh sai định dạng/quá dung lượng → 415/413. |
| 11 | Post-condition | Bài viết mới tồn tại ở trạng thái draft, có slug duy nhất. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-023 (Performance), REQ-028 (Observability) |

---

## UC04 — Chỉnh sửa bài viết

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC04 |
| 2 | Tên Use Case | Chỉnh sửa bài viết |
| 3 | Mô tả ngắn | Tác giả cập nhật nội dung bài viết do mình sở hữu. |
| 4 | Actor chính | Tác giả |
| 5 | Actor phụ | Dịch vụ lưu trữ file ngoài (tùy chọn) |
| 6 | Pre-condition | Tác giả đã đăng nhập và là chủ sở hữu bài viết. |
| 7 | Trigger | Tác giả nhấn nút "Chỉnh sửa" trên bài viết. |
| 8 | Main Flow | 1. Hệ thống hiển thị bài viết hiện tại.<br>2. Tác giả thay đổi nội dung/metadata.<br>3. (Tùy chọn) Thay ảnh bìa (`«include»` UC20).<br>4. Hệ thống validate và lưu thay đổi.<br>5. Trả về 200 OK. |
| 9 | Alternative Flow | 2a. Tác giả hủy thay đổi → đóng trình soạn thảo, không lưu. |
| 10 | Exception Flow | 1a. Không phải chủ bài viết → 403 Forbidden.<br>1b. Bài viết không tồn tại → 404 Not Found.<br>4a. Dữ liệu không hợp lệ → 422. |
| 11 | Post-condition | Nội dung bài viết được cập nhật; thời điểm cập nhật được ghi lại. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-028 (Observability) |

---

## UC05 — Xóa bài viết

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC05 |
| 2 | Tên Use Case | Xóa bài viết |
| 3 | Mô tả ngắn | Tác giả hoặc Admin xóa một bài viết khỏi hệ thống. |
| 4 | Actor chính | Tác giả, Quản trị viên |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Actor đã đăng nhập; là chủ bài viết hoặc có quyền Admin. |
| 7 | Trigger | Actor nhấn nút "Xóa" và xác nhận. |
| 8 | Main Flow | 1. Hệ thống hiển thị hộp thoại xác nhận.<br>2. Actor xác nhận xóa.<br>3. Hệ thống xóa (hoặc đánh dấu soft-delete) bài viết.<br>4. Trả về 204 No Content. |
| 9 | Alternative Flow | 3a. Hệ thống soft-delete → bài viết có thể khôi phục trong N ngày. |
| 10 | Exception Flow | 1a. Không phải chủ bài viết và không phải Admin → 403.<br>1b. Bài viết không tồn tại → 404. |
| 11 | Post-condition | Bài viết không còn hiển thị cho người đọc; bản ghi bị xóa/đánh dấu xóa. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-028 (Observability) |

---

## UC06 — Quản lý trạng thái bài viết

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC06 |
| 2 | Tên Use Case | Quản lý trạng thái bài viết |
| 3 | Mô tả ngắn | Tác giả chuyển bài viết giữa nháp và xuất bản, kích hoạt thông báo. |
| 4 | Actor chính | Tác giả |
| 5 | Actor phụ | Hệ thống Email |
| 6 | Pre-condition | Tác giả đã đăng nhập và là chủ bài viết. |
| 7 | Trigger | Tác giả nhấn "Xuất bản" hoặc "Gỡ xuất bản". |
| 8 | Main Flow | 1. Tác giả chọn hành động publish/unpublish.<br>2. Hệ thống đổi status tương ứng (published/draft).<br>3. Khi publish: đặt published_at và `«include»` UC21 (gửi email cho subscriber).<br>4. Trả về 200 OK. |
| 9 | Alternative Flow | 3a. Hẹn giờ xuất bản trong tương lai → status = scheduled. |
| 10 | Exception Flow | 1a. Không phải chủ bài viết → 403.<br>2a. Bài viết chưa đủ dữ liệu bắt buộc → 422. |
| 11 | Post-condition | Trạng thái bài viết được cập nhật; subscriber (nếu có) nhận thông báo khi publish. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-024 (Reliability), REQ-028 (Observability) |

---

## UC07 — Xem danh sách bài viết

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC07 |
| 2 | Tên Use Case | Xem danh sách bài viết |
| 3 | Mô tả ngắn | Người đọc duyệt danh sách bài viết đã xuất bản, có phân trang và lọc theo tag. |
| 4 | Actor chính | Người đọc |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Không yêu cầu đăng nhập. |
| 7 | Trigger | Người đọc truy cập trang chủ hoặc nhấn "Bài viết". |
| 8 | Main Flow | 1. Người đọc mở danh sách bài viết.<br>2. Hệ thống truy vấn bài viết published, sắp xếp theo ngày giảm dần.<br>3. Hệ thống phân trang (mặc định 10/trang).<br>4. Trả về danh sách + tổng số bài (200 OK). |
| 9 | Alternative Flow | 2a. Người đọc lọc theo tag (`?tag=python`) → chỉ trả bài có tag đó.<br>2b. `«extend»` UC09 khi người đọc tìm kiếm từ trang danh sách. |
| 10 | Exception Flow | 3a. Tham số limit không hợp lệ (>100) → 422.<br>3b. Trang vượt phạm vi → trả danh sách rỗng. |
| 11 | Post-condition | Người đọc thấy danh sách bài viết đã xuất bản. |
| 12 | NFR liên quan | REQ-023 (Performance), REQ-030 (Responsive), REQ-024 (Reliability) |

---

## UC08 — Xem chi tiết bài viết

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC08 |
| 2 | Tên Use Case | Xem chi tiết bài viết |
| 3 | Mô tả ngắn | Người đọc xem nội dung đầy đủ của một bài viết đã xuất bản. |
| 4 | Actor chính | Người đọc |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Bài viết tồn tại và ở trạng thái published. |
| 7 | Trigger | Người đọc nhấn vào tiêu đề bài viết. |
| 8 | Main Flow | 1. Người đọc mở bài viết theo slug.<br>2. Hệ thống truy vấn bài viết published.<br>3. Hệ thống tăng view_count bất đồng bộ.<br>4. Trả về nội dung đầy đủ + metadata (200 OK). |
| 9 | Alternative Flow | 3a. Tác giả xem bài nháp của chính mình → cho phép xem trước. |
| 10 | Exception Flow | 2a. Slug không tồn tại → 404.<br>2b. Bài viết là draft và người xem không phải chủ → 404. |
| 11 | Post-condition | Nội dung bài viết được hiển thị; view_count tăng. |
| 12 | NFR liên quan | REQ-023 (Performance), REQ-031 (SEO), REQ-030 (Responsive) |

---

## UC09 — Tìm kiếm bài viết

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC09 |
| 2 | Tên Use Case | Tìm kiếm bài viết |
| 3 | Mô tả ngắn | Người đọc tìm bài viết theo từ khóa. |
| 4 | Actor chính | Người đọc |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Không yêu cầu đăng nhập. |
| 7 | Trigger | Người đọc nhập từ khóa và nhấn "Tìm". |
| 8 | Main Flow | 1. Người đọc nhập từ khóa.<br>2. Hệ thống thực thi full-text search (tsvector/tsquery).<br>3. Hệ thống trả về danh sách bài published khớp (200 OK). |
| 9 | Alternative Flow | 2a. `«extend»` UC07 — tìm kiếm là biến thể mở rộng của xem danh sách (kết quả cũng phân trang). |
| 10 | Exception Flow | 1a. Từ khóa rỗng → 422.<br>2a. Không có kết quả → trả danh sách rỗng (không phải 404). |
| 11 | Post-condition | Người đọc thấy các bài viết liên quan đến từ khóa. |
| 12 | NFR liên quan | REQ-023 (Performance), REQ-028 (Observability) |

---

## UC10 — Bình luận bài viết

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC10 |
| 2 | Tên Use Case | Bình luận bài viết |
| 3 | Mô tả ngắn | Người đọc để lại bình luận trên một bài viết. |
| 4 | Actor chính | Người đọc |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Người dùng đã đăng nhập; bài viết tồn tại và published. |
| 7 | Trigger | Người đọc nhấn "Gửi bình luận". |
| 8 | Main Flow | 1. Người đọc nhập nội dung bình luận.<br>2. Hệ thống validate nội dung.<br>3. Hệ thống lưu bình luận gắn với bài viết và người dùng.<br>4. Trả về 201 Created. |
| 9 | Alternative Flow | 1a. `«extend»` UC22 — người đọc trả lời một bình luận khác (parent_id). |
| 10 | Exception Flow | 2a. Nội dung rỗng → 422.<br>1b. Chưa xác thực → 401.<br>3a. Vượt rate limit → 429. |
| 11 | Post-condition | Bình luận xuất hiện dưới bài viết; comment_count tăng. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-026 (Rate limiting), REQ-023 (Performance) |

---

## UC11 — Xóa bình luận

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC11 |
| 2 | Tên Use Case | Xóa bình luận |
| 3 | Mô tả ngắn | Chủ bình luận hoặc Admin xóa một bình luận. |
| 4 | Actor chính | Người đọc, Quản trị viên |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Actor đã đăng nhập; là chủ bình luận hoặc có quyền Admin. |
| 7 | Trigger | Actor nhấn nút "Xóa" trên bình luận. |
| 8 | Main Flow | 1. Hệ thống hiển thị xác nhận.<br>2. Actor xác nhận.<br>3. Hệ thống xóa bình luận (và các reply con nếu có).<br>4. Trả về 204 No Content. |
| 9 | Alternative Flow | 3a. Xóa mềm (soft-delete) → hiển thị "bình luận đã xóa". |
| 10 | Exception Flow | 1a. Không phải chủ bình luận và không phải Admin → 403.<br>1b. Bình luận không tồn tại → 404. |
| 11 | Post-condition | Bình luận không còn hiển thị; comment_count cập nhật. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-028 (Observability) |

---

## UC12 — Lưu bài viết bookmark

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC12 |
| 2 | Tên Use Case | Lưu bài viết bookmark |
| 3 | Mô tả ngắn | Người đọc lưu bài viết để đọc lại sau. |
| 4 | Actor chính | Người đọc |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Người dùng đã đăng nhập; bài viết tồn tại. |
| 7 | Trigger | Người đọc nhấn biểu tượng "Bookmark". |
| 8 | Main Flow | 1. Người đọc chọn bookmark bài viết.<br>2. Hệ thống lưu quan hệ (user, post).<br>3. Trả về 201 Created. |
| 9 | Alternative Flow | 1a. Người đọc mở danh sách bookmark (`GET /me/bookmarks`) → xem các bài đã lưu. |
| 10 | Exception Flow | 2a. Bookmark đã tồn tại → 409 Conflict.<br>1b. Chưa xác thực → 401. |
| 11 | Post-condition | Bài viết nằm trong danh sách bookmark của người dùng. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-023 (Performance) |

---

## UC13 — Đăng ký nhận newsletter

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC13 |
| 2 | Tên Use Case | Đăng ký nhận newsletter |
| 3 | Mô tả ngắn | Người dùng đăng ký nhận email khi có bài viết mới. |
| 4 | Actor chính | Người đăng ký |
| 5 | Actor phụ | Hệ thống Email |
| 6 | Pre-condition | Email chưa tồn tại trong danh sách subscriber. |
| 7 | Trigger | Người dùng nhập email và nhấn "Đăng ký nhận tin". |
| 8 | Main Flow | 1. Người dùng nhập email.<br>2. Hệ thống validate email.<br>3. Hệ thống lưu subscriber và sinh unsubscribe token.<br>4. `«include»` UC21 — gửi email xác nhận.<br>5. Trả về 201 Created. |
| 9 | Alternative Flow | 2a. Xác nhận double opt-in qua link trong email trước khi kích hoạt. |
| 10 | Exception Flow | 2a. Email sai định dạng → 422.<br>3a. Email đã đăng ký → 409 Conflict. |
| 11 | Post-condition | Email nằm trong danh sách subscriber; email xác nhận đã gửi. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-026 (Rate limiting) |

---

## UC14 — Hủy đăng ký newsletter

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC14 |
| 2 | Tên Use Case | Hủy đăng ký newsletter |
| 3 | Mô tả ngắn | Người đăng ký hủy nhận email với một cú nhấp. |
| 4 | Actor chính | Người đăng ký |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Người dùng có unsubscribe token hợp lệ trong email đã nhận. |
| 7 | Trigger | Người dùng nhấn link "Hủy đăng ký" trong email. |
| 8 | Main Flow | 1. Hệ thống nhận token từ URL.<br>2. Hệ thống xác minh token.<br>3. Hệ thống xóa/đánh dấu unsubscribed subscriber.<br>4. Hiển thị trang xác nhận hủy thành công. |
| 9 | Alternative Flow | 1a. Hủy trực tiếp từ trang cài đặt tài khoản (nếu đã đăng nhập). |
| 10 | Exception Flow | 2a. Token không hợp lệ/hết hạn → trả về 400 Bad Request. |
| 11 | Post-condition | Subscriber không còn nhận email newsletter. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-028 (Observability) |

---

## UC15 — Quản lý người dùng

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC15 |
| 2 | Tên Use Case | Quản lý người dùng |
| 3 | Mô tả ngắn | Admin xem, khóa hoặc xóa tài khoản người dùng. |
| 4 | Actor chính | Quản trị viên |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Actor đã đăng nhập với vai trò Admin. |
| 7 | Trigger | Admin mở trang quản trị người dùng. |
| 8 | Main Flow | 1. Admin xem danh sách người dùng.<br>2. Admin chọn một tài khoản.<br>3. Admin thực hiện hành động (xem/khóa/xóa).<br>4. Hệ thống cập nhật và trả về kết quả (200/204). |
| 9 | Alternative Flow | 3a. Admin đổi vai trò người dùng (reader ↔ author). |
| 10 | Exception Flow | 1a. Không phải Admin → 403 Forbidden.<br>3a. Xóa tài khoản không tồn tại → 404. |
| 11 | Post-condition | Danh sách/tài khoản người dùng được cập nhật theo hành động của Admin. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-028 (Observability), REQ-027 (Backup) |

---

## UC16 — Kiểm duyệt nội dung

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC16 |
| 2 | Tên Use Case | Kiểm duyệt nội dung |
| 3 | Mô tả ngắn | Admin xóa bài viết hoặc bình luận vi phạm của bất kỳ người dùng nào. |
| 4 | Actor chính | Quản trị viên |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Actor đã đăng nhập với vai trò Admin; nội dung mục tiêu tồn tại. |
| 7 | Trigger | Admin chọn "Xóa" trên bài viết/bình luận vi phạm. |
| 8 | Main Flow | 1. Admin xác định nội dung vi phạm.<br>2. Admin xác nhận xóa.<br>3. Hệ thống xóa nội dung bất kể chủ sở hữu.<br>4. Trả về 204 No Content. |
| 9 | Alternative Flow | 2a. Admin ẩn nội dung thay vì xóa (status = hidden). |
| 10 | Exception Flow | 1a. Không phải Admin → 403.<br>1b. Nội dung không tồn tại → 404. |
| 11 | Post-condition | Nội dung vi phạm bị gỡ khỏi hệ thống; hành động được ghi log kiểm duyệt. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-028 (Observability) |

---

## UC17 — Xem thống kê bài viết

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC17 |
| 2 | Tên Use Case | Xem thống kê bài viết |
| 3 | Mô tả ngắn | Tác giả xem lượt xem và số bình luận của bài viết mình. |
| 4 | Actor chính | Tác giả |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Tác giả đã đăng nhập và là chủ bài viết. |
| 7 | Trigger | Tác giả mở trang thống kê của bài viết. |
| 8 | Main Flow | 1. Tác giả chọn bài viết.<br>2. Hệ thống truy vấn view_count và comment_count.<br>3. Trả về số liệu thống kê (200 OK). |
| 9 | Alternative Flow | 2a. Xem thống kê tổng hợp toàn blog (nếu là Admin). |
| 10 | Exception Flow | 1a. Không phải chủ bài viết và không phải Admin → 403.<br>1b. Bài viết không tồn tại → 404. |
| 11 | Post-condition | Tác giả thấy số liệu tương tác của bài viết. |
| 12 | NFR liên quan | REQ-023 (Performance), REQ-028 (Observability) |

---

## UC18 — Cung cấp RSS feed

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC18 |
| 2 | Tên Use Case | Cung cấp RSS feed |
| 3 | Mô tả ngắn | Hệ thống xuất RSS 2.0 để người đọc/aggregator theo dõi bài mới. |
| 4 | Actor chính | Công cụ tìm kiếm / Feed reader |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Có ít nhất một bài viết published. |
| 7 | Trigger | Feed reader gửi request `GET /rss.xml`. |
| 8 | Main Flow | 1. Hệ thống nhận request feed.<br>2. Hệ thống tổng hợp 20 bài published mới nhất.<br>3. Sinh nội dung RSS 2.0 hợp lệ.<br>4. Trả về 200 OK (application/rss+xml). |
| 9 | Alternative Flow | 2a. Hỗ trợ Atom feed ở endpoint tương ứng. |
| 10 | Exception Flow | 1a. Lỗi sinh feed → 500, ghi log lỗi. |
| 11 | Post-condition | Feed được trả về và có thể được reader parse; bài mới xuất hiện trong feed. |
| 12 | NFR liên quan | REQ-031 (SEO), REQ-023 (Performance), REQ-024 (Reliability) |

---

## UC19 — Cung cấp Sitemap

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC19 |
| 2 | Tên Use Case | Cung cấp Sitemap |
| 3 | Mô tả ngắn | Hệ thống xuất sitemap để công cụ tìm kiếm index blog. |
| 4 | Actor chính | Công cụ tìm kiếm |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Có ít nhất một bài viết published. |
| 7 | Trigger | Crawler gửi request `GET /sitemap.xml`. |
| 8 | Main Flow | 1. Hệ thống nhận request sitemap.<br>2. Hệ thống tổng hợp tất cả bài published.<br>3. Sinh sitemap hợp lệ (lastmod, priority).<br>4. Trả về 200 OK (application/xml). |
| 9 | Alternative Flow | 2a. Với blog lớn, tách sitemap index + nhiều sitemap con. |
| 10 | Exception Flow | 1a. Lỗi sinh sitemap → 500, ghi log lỗi. |
| 11 | Post-condition | Sitemap được trả về; bài chuyển sang draft không còn xuất hiện. |
| 12 | NFR liên quan | REQ-031 (SEO), REQ-023 (Performance) |

---

## UC20 — Tải lên ảnh bìa

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC20 |
| 2 | Tên Use Case | Tải lên ảnh bìa *(sub-UC, `«include»` từ UC03/UC04)* |
| 3 | Mô tả ngắn | Tác giả tải lên ảnh bìa cho bài viết. |
| 4 | Actor chính | Tác giả |
| 5 | Actor phụ | Dịch vụ lưu trữ file ngoài (S3/MinIO) |
| 6 | Pre-condition | Tác giả đã đăng nhập và đang ở trình soạn thảo. |
| 7 | Trigger | Tác giả chọn file ảnh và nhấn "Tải lên". |
| 8 | Main Flow | 1. Tác giả chọn file ảnh.<br>2. Hệ thống validate định dạng và dung lượng.<br>3. Hệ thống lưu file và trả về URL.<br>4. Trả về 201 Created kèm URL. |
| 9 | Alternative Flow | 3a. Nén/tối ưu ảnh trước khi lưu. |
| 10 | Exception Flow | 2a. File > 5MB → 413 Payload Too Large.<br>2b. File không phải ảnh → 415 Unsupported Media Type.<br>1a. Chưa xác thực → 401. |
| 11 | Post-condition | Ảnh được lưu và URL sẵn sàng gán vào bài viết. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-023 (Performance) |

---

## UC21 — Gửi email thông báo

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC21 |
| 2 | Tên Use Case | Gửi email thông báo *(sub-UC, `«include»` từ UC06/UC13)* |
| 3 | Mô tả ngắn | Hệ thống gửi email xác nhận hoặc thông báo bài mới cho subscriber. |
| 4 | Actor chính | Hệ thống Email |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Có danh sách người nhận hợp lệ; template email sẵn sàng. |
| 7 | Trigger | Sự kiện: đăng ký newsletter (UC13) hoặc xuất bản bài mới (UC06). |
| 8 | Main Flow | 1. Hệ thống đưa tác vụ gửi email vào hàng đợi (Celery).<br>2. Worker lấy tác vụ và render template.<br>3. Gửi email qua dịch vụ email.<br>4. Ghi log kết quả gửi. |
| 9 | Alternative Flow | 3a. Gửi theo lô (batch) cho nhiều subscriber khi publish bài mới. |
| 10 | Exception Flow | 3a. Dịch vụ email lỗi → retry với backoff; sau N lần → đánh dấu failed và alert. |
| 11 | Post-condition | Email được gửi (hoặc đánh dấu thất bại); log ghi nhận trạng thái. |
| 12 | NFR liên quan | REQ-024 (Reliability), REQ-028 (Observability) |

---

## UC22 — Trả lời bình luận

| # | Trường | Nội dung |
|---|---|---|
| 1 | Use Case ID | UC22 |
| 2 | Tên Use Case | Trả lời bình luận *(sub-UC, `«extend»` UC10)* |
| 3 | Mô tả ngắn | Người đọc trả lời một bình luận, tạo thảo luận theo luồng. |
| 4 | Actor chính | Người đọc |
| 5 | Actor phụ | — |
| 6 | Pre-condition | Đã đăng nhập; bình luận cha tồn tại và thuộc bài viết hiện tại. |
| 7 | Trigger | Người đọc nhấn "Trả lời" trên một bình luận. |
| 8 | Main Flow | 1. Người đọc nhập nội dung trả lời.<br>2. Hệ thống gắn parent_id là bình luận cha.<br>3. Hệ thống lưu reply.<br>4. Trả về 201 Created. |
| 9 | Alternative Flow | 1a. Trả lời lồng nhiều cấp (nếu được cấu hình giới hạn độ sâu). |
| 10 | Exception Flow | 2a. Parent thuộc bài viết khác → 400 Bad Request.<br>2b. Nội dung rỗng → 422.<br>1a. Chưa xác thực → 401. |
| 11 | Post-condition | Reply xuất hiện dưới bình luận cha. |
| 12 | NFR liên quan | REQ-025 (Security), REQ-026 (Rate limiting) |
