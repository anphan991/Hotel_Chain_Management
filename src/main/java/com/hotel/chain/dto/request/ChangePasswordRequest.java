package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * UC12 (REQ-013 / API 1.6) - Yêu cầu đổi mật khẩu của người dùng đã đăng nhập.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChangePasswordRequest {

    @NotBlank(message = "{profile.validation.currentPasswordRequired}")
    private String currentPassword;

    @NotBlank(message = "{profile.validation.newPasswordRequired}")
    @Size(min = 6, max = 100, message = "{profile.validation.newPasswordSize}")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "{profile.validation.newPasswordStrength}")
    private String newPassword;

    @NotBlank(message = "{profile.validation.confirmNewPasswordRequired}")
    private String confirmNewPassword;
}
