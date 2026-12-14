package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.AccountFormRequest;
import com.hotel.chain.dto.response.AccountAdminRowDTO;
import com.hotel.chain.dto.response.UserProfileDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.VipRank;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * UC25 - Mapper cho tài khoản người dùng trong phân hệ quản trị toàn chuỗi
 * và hồ sơ cá nhân hợp nhất giữa bảng accounts và customers.
 */
@Component
public class AccountMapper {

    public AccountAdminRowDTO toAdminRow(Account account) {
        boolean branchEditable = account.getRole() == Role.ROLE_MANAGER;
        return AccountAdminRowDTO.builder()
            .id(account.getId())
            .username(account.getUsername())
            .fullName(account.getFullName())
            .email(account.getEmail())
            .phone(account.getPhone())
            .role(account.getRole())
            .roleLabel(account.getRole().getDisplayName())
            .branchId(account.getBranch() != null ? account.getBranch().getId() : null)
            .branchName(account.getBranch() != null ? account.getBranch().getBranchName() : null)
            .branchEditable(branchEditable)
            .active(Boolean.TRUE.equals(account.getIsActive()))
            .passwordResetPending(account.getPasswordResetToken() != null)
            .createdAt(account.getCreatedAt())
            .build();
    }

    public AccountFormRequest toFormRequest(AccountAdminRowDTO row) {
        return AccountFormRequest.builder()
            .username(row.getUsername())
            .fullName(row.getFullName())
            .email(row.getEmail())
            .phone(row.getPhone())
            .role(row.getRole())
            .branchId(row.getBranchId())
            .isActive(row.isActive())
            .build();
    }

    /**
     * Hồ sơ cá nhân hợp nhất giữa {@link Account} và {@link Customer} (nếu có).
     */
    public UserProfileDTO toProfileDto(Account account, Customer customer, boolean en) {
        Long branchId = account.getBranch() != null ? account.getBranch().getId() : null;
        String branchName = account.getBranch() != null
            ? com.hotel.chain.service.I18nTextService.localizeBranchName(account.getBranch().getBranchName(), en)
            : null;
        VipRank rank = customer != null && customer.getVipRank() != null ? customer.getVipRank() : null;

        return UserProfileDTO.builder()
            .id(account.getId())
            .username(account.getUsername())
            .fullName(customer != null && StringUtils.hasText(customer.getFullName())
                ? customer.getFullName()
                : account.getFullName())
            .email(account.getEmail())
            .phone(customer != null && StringUtils.hasText(customer.getPhone())
                ? customer.getPhone()
                : account.getPhone())
            .role(account.getRole())
            .branchId(branchId)
            .branchName(branchName)
            .avatarUrl(account.getAvatarUrl())
            .identityCard(customer != null ? customer.getIdentityCard() : null)
            .address(customer != null ? customer.getAddress() : null)
            .vipRank(rank)
            .vipRankName(rank != null ? rank.getDisplayName() : null)
            .build();
    }
}
