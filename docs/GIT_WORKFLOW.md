# 🔄 Quy Trình Quản Lý Phiên Bản (Git Workflow) & Tiêu Chuẩn Nộp Code

Tài liệu này quy định cách các thành viên phân nhánh, viết commit và mở Pull Request, để code luôn sạch, dễ bảo trì và hạn chế tối đa xung đột (conflict).

---

## 1. Mô hình phân nhánh (Branching Strategy)
Nhóm áp dụng **Git Flow rút gọn**, chia nhánh theo **Use Case (UC)** (danh sách UC xem tại [USE_CASES.md](USE_CASES.md)).

### 🔒 Các nhánh cố định (được bảo vệ)
Tuyệt đối **KHÔNG** push code trực tiếp lên 2 nhánh này. Mọi thay đổi phải đi qua Pull Request (PR).
*   `main`: Nhánh ổn định, chứa phiên bản hoàn chỉnh để nộp bài / deploy.
*   `developing`: Nhánh phát triển chính, nơi tích hợp code hằng ngày.

### 🌿 Các nhánh tạm thời (ngắn hạn)
Dùng để làm chức năng mới hoặc sửa lỗi. Merge xong là xoá.

| Loại nhánh | Mục đích | Tách từ | Cú pháp đặt tên | Ví dụ |
| :--- | :--- | :--- | :--- | :--- |
| **Feature** | Làm tính năng mới | `developing` | `feature/UC-XX-<mo-ta>` | `feature/UC-05-dat-phong` |
| **Fix** | Sửa lỗi | `developing` | `fix/<mo-ta>` | `fix/sai-tong-tien-hoa-don` |
| **Hotfix** | Sửa lỗi khẩn cấp | `main` | `hotfix/<mo-ta>` | `hotfix/jwt-het-han` |
| **Docs** | Cập nhật tài liệu | `developing` | `docs/<mo-ta>` | `docs/cap-nhat-erd` |
| **Chore** | Cấu hình, thư viện | `developing` | `chore/<mo-ta>` | `chore/them-cloudinary` |

*(Tên nhánh viết chữ thường, phân cách bằng dấu `-`, không dùng tiếng Việt có dấu.)*

---

## 2. Tiêu chuẩn Commit Message (Conventional Commits)

```text
<type>(<scope>): <mô tả ngắn gọn> (#UC-XX)
```

*   **`<type>`**: `feat` | `fix` | `refactor` | `test` | `docs` | `style` | `chore`
*   **`<scope>`**: Phân hệ đang code, ví dụ: `auth`, `branch`, `room`, `booking`, `checkin`, `invoice`, `revenue`, `ws`, `ui`, `db`.
*   **`<mô tả>`**: Bắt đầu bằng chữ thường, là động từ, không có dấu chấm cuối.
*   **`(#UC-XX)`**: Bắt buộc với tính năng.

**Ví dụ:**
*   ✅ `feat(booking): thêm form đặt phòng theo chi nhánh (#UC-05)`
*   ✅ `fix(auth): redirect về /login khi JWT cookie hết hạn (#UC-01)`
*   ❌ `update code`
*   ❌ `Fix bug`

---

## 3. Quy trình làm việc hằng ngày (7 bước)

### Bước 1: Cập nhật nhánh gốc
```bash
git checkout developing
git pull origin developing
```

### Bước 2: Tạo nhánh tính năng
```bash
git checkout -b feature/UC-05-dat-phong
```

### Bước 3: Code và commit
```bash
git add .
git commit -m "feat(booking): tạo trang chọn phòng (#UC-05)"
```

### Bước 4: Đồng bộ để tránh conflict
```bash
git checkout developing
git pull origin developing
git checkout feature/UC-05-dat-phong
git rebase developing
# Nếu conflict -> sửa file -> git add . -> git rebase --continue
```

### Bước 5: Đẩy nhánh lên remote
```bash
git push origin feature/UC-05-dat-phong
# Nếu đã rebase: git push --force-with-lease origin feature/UC-05-dat-phong
```

### Bước 6: Tạo Pull Request
*   Tạo PR từ nhánh của bạn vào `developing` (mẫu PR có sẵn trong `.github/pull_request_template.md`).
*   Mô tả rõ làm được gì, kèm ảnh chụp giao diện nếu có.
*   Gán ít nhất 1 thành viên khác làm Reviewer.

### Bước 7: Code review & merge
*   Nhãn comment: `[BLOCKING]` bắt buộc sửa · `[SUGGESTION]` gợi ý · `[NIT]` lỗi vặt.
*   Khi PR được **Approve** và **CI pass** (`Test and Verify (JDK 17)` + `Docker Build Check`) -> **Squash and Merge** -> xoá nhánh feature (xem hướng dẫn bật Ruleset tại [CI_CD_SETUP.md](CI_CD_SETUP.md)).

---

## 4. Những thứ KHÔNG được commit
*   File `.env`, mật khẩu DB, `JWT_SECRET`, key Cloudinary / Mail (dùng biến môi trường, xem `.env.example`).
*   Thư mục `target/`, cấu hình IDE cá nhân (`.idea/`, `.vscode/`), file log.
