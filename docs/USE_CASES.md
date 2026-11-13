# 📋 Danh sách Use Case

> Bảng phân công: điền tên người phụ trách và trạng thái. Đặc tả chi tiết từng UC (actor, tiền điều kiện, luồng chính, luồng phụ) viết bên dưới theo mẫu.

| Mã | Tên Use Case | Actor | Phụ trách | Trạng thái |
|---|---|---|---|---|
| UC-01 | Đăng nhập / Đăng xuất (JWT) | Tất cả | | ⬜ |
| UC-02 | Đăng ký / Quên mật khẩu | Khách hàng | | ⬜ |
| UC-03 | Quản lý chi nhánh (CRUD, ảnh Cloudinary) | Admin | | ⬜ |
| UC-04 | Quản lý tài khoản & phân quyền | Admin | | ⬜ |
| UC-05 | Đặt phòng | Khách hàng, Lễ tân | | ⬜ |
| UC-06 | Tra cứu phòng trống theo chi nhánh | Tất cả | | ⬜ |
| UC-07 | Xem chi tiết chi nhánh / phòng | Tất cả | | ⬜ |
| UC-08 | Quản lý loại phòng, phòng, tiện nghi | Quản lý chi nhánh | | ⬜ |
| UC-09 | Thiết lập bảng giá phòng | Quản lý chi nhánh | | ⬜ |
| UC-10 | Quản lý dịch vụ | Quản lý chi nhánh | | ⬜ |
| UC-11 | Quản lý nhân viên chi nhánh | Quản lý chi nhánh | | ⬜ |
| UC-12 | Check-in khách | Lễ tân | | ⬜ |
| UC-13 | Ghi nhận sử dụng dịch vụ | Lễ tân | | ⬜ |
| UC-14 | Check-out & chốt hóa đơn | Lễ tân | | ⬜ |
| UC-15 | Sơ đồ phòng realtime (WebSocket) | Lễ tân, Quản lý | | ⬜ |
| UC-16 | Đánh dấu phòng đã dọn | Buồng phòng | | ⬜ |
| UC-17 | Thông báo realtime (đặt phòng mới, phòng cần dọn) | Nhân viên | | ⬜ |
| UC-18 | Báo cáo doanh thu chi nhánh | Quản lý chi nhánh | | ⬜ |
| UC-19 | Báo cáo doanh thu toàn chuỗi | Admin | | ⬜ |
| UC-20 | Lịch sử đặt phòng & hồ sơ cá nhân | Khách hàng | | ⬜ |

---

## Mẫu đặc tả

### UC-XX: <Tên>
| Mục | Nội dung |
|---|---|
| **Actor** | |
| **Mô tả** | |
| **Tiền điều kiện** | |
| **Hậu điều kiện** | |
| **Luồng chính** | 1. ...<br>2. ... |
| **Luồng thay thế / ngoại lệ** | |
| **Màn hình (template)** | `templates/...` |
| **Endpoint** | `GET /...`, `POST /...` |
