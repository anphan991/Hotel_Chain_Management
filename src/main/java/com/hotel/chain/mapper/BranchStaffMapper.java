package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.BranchStaffFormRequest;
import com.hotel.chain.dto.response.BranchStaffRowDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.HotelBranch;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class BranchStaffMapper {

    public BranchStaffRowDTO toRowDto(Account account) {
        return BranchStaffRowDTO.builder()
            .id(account.getId())
            .username(account.getUsername())
            .fullName(account.getFullName())
            .email(account.getEmail())
            .phone(account.getPhone())
            .role(account.getRole())
            .branchId(account.getBranch() != null ? account.getBranch().getId() : null)
            .active(Boolean.TRUE.equals(account.getIsActive()))
            .build();
    }

    public BranchStaffFormRequest toFormRequest(BranchStaffRowDTO row) {
        BranchStaffFormRequest form = new BranchStaffFormRequest();
        form.setUsername(row.getUsername());
        form.setFullName(row.getFullName());
        form.setEmail(row.getEmail());
        form.setPhone(row.getPhone());
        form.setRole(row.getRole());
        form.setIsActive(row.isActive());
        return form;
    }

    public Account toNewEntity(BranchStaffFormRequest form, HotelBranch branch, String encodedPassword) {
        Account account = Account.builder()
            .username(form.getUsername().toLowerCase(Locale.ROOT))
            .branch(branch)
            .passwordHash(encodedPassword)
            .build();
        updateEntity(account, form);
        return account;
    }

    public void updateEntity(Account account, BranchStaffFormRequest form) {
        account.setFullName(form.getFullName().trim());
        account.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        account.setPhone(form.getPhone() == null || form.getPhone().isBlank() ? null : form.getPhone().trim());
        account.setRole(form.getRole());
        account.setIsActive(form.getIsActive());
    }
}
