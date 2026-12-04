package com.hotel.chain.service;

import com.hotel.chain.dto.request.RegisterRequest;
import com.hotel.chain.entity.Account;

public interface AuthService {

    /**
     * UC01 - Đăng ký tài khoản thành viên. Tài khoản được tạo ở trạng thái chưa kích hoạt
     * ({@code is_active = false}) và gửi email chứa liên kết xác nhận (thông qua UC31).
     */
    Account registerCustomer(RegisterRequest request);

    /**
     * UC01 - Xác nhận tài khoản qua token trong email, kích hoạt tài khoản ({@code is_active = true}).
     *
     * @throws IllegalArgumentException khi token không tồn tại hoặc đã hết hạn.
     */
    Account confirmAccount(String token);

    /**
     * UC25 - Người dùng xác nhận bằng mật khẩu tạm do Admin cấp (qua email liên kết)
     * rồi đặt mật khẩu riêng của mình.
     *
     * @throws IllegalArgumentException khi token không tồn tại hoặc đã hết hạn.
     * @throws IllegalStateException    khi mật khẩu tạm nhập vào không khớp.
     */
    void changePasswordByToken(String token, String temporaryPassword, String newPassword);

    /**
     * UC04 - Khởi tạo mã OTP 6 số (hiệu lực 15 phút) và gửi email khôi phục mật khẩu nếu tài khoản tồn tại.
     */
    void requestPasswordReset(String email);

    /**
     * UC04 - Xác nhận email + mã OTP 6 số (còn hiệu lực trong 15 phút), đặt lại mật khẩu BCrypt và vô hiệu hóa OTP.
     */
    void resetPasswordWithOtp(String email, String otp, String newPassword, String confirmNewPassword);
}
