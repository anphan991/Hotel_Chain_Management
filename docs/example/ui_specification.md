# UI Specification — Web Blog (FastAPI Backend)

Tài liệu đặc tả giao diện người dùng cho hệ thống blog. Mã màn hình đặt theo **nhóm chức năng** (tiền tố 2 ký tự + số thứ tự). Truy vết đến `use_case.md`, `uc_specifications.md`, `requirement.md`.

---

## 1. Phân tích Yêu cầu Chức năng

Dựa trên tài liệu yêu cầu (`requirement.md`) và use case (`use_case.md`), chia thành các nhóm chức năng và màn hình cần thiết:

| Nhóm chức năng | Yêu cầu chức năng cụ thể | Actor | Nguồn đối chiếu |
|---|---|---|---|
| Đăng nhập & phiên | Đăng ký, đăng nhập, đăng xuất, refresh token, phân quyền | Người đọc, Tác giả, Quản trị viên, Người đăng ký | UC01, UC02; REQ-001,002,025 |
| Xem & đọc bài viết | Danh sách bài có phân trang + lọc tag, xem chi tiết bài, view_count | Người đọc | UC07, UC08; REQ-007,008,020 |
| Tìm kiếm | Full-text search, lọc theo tag, trả rỗng không lỗi | Người đọc | UC09; REQ-009,010 |
| Bình luận & thảo luận | Bình luận, trả lời (parent_id), xóa bình luận | Người đọc | UC10, UC11, UC22; REQ-011,012,013 |
| Bookmark | Lưu/bỏ lưu bài, xem danh sách đã lưu | Người đọc | UC12; REQ-014 |
| Newsletter | Đăng ký nhận bài mới, hủy đăng ký 1 cú nhấp qua token | Người đăng ký | UC13, UC14; REQ-015,016 |
| Quản trị nội dung | Tạo/sửa/xóa bài, lưu nháp & publish, tải ảnh bìa | Tác giả | UC03–06, UC20; REQ-003,004,005,006,017 |
| Thống kê | Xem view_count và comment_count bài viết | Tác giả | UC17; REQ-020 |
| Kiểm duyệt & người dùng | Quản lý tài khoản, xóa bài/bình luận của người khác | Quản trị viên | UC15, UC16; REQ-018,019 |
| SEO / syndication | RSS feed, sitemap | Công cụ tìm kiếm / Feed reader | UC18, UC19; REQ-021,022 |
| Xác thực qua email | Email xác nhận đăng ký, email báo bài mới | Hệ thống Email (secondary) | UC21; REQ-015,016 |

---

## 2. Phân loại và Liệt kê Màn hình

**5 loại màn hình:** (1) Tra cứu & Danh sách · (2) Nhập liệu & Lưu trữ · (3) Xử lý giao dịch · (4) Kết quả & Thông báo · (5) Hệ thống / Điều hướng (nav, auth wall, error).

### 2.1 Nhóm Đăng nhập & Phiên (prefix `LG`)

| Mã | Tên màn hình | Loại | Actor | Mô tả ngắn | Nguồn truy vết |
|---|---|---|---|---|---|
| LG01 | Đăng ký tài khoản | Nhập liệu & Lưu trữ | Người đọc, Người đăng ký | Nhập email + mật khẩu tạo tài khoản; validate phía client & server. | UC01; REQ-001 |
| LG02 | Đăng nhập | Nhập liệu & Lưu trữ | Người đọc, Tác giả, Quản trị viên | Nhập email + mật khẩu; ghi nhớ phiên (refresh token TTL dài). | UC02; REQ-002 |
| LG03 | Quên/Đặt lại mật khẩu | Nhập liệu & Lưu trữ | Mọi người dùng | Yêu cầu reset link, nhập mật khẩu mới qua token. | (mở rộng UC02) |
| LG04 | Trang lỗi phiên hết hạn | Kết quả & Thông báo | Mọi người dùng | Khi token hết hạn → hiển thị thông báo và nút đăng nhập lại. | UC02; REQ-002 AC-002.3 |

### 2.2 Nhóm Xem & Đọc bài viết (prefix `RD`)

