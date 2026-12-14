package com.hotel.chain.dto.request;

import com.hotel.chain.entity.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * UC25 - Admin tạo mới hoặc cập nhật tài khoản người dùng.
 * Chi nhánh công tác chỉ được phép gán cho vai trò {@code ROLE_MANAGER}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountFormRequest {

    @Size(min = 3, max = 50, message = "Tên đăng nhập từ 3 đến 50 ký tự")
    @Pattern(regexp = "^[a-zA-Z0-9._-]*$",
        message = "Tên đăng nhập chỉ gồm chữ cái, số, dấu chấm, gạch dưới hoặc gạch ngang")
    private String username;

    @NotBlank(message = "Vui lòng nhập họ và tên")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập địa chỉ email")
    @Email(message = "Định dạng email không hợp lệ")
    private String email;

    @Pattern(regexp = "^[0-9+\\s-]{9,20}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    @NotNull(message = "Vui lòng chọn vai trò")
    private Role role;

    private Long branchId;

    @Builder.Default
    private Boolean isActive = true;

    /**
     * Chỉ dùng khi Admin tạo mới tài khoản: mật khẩu tạm cấp cho người dùng.
     */
    @Size(min = 6, max = 100, message = "Mật khẩu tạm phải có ít nhất 6 ký tự")
    private String temporaryPassword;
}
