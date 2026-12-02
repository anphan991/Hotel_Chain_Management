# Hướng Dẫn Chuẩn Bị và Kích Hoạt Cổng Thanh Toán PayOS (Task B2.2)

Dự án đã tích hợp sẵn luồng PayOS REST API v2 và xác thực Webhook HMAC-SHA256. Khi chưa điền khóa trong `.env`, hệ thống tự chạy ở **chế độ Sandbox nội bộ** để nhóm tiếp tục phát triển và chạy kiểm thử tự động an toàn.

## 1. Kiến trúc hiện tại và chế độ Sandbox nội bộ
- **Dịch vụ giao tiếp PayOS:** [PayosGatewayService.java](../src/main/java/com/hotel/chain/service/impl/PayosGatewayService.java)
- **Điều phối nghiệp vụ 15 phút và Webhook:** [PaymentServiceImpl.java](../src/main/java/com/hotel/chain/service/impl/PaymentServiceImpl.java)
- **REST Endpoints:** [PaymentApiController.java](../src/main/java/com/hotel/chain/controller/api/PaymentApiController.java)
  - `POST /api/payments/create-payos-url`: Khóa phòng 15 phút, tạo `orderCode` và mã VietQR.
  - `GET /api/payments/status`: Kiểm tra trạng thái giao dịch (có cơ chế cooldown 4 giây mỗi `orderCode` khi gọi API PayOS để tránh lỗi giới hạn tần suất 429).
  - `GET /api/payments/vietqr-image`: Dự phòng vẽ ảnh QR PNG từ backend ZXing khi trình duyệt không tải được CDN ngoài.
  - `POST /api/payments/payos-webhook`: Tiếp nhận thông báo từ PayOS, kiểm tra chữ ký HMAC-SHA256, đổi đơn sang `CONFIRMED`, cập nhật `Invoice`/`Payment`, gửi email kèm QR và thông báo lễ tân qua WebSocket.
  - `POST /api/payments/sandbox-confirm`: Xác nhận giả lập qua đúng luồng Webhook khi đang bật chế độ Sandbox.
- **Cô lập kiểm thử tự động:** [application-test.yml](../src/test/resources/application-test.yml) luôn ép `app.payos.client-id`, `app.payos.api-key`, `app.payos.checksum-key` về rỗng để `./mvnw verify` và GitHub Actions CI không bao giờ gọi nhầm API PayOS thật ngay cả khi máy cá nhân đã điền key trong `.env`.

## 2. Các bước kích hoạt PayOS thật khi sẵn sàng
1. Đăng ký tài khoản trên [PayOS.vn](https://payos.vn/), liên kết tài khoản ngân hàng nhận tiền và tạo **Kênh thanh toán** để lấy:
   - `PAYOS_CLIENT_ID`
   - `PAYOS_API_KEY`
   - `PAYOS_CHECKSUM_KEY`
2. Điền 3 giá trị này vào tệp `.env` (tệp đã được `.gitignore` bỏ qua) rồi khởi động lại ứng dụng (`Relaunch`).
3. **Đồng bộ đồng hồ hệ thống:** PayOS đối chiếu trường `expiredAt` (Unix timestamp) với thời gian chuẩn UTC; hãy bảo đảm đồng hồ Windows/Server đồng bộ đúng ngày giờ thực tế trước khi tạo link thanh toán.
4. **Cấu hình Webhook công khai (tùy chọn khi test trên localhost):**
   - Bật tunnel HTTPS (ví dụ `ngrok http 8889`), cập nhật `APP_BASE_URL=https://<domain-ngrok>` trong `.env` và điền Webhook URL trên PayOS Dashboard là `https://<domain-ngrok>/api/payments/payos-webhook`.
   - Nếu chỉ chạy ở `http://localhost:8889` không bật tunnel, màn hình chờ `BK02` vẫn tự động đồng bộ trạng thái `PAID` mỗi 5 giây qua API truy vấn đơn của PayOS.

## 3. Lưu ý quan trọng khi test bằng key PayOS thật
- **PayOS dùng tiền thật:** PayOS không có môi trường tiền giả; tạo và hủy link thanh toán hoàn toàn miễn phí, nhưng quét QR chuyển khoản bằng app ngân hàng sẽ chuyển tiền VND thật vào tài khoản liên kết. Khi cần test nhiều lần, nên đặt tạm giá phòng thử nghiệm thấp (tối thiểu `4,000 đ` để tiền thanh toán trước là `2,000 đ`).
- Khi muốn quay lại kiểm thử nhanh với nút Sandbox nội bộ, chỉ cần xóa hoặc comment tạm 3 biến `PAYOS_*` trong `.env` và khởi động lại server.
