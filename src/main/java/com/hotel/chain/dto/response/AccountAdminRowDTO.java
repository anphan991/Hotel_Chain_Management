package com.hotel.chain.dto.response;

import com.hotel.chain.entity.enums.Role;
import lombok.*;

import java.time.LocalDateTime;

/**
 * UC25 - Dòng hiển thị danh sách tài khoản trong dashboard quản trị.
 * {@code branchEditable} cho biết Admin có được đổi chi nhánh công tác hay không
 * (chỉ đúng với vai trò {@code ROLE_MANAGER}).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountAdminRowDTO {
    private Long id;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private Role role;
    private String roleLabel;
    private Long branchId;
    private String branchName;
    private boolean branchEditable;
    private boolean active;
    private boolean passwordResetPending;
    private LocalDateTime createdAt;
}