| Mã | Tên màn hình | Loại | Actor | Mô tả ngắn | Nguồn truy vết |
|---|---|---|---|---|---|
| RD01 | Trang chủ — Danh sách bài viết | Tra cứu & Danh sách | Người đọc | Danh sách bài published, phân trang 10/trang, sắp xếp theo ngày giảm dần; không đăng nhập. | UC07; REQ-007 |
| RD02 | Chi tiết bài viết | Tra cứu & Danh sách | Người đọc | Nội dung đầy đủ + metadata (title, OG, JSON-LD, slug); tăng view_count async. | UC08; REQ-008,020 |
| RD03 | Danh sách theo tag | Tra cứu & Danh sách | Người đọc | Lọc bài theo `?tag=`; empty state khi tag không tồn tại. | UC07; REQ-010 |
| RD04 | Kết quả tìm kiếm | Tra cứu & Danh sách | Người đọc | Full-text search theo từ khóa; rỗng thì hiển thị empty state (không 404). | UC09; REQ-009 |

### 2.3 Nhóm Bình luận & Thảo luận (prefix `CM`)

| Mã | Tên màn hình | Loại | Actor | Mô tả ngắn | Nguồn truy vết |
|---|---|---|---|---|---|
| CM01 | Bình luận trên bài (nhúng trong RD02) | Nhập liệu & Lưu trữ | Người đọc (đã đăng nhập) | Nhập và gửi bình luận; hiển thị danh sách bình luận. | UC10; REQ-011 |
| CM02 | Trả lời bình luận (luồng lồng) | Nhập liệu & Lưu trữ | Người đọc (đã đăng nhập) | Trả lời 1 bình luận với `parent_id`; hiển thị lồng theo luồng. | UC22; REQ-012 |
| CM03 | Xóa bình luận | Xử lý giao dịch | Chủ bình luận, Quản trị viên | Xác nhận xóa; xóa reply con theo cascade. | UC11; REQ-013 |

### 2.4 Nhóm Bookmark (prefix `BM`)

| Mã | Tên màn hình | Loại | Actor | Mô tả ngắn | Nguồn truy vết |
|---|---|---|---|---|---|
| BM01 | Danh sách bookmark của tôi | Tra cứu & Danh sách | Người đọc (đã đăng nhập) | Xem các bài đã lưu để đọc sau. | UC12; REQ-014 AC-014.3 |
| BM02 | Nút toggle bookmark (nhúng RD01/RD02) | Xử lý giao dịch | Người đọc (đã đăng nhập) | Lưu/bỏ lưu bài; phản hồi tức thì, báo lỗi nếu đã tồn tại (409). | UC12; REQ-014 |

### 2.5 Nhóm Newsletter (prefix `NL`)

| Mã | Tên màn hình | Loại | Actor | Mô tả ngắn | Nguồn truy vết |
|---|---|---|---|---|---|
| NL01 | Đăng ký nhận newsletter | Nhập liệu & Lưu trữ | Người đăng ký | Nhập email để nhận bài mới qua email; hiển thị xác nhận. | UC13; REQ-015 |
| NL02 | Xác nhận đã gửi email | Kết quả & Thông báo | Người đăng ký | "Kiểm tra hộp thư" — sau khi gửi email xác nhận. | UC13; REQ-015 AC-015.1 |
| NL03 | Xác nhận hủy đăng ký thành công | Kết quả & Thông báo | Người đăng ký | Mở từ link trong email; hiển thị đã hủy; token sai → báo lỗi 400. | UC14; REQ-016 |

### 2.6 Nhóm Quản trị Nội dung (Tác giả) (prefix `AU`)

