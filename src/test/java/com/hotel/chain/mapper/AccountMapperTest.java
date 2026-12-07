package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.AccountFormRequest;
import com.hotel.chain.dto.response.AccountAdminRowDTO;
import com.hotel.chain.dto.response.UserProfileDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.VipRank;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccountMapperTest {

    private final AccountMapper accountMapper = new AccountMapper();

    private HotelBranch branch() {
        HotelBranch b = HotelBranch.builder()
            .branchCode("CN-HANOI").branchName("UTEHotel Heritage Hà Nội").city("Hà Nội")
            .address("12 Ngô Quyền").phone("024-38221133").email("hn@ute.vn")
            .starRating(5).imageUrl("https://img").description("Mô tả")
            .isActive(true).build();
        b.setId(3L);
        return b;
    }

    @Test
    void accountAdminRowAndFormRoundTrip() {
        Account account = Account.builder()
            .username("manager_hn").fullName("Trần Văn Quản Lý").email("m@ute.vn")
            .phone("0902222221").role(Role.ROLE_MANAGER).branch(branch())
            .isActive(true).passwordResetToken("token").build();
        account.setId(11L);

        AccountAdminRowDTO row = accountMapper.toAdminRow(account);

        assertThat(row.getId()).isEqualTo(11L);
        assertThat(row.getRoleLabel()).isEqualTo(Role.ROLE_MANAGER.getDisplayName());
        assertThat(row.getBranchId()).isEqualTo(3L);
        assertThat(row.getBranchName()).isEqualTo("UTEHotel Heritage Hà Nội");
        assertThat(row.isBranchEditable()).isTrue();
        assertThat(row.isPasswordResetPending()).isTrue();

        AccountFormRequest form = accountMapper.toFormRequest(row);
        assertThat(form.getUsername()).isEqualTo("manager_hn");
        assertThat(form.getRole()).isEqualTo(Role.ROLE_MANAGER);
        assertThat(form.getBranchId()).isEqualTo(3L);
        assertThat(form.getIsActive()).isTrue();
    }

    @Test
    void nonManagerBranchIsNotEditableAndBranchMayBeNull() {
        Account account = Account.builder().username("reception").role(Role.ROLE_RECEPTIONIST).isActive(false).build();
        account.setId(2L);

        AccountAdminRowDTO row = accountMapper.toAdminRow(account);

        assertThat(row.isBranchEditable()).isFalse();
        assertThat(row.getBranchId()).isNull();
        assertThat(row.isActive()).isFalse();
        assertThat(row.isPasswordResetPending()).isFalse();
    }

    @Test
    void profileDtoPrefersCustomerFieldsAndFallsBackToAccount() {
        Account account = Account.builder().username("cust").fullName("Account Name").email("acc@ute.vn")
            .phone("0900").avatarUrl("https://avatar").role(Role.ROLE_CUSTOMER).branch(branch()).build();
        account.setId(4L);
        Customer customer = Customer.builder().fullName("Customer Name").phone("0911")
            .identityCard("ID123").address("Hà Nội").vipRank(VipRank.PLATINUM).build();

        UserProfileDTO dto = accountMapper.toProfileDto(account, customer, false);

        assertThat(dto.getFullName()).isEqualTo("Customer Name");
        assertThat(dto.getPhone()).isEqualTo("0911");
        assertThat(dto.getIdentityCard()).isEqualTo("ID123");
        assertThat(dto.getVipRank()).isEqualTo(VipRank.PLATINUM);
        assertThat(dto.getVipRankName()).isEqualTo(VipRank.PLATINUM.getDisplayName());
        assertThat(dto.getAvatarUrl()).isEqualTo("https://avatar");
        assertThat(dto.getBranchName()).isEqualTo("UTEHotel Heritage Hà Nội");
    }

    @Test
    void profileDtoWithoutCustomerUsesAccountFields() {
        Account account = Account.builder().username("staff").fullName("Staff Name").email("s@ute.vn")
            .phone("0900").role(Role.ROLE_RECEPTIONIST).build();
        account.setId(6L);

        UserProfileDTO dto = accountMapper.toProfileDto(account, null, false);

        assertThat(dto.getFullName()).isEqualTo("Staff Name");
        assertThat(dto.getPhone()).isEqualTo("0900");
        assertThat(dto.getIdentityCard()).isNull();
        assertThat(dto.getVipRank()).isNull();
    }
}
