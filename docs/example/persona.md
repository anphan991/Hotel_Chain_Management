# Personas — Web Blog (FastAPI Backend Practice)

Tài liệu mô tả các nhóm người dùng chính của hệ thống blog, dùng cho phân tích yêu cầu và thiết kế tính năng backend.

---

## 1. Người đọc (Reader)

### Persona A — Minh (Sinh viên IT)

- **Tên:** Nguyễn Văn Minh
- **Tuổi:** 20
- **Giới tính:** Nam
- **Nghề nghiệp:** Sinh viên năm 3, chuyên ngành Công nghệ Thông tin
- **Hành vi:** Đọc blog để học thêm về lập trình, tìm kiếm bài viết theo chủ đề, lưu bài yêu thích, đọc trên điện thoại khi đi học.
- **Goals:**
  - Tìm nhanh bài viết liên quan đến chủ đề đang học (ví dụ: FastAPI, OS).
  - Đọc bài viết có code mẫu rõ ràng, có thể copy nhanh.
  - Theo dõi bài mới mà không phải vào web mỗi ngày (RSS/email).
- **Pain Points:**
  - Khó tìm bài cũ khi blog có nhiều bài, không có tìm kiếm/lọc theo tag.
  - Không có dark mode → đọc ban đêm mỏi mắt.
  - Không biết bài viết có cập nhật mới hay không (không có "updated date").

### Persona B — Linh (Developer đi làm)

- **Tên:** Trần Thị Linh
- **Tuổi:** 27
- **Giới tính:** Nữ
- **Nghề nghiệp:** Backend Developer (3 năm kinh nghiệm)
- **Hành vi:** Đọc blog để cập nhật kiến thức mới, bookmark bài hay, đôi khi bình luận góp ý.
- **Goals:**
  - Đọc bài viết chuyên sâu với ví dụ thực tế và best practices.
  - Bình luận, đặt câu hỏi trực tiếp với tác giả.
  - Chia sẻ bài viết lên mạng xã hội dễ dàng.
- **Pain Points:**
  - Không có bình luận → không thể thảo luận/hỏi đáp.
  - Không có thời gian đọc (reading time) → khó ước lượng thời gian.
  - Ảnh/code không responsive tốt trên mobile.

---

## 2. Người tạo nội dung (Author / Creator)

### Persona C — Hoàng (Chủ blog / Tác giả)

- **Tên:** Lê Hoàng Anh
- **Tuổi:** 22
- **Giới tính:** Nam
- **Nghề nghiệp:** Sinh viên / Developer tự do, chủ sở hữu blog
- **Hành vi:** Viết bài bằng Markdown, quản lý bài viết, xuất bản khi hoàn thành, theo dõi lượt đọc.
- **Goals:**
  - Viết và xuất bản bài viết nhanh chóng với Markdown + preview.
  - Quản lý trạng thái bài (draft / published / archived).
  - Theo dõi thống kê cơ bản (lượt xem, bài phổ biến).
- **Pain Points:**
  - Hiện tại phải build thủ công và deploy → mất thời gian, dễ lỗi.
  - Không có hệ thống draft/review → bài chưa hoàn thiện dễ bị publish nhầm.
  - Không biết bài nào được đọc nhiều để ưu tiên viết tiếp.

---

## 3. Người quản lý (Admin / Manager)

### Persona D — Huy (Quản trị viên hệ thống)

- **Tên:** Phạm Đức Huy
- **Tuổi:** 30
- **Giới tính:** Nam
- **Nghệ nghiệp:** DevOps / System Administrator (freelance)
- **Hành vi:** Quản lý hạ tầng, người dùng, bảo mật, backup dữ liệu.
- **Goals:**
  - Đảm bảo blog luôn online, response time < 200ms.
  - Quản lý tài khoản người dùng, phân quyền (RBAC).
  - Backup database tự động, giám sát lỗi qua log/alert.
- **Pain Points:**
  - Không có health check / monitoring → không biết khi hệ thống down.
  - Không có audit log → không biết ai làm gì.
  - Deploy thủ công, không có CI/CD → rủi ro downtime.

---

## 4. Người đăng ký (Subscriber) — nhóm phụ

### Persona E — Nam (Subscriber qua email)

- **Tên:** Võ Minh Nam
- **Tuổi:** 24
- **Giới tính:** Nam
- **Nghề nghiệp:** Junior Developer
- **Hành vi:** Đăng ký nhận email khi có bài mới, ít khi vào web trực tiếp.
- **Goals:**
  - Nhận thông báo bài mới qua email với link đọc nhanh.
  - Hủy đăng ký dễ dàng (one-click unsubscribe).
- **Pain Points:**
  - Không có newsletter → phải tự check web.
  - Email spam nếu không có unsubscribe rõ ràng.

---

## Tóm tắt nhóm người dùng

| Nhóm | Vai trò chính | Tính năng backend liên quan |
|---|---|---|
| Reader | Đọc, tìm kiếm, bookmark, bình luận | Search API, pagination, comment CRUD |
| Author | Viết, quản lý bài, xem thống kê | Post CRUD, draft workflow, analytics |
| Admin | Quản trị user, hệ thống, bảo mật | RBAC, audit log, monitoring, backup |
| Subscriber | Nhận thông báo bài mới | Newsletter queue, email service |