| Mã | Tên màn hình | Loại | Actor | Mô tả ngắn | Nguồn truy vết |
|---|---|---|---|---|---|
| AU01 | Dashboard tác giả | Tra cứu & Danh sách | Tác giả | Tổng quan bài của tôi: số lượng, trạng thái, view/comment. | UC17; REQ-020 |
| AU02 | Trình soạn thảo — Tạo bài viết | Nhập liệu & Lưu trữ | Tác giả | Nhập tiêu đề + nội dung Markdown + metadata; lưu nháp. | UC03; REQ-003 |
| AU03 | Trình soạn thảo — Chỉnh sửa bài viết | Nhập liệu & Lưu trữ | Tác giả | Hiển thị bài đã chọn để sửa; chỉ chủ bài. | UC04; REQ-004 |
| AU04 | Tải lên ảnh bìa | Nhập liệu & Lưu trữ | Tác giả | Upload jpg/png/webp ≤ 5MB; hiển thị URL ảnh. | UC20; REQ-017 |
| AU05 | Quản lý trạng thái bài (nháp/xuất bản) | Xử lý giao dịch | Tác giả | Publish/unpublish; hiển thị published_at; chỉ chủ bài. | UC06; REQ-006 |
| AU06 | Xóa bài viết | Xử lý giao dịch | Tác giả, Quản trị viên | Hộp thoại xác nhận; xóa (soft-delete). | UC05; REQ-005 |
| AU07 | Thống kê bài viết | Kết quả & Thông báo | Tác giả | Số lượt xem và số bình luận của bài. | UC17; REQ-020 |

### 2.7 Nhóm Kiểm duyệt & Người dùng (Admin) (prefix `AD`)

| Mã | Tên màn hình | Loại | Actor | Mô tả ngắn | Nguồn truy vết |
|---|---|---|---|---|---|
| AD01 | Quản lý người dùng | Tra cứu & Danh sách | Quản trị viên | Danh sách người dùng; tìm theo email. | UC15; REQ-018 |
| AD02 | Chi tiết/Sửa người dùng | Nhập liệu & Lưu trữ | Quản trị viên | Đổi role/status; khóa hoặc xóa tài khoản. | UC15; REQ-018 |
| AD03 | Kiểm duyệt nội dung | Xử lý giao dịch | Quản trị viên | Xóa bài/bình luận vi phạm bất kể chủ sở hữu. | UC16; REQ-019 |

### 2.8 Nhóm Hệ thống / RSS & Sitemap (prefix `SY`)

| Mã | Tên màn hình | Loại | Actor | Mô tả ngắn | Nguồn truy vết |
|---|---|---|---|---|---|
| SY01 | RSS feed (`/rss.xml`) | Kết quả & Thông báo | Công cụ tìm kiếm / Feed reader | 20 bài published mới nhất, định dạng RSS 2.0. | UC18; REQ-021 |
| SY02 | Sitemap (`/sitemap.xml`) | Kết quả & Thông báo | Công cụ tìm kiếm | Tất cả bài published; loại draft; lastmod. | UC19; REQ-022 |
| SY03 | Trang lỗi 404 / 403 / 429 / 500 | Hệ thống / Điều hướng | Mọi người dùng | Trang lỗi thân thiện; hướng dẫn về trang chủ. | UC02/08; REQ-025,026 |

---

## 3. Sơ đồ Màn hình (Screen Flow Diagram) — Mermaid

