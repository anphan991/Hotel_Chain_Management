package com.hotel.chain.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * UC04 (REQ-004) - Yêu cầu gửi mã OTP đặt lại mật khẩu qua email.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ForgotPasswordRequest {

    @NotBlank(message = "{auth.validation.emailRequired}")
    @Email(message = "{auth.validation.emailInvalid}")
    private String email;

    public void setEmail(String email) {
        this.email = email != null ? email.trim() : null;
    }
}
