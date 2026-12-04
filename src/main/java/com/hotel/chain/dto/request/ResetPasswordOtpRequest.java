package com.hotel.chain.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * UC04 (REQ-004) - Xác nhận mã OTP 6 chữ số và đặt lại mật khẩu mới.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResetPasswordOtpRequest {

    @NotBlank(message = "{auth.validation.emailRequired}")
    @Email(message = "{auth.validation.emailInvalid}")
    private String email;

    @NotBlank(message = "{auth.validation.otpRequired}")
    @Pattern(regexp = "^[0-9]{6}$", message = "{auth.validation.otpInvalid}")
    private String otp;

    @NotBlank(message = "{profile.validation.newPasswordRequired}")
    @Size(min = 6, max = 100, message = "{profile.validation.newPasswordSize}")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "{profile.validation.newPasswordStrength}")
    private String newPassword;

    @NotBlank(message = "{profile.validation.confirmNewPasswordRequired}")
    private String confirmNewPassword;

    public void setEmail(String email) {
        this.email = email != null ? email.trim() : null;
    }

    public void setOtp(String otp) {
        this.otp = otp != null ? otp.trim() : null;
    }
}