```mermaid
flowchart TD
    Home([RD01 Trang chủ / Danh sách bài])
    Post([RD02 Chi tiết bài viết])
    Tag([RD03 Danh sách theo tag])
    Search([RD04 Kết quả tìm kiếm])
    Login([LG02 Đăng nhập])
    Register([LG01 Đăng ký])
    Reset([LG03 Quên mật khẩu])
    AuthWall{Đã đăng nhập?}
    Comment([CM01 Bình luận bài])
    Reply([CM02 Trả lời bình luận])
    DelComment[/CM03 Xóa bình luận/]
    Bookmark([BM02 Toggle bookmark])
    BMList([BM01 Danh sách bookmark của tôi])
    Newsletter([NL01 Đăng ký newsletter])
    NLSent([NL02 Xác nhận đã gửi email])
    NLDone([NL03 Xác nhận hủy đăng ký])
    AuthorDash([AU01 Dashboard tác giả])
    Editor([AU02 Trình soạn thảo tạo bài])
    EditorEdit([AU03 Trình soạn thảo chỉnh sửa])
    Upload([AU04 Tải lên ảnh bìa])
    Publish([AU05 Quản lý trạng thái bài])
    DelPost[/AU06 Xóa bài viết/]
    Stats([AU07 Thống kê bài viết])
    AdminUsers([AD01 Quản lý người dùng])
    AdminUserDetail([AD02 Chi tiết người dùng])
    Moderate([AD03 Kiểm duyệt nội dung])
    RSS[SY01 /rss.xml]
    Sitemap[SY02 /sitemap.xml]

    %% Public flow
    Home --> Post
    Home --> Tag
    Home --> Search
    Tag --> Post
    Search --> Post

    %% Auth
    Home --> AuthWall
    AuthWall -- Chưa --> Login
    Login --> Register
    Login --> Reset
    Login -- OK --> Home
    Register --> Home

    %% Comment flow
    Post --> Comment
    Comment -- Cần đăng nhập --> Login
    Comment --> Reply
    Comment --> DelComment
    Reply --> Comment
    DelComment --> Comment

    %% Bookmark flow
    Post --> Bookmark
    Bookmark -- Cần đăng nhập --> Login
    Home --> BMList
    BMList -- Cần đăng nhập --> Login
    BMList --> Post

    %% Newsletter flow
    Home --> Newsletter
    Newsletter --> NLSent
    NLSent -. email link .-> NLDone

    %% Author flow
    AuthWall -- Đã xác thực --> AuthorDash
    AuthorDash --> Editor
    AuthorDash --> EditorEdit
    Editor --> Upload
    EditorEdit --> Upload
    Editor --> Publish
    EditorEdit --> Publish
    EditorEdit --> DelPost
    AuthorDash --> Stats
    Publish -- Published --> Home

    %% Admin flow
    AuthorDash --> AdminUsers
    AdminUsers --> AdminUserDetail
    Post --> Moderate
    Moderate --> Home

    %% Syndication
    RSS
    Sitemap
```

---

## 4. Áp dụng Heuristic Evaluation (tóm tắt)

| # | Nguyên tắc Nielsen | Vấn đề tiềm ẩn | Severity | Đề xuất |
|---|---|---|---|---|
| #1 | Visibility of System Status | Khi lưu nháp/xuất bản/bình luận, không có trạng thái đang xử lý → người dùng bấm lại. | 3 | Spinner + disable nút + toast "Đã lưu"/"Xuất bản thành công". |
| #5 | Error Prevention | Form đăng ký/đăng nhập/bình luận không chặn sai trước khi gửi (ngày không hợp lệ, ký tự đặc biệt, XSS qua Markdown). | 4 | Validate client + zod schema server; bleach sanitize HTML trước render; confirm dialog khi xóa. |
| #9 | Help Users Recognize, Diagnose, and Recover from Errors | Lỗi 401/403/409/429/500 không mô tả nguyên nhân và cách khắc phục. | 3 | Toast chi tiết + nút thử lại; giữ nguyên dữ liệu đã nhập. |
| #6 | Recognition Over Recall | Người đọc phải nhớ bài đã bookmark — không có điểm truy cập nhanh. | 2 | Icon bookmark rõ ràng + sidebar "Đã lưu". |
| #3 | User Control and Freedom | Không có "Quay lại" rõ ràng từ chi tiết về danh sách; mất scroll. | 2 | Breadcrumb + nút back + giữ vị trí scroll. |
| #7 | Flexibility and Efficiency of Use | Tác giả phải nhiều bước để publish; không có phím tắt. | 2 | Publish trực tiếp từ editor; phím tắt Ctrl+S (lưu nháp), Ctrl+Enter (publish). |
| #10 | Help and Documentation | Chính sách Markdown/tag/SEO không có gợi ý. | 1 | Tooltip + trang hướng dẫn ngắn. |

---

## 5. Ưu tiên xử lý trước

1. **#5 Error Prevention** (4) — Validate + sanitize ở cả hai tầng.
2. **#1 Visibility of System Status** (3) — Spinner + disable + toast cho mọi action ghi.
3. **#9 Error Recovery** (3) — Thông báo lỗi chi tiết + giữ dữ liệu nhập.
4. **#6 Recognition Over Recall** (2) — Lối tắt bookmark/đăng nhập trên header.
