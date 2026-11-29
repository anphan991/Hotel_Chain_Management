# Hướng Dẫn CI/CD và Bảo Vệ Nhánh Quan Trọng

Tài liệu này mô tả hệ thống CI/CD của dự án UTEHotel Collection trên GitHub Actions và cách bật bắt buộc vượt qua test trước khi merge vào `developing` hoặc `main`.

## 1. Tổng quan Pipeline

### CI - Kiểm thử tự động ([ci.yml](../.github/workflows/ci.yml))
Kích hoạt khi tạo hoặc cập nhật Pull Request, hoặc push vào `main`, `developing`, `hotfix/**`, `hotifx`:
1. **`Test and Verify (JDK 17)`** (`test-and-verify`):
   - Kiểm tra không để lộ tệp cấu hình nhạy cảm (`.env`, `application-local.yml`).
   - Cài đặt JDK 17 cùng cache Maven và chạy `./mvnw -B clean verify` (toàn bộ unit test và integration test H2 với profile `test`).
   - Xuất bảng tóm tắt kết quả test lên GitHub Actions Summary và lưu artifact `surefire-test-reports` + `hotel-chain-jar`.
2. **`Docker Build Check`** (`docker-build-check`):
   - Chỉ chạy sau khi `Test and Verify (JDK 17)` thành công.
   - Kiểm tra [docker/Dockerfile](../docker/Dockerfile) đóng gói được container sạch sẽ.

### CD - Đóng gói, Smoke Test và Phát hành ([cd.yml](../.github/workflows/cd.yml))
Kích hoạt khi merge/push vào `developing` hoặc `main` (hoặc chạy tay qua `workflow_dispatch`):
1. **`Verify Suite Before Release`**: Chạy lại `./mvnw -B clean verify` trước khi phát hành.
2. **`Build and Push GHCR Image`**: Đóng gói và đẩy Docker image lên GitHub Container Registry:
   - Nhánh `developing`: tag `developing` và `sha-<commit>`.
   - Nhánh `main`: tag `latest`, `main` và `sha-<commit>`.
3. **`Container PostgreSQL Smoke Test`**: Khởi chạy PostgreSQL 16 cùng container ứng dụng vừa build, kiểm tra `GET /login` trả về HTTP `200`.
4. **`Create GitHub Release on Main`**: Khi merge vào `main`, tự động tạo GitHub Release (`v1.0.<run_number>`) đính kèm tệp `.jar` chạy được ngay.
5. **`Deploy via SSH (Optional Server)`**: Tùy chọn tự động deploy lên VPS qua Docker Compose khi bật biến `DEPLOY_ENABLED=true`.

## 2. Bắt Buộc Pass Test Khi Merge Vào `main` và `developing` (Quan Trọng)

Tệp YAML chỉ thực thi workflow, để GitHub **khóa nút Merge** khi test chưa pass (hoặc đang đỏ), bạn cần bật **Ruleset** trên GitHub Repository Settings một lần duy nhất:

### Cách 1: Import Ruleset có sẵn (nhanh nhất)
1. Vào repo trên GitHub: **Settings** -> **Rules** -> **Rulesets**.
2. Nhấn **New ruleset** -> chọn **Import a ruleset**.
3. Chọn tệp [protect-important-branches.json](../.github/rulesets/protect-important-branches.json).
4. Kiểm tra trong mục **Status checks**: đã chọn đủ 2 check:
   - `Test and Verify (JDK 17)`
   - `Docker Build Check`
5. (Tùy chọn làm nhóm) Tăng **Required approvals** từ `0` lên `1` nếu muốn bắt buộc có người review PR trước khi merge. Nếu làm một mình thì giữ `0` (vẫn bắt buộc đi qua PR và pass đủ test mới được merge).
6. Nhấn **Create**.

### Cách 2: Dùng Branch Protection Rule truyền thống
1. Vào **Settings** -> **Branches** -> **Add branch protection rule**.
2. Tạo rule cho `main` (và lặp lại cho `developing`):
   - Bật **Require a pull request before merging**.
   - Bật **Require status checks to pass before merging**.
   - Bật **Require branches to be up to date before merging**.
   - Tìm và chọn 2 check: `Test and Verify (JDK 17)` và `Docker Build Check`.
   - Bật **Do not allow bypassing the above settings**.

## 3. Cấu hình Deploy Tự Động qua SSH (Tùy chọn khi có VPS)

Trong **Settings** -> **Secrets and variables** -> **Actions**:
- **Variables**: thêm `DEPLOY_ENABLED` = `true`.
- **Secrets**:
  - `DEPLOY_HOST`: IP hoặc domain máy chủ.
  - `DEPLOY_PORT`: cổng SSH (mặc định `22`).
  - `DEPLOY_USER`: tên tài khoản SSH.
  - `DEPLOY_SSH_KEY`: nội dung private key SSH.
  - `DEPLOY_PATH`: thư mục chứa repo/tệp `docker/docker-compose.yml` và `.env` trên máy chủ.
