package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * UC25 - Người dùng xác nhận bằng mật khẩu tạm do Admin cấp rồi đặt mật khẩu riêng.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChangePasswordByTokenRequest {

    @NotBlank(message = "Thiếu liên kết đổi mật khẩu")
    private String token;

    @NotBlank(message = "Vui lòng nhập mật khẩu tạm do quản trị viên cấp")
    private String temporaryPassword;

    @NotBlank(message = "Vui lòng nhập mật khẩu mới")
    @Size(min = 6, max = 100, message = "Mật khẩu mới phải có ít nhất 6 ký tự")
    private String newPassword;

    @NotBlank(message = "Vui lòng xác nhận mật khẩu mới")
    private String confirmPassword;
}
