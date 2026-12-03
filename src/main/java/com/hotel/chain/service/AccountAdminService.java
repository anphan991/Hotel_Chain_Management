package com.hotel.chain.service;

import com.hotel.chain.dto.request.AccountFormRequest;
import com.hotel.chain.dto.response.AccountAdminRowDTO;
import com.hotel.chain.entity.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * UC25 - Quản trị tài khoản và phân quyền (RBAC).
 */
public interface AccountAdminService {

    /**
     * Danh sách tài khoản có phân trang, lọc theo vai trò và chi nhánh.
     */
    Page<AccountAdminRowDTO> searchAccounts(Role role, Long branchId, String keyword, Pageable pageable);

    /**
     * Lấy dữ liệu form của một tài khoản để Admin chỉnh sửa.
     */
    AccountAdminRowDTO getAccountRow(Long accountId);

    /**
     * Admin tạo mới tài khoản kèm mật khẩu tạm; hệ thống gửi email chứa liên kết đổi mật khẩu.
     * Chi nhánh chỉ được gán khi vai trò là {@code ROLE_MANAGER}.
     */
    void createAccount(AccountFormRequest form);

    /**
     * Admin cập nhật vai trò, chi nhánh (chỉ với Quản lý chi nhánh) và trạng thái tài khoản.
     */
    void updateAccount(Long accountId, AccountFormRequest form, Long actingAdminId);

    /**
     * Admin bật/tắt trạng thái hoạt động của tài khoản.
     *
     * @throws IllegalStateException khi Admin tự khóa tài khoản của chính mình.
     */
    void toggleActive(Long accountId, Long actingAdminId);

    /**
     * Admin cấp mật khẩu tạm và gửi email chứa liên kết đổi mật khẩu cho tài khoản.
     */
    void issueTemporaryPassword(Long accountId, String temporaryPassword);
}
