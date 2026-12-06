package com.hotel.chain.dto.request;

import com.hotel.chain.entity.enums.Role;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class BranchStaffFormRequest {
    public static final List<Role> STAFF_ROLES = List.of(Role.ROLE_RECEPTIONIST, Role.ROLE_HOUSEKEEPER);

    @NotBlank(message = "Vui lòng nhập tên đăng nhập")
    @Pattern(regexp = "[a-zA-Z0-9._-]{3,50}",
        message = "Tên đăng nhập từ 3 đến 50 ký tự, chỉ dùng chữ cái, số, dấu chấm, gạch dưới hoặc gạch ngang")
    private String username;

    @NotBlank(message = "Vui lòng nhập họ và tên")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập địa chỉ email")
    @Email(message = "Định dạng email không hợp lệ")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @Pattern(regexp = "^$|^[0-9+\\s-]{9,20}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    @NotNull(message = "Vui lòng chọn vai trò")
    private Role role;

    @Size(max = 72, message = "Mật khẩu tối đa 72 ký tự")
    private String initialPassword;

    @NotNull(message = "Vui lòng chọn trạng thái tài khoản")
    private Boolean isActive = true;

    @AssertTrue(message = "Chỉ được chọn vai trò Lễ tân hoặc Buồng phòng")
    public boolean isStaffRole() {
        return role == null || STAFF_ROLES.contains(role);
    }
}
