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

    @NotBlank(message = "{auth.validation.tokenMissing}")
    private String token;

    @NotBlank(message = "{auth.validation.tempPasswordRequired}")
    private String temporaryPassword;

    @NotBlank(message = "{auth.validation.newPasswordRequired}")
    @Size(min = 6, max = 100, message = "{auth.validation.newPasswordSize}")
    private String newPassword;

    @NotBlank(message = "{auth.validation.confirmNewPasswordRequired}")
    private String confirmPassword;
}
