package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * UC25 - Admin cấp mật khẩu tạm cho tài khoản. Mật khẩu này được ghi nhận
 * và gửi kèm liên kết đổi mật khẩu qua email cho người dùng.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminIssueTemporaryPasswordRequest {

    @NotBlank(message = "Vui lòng nhập mật khẩu tạm cấp cho tài khoản")
    @Size(min = 6, max = 100, message = "Mật khẩu tạm phải có ít nhất 6 ký tự")
    private String temporaryPassword;
}
