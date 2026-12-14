package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.BranchStaffFormRequest;
import com.hotel.chain.dto.response.BranchStaffRowDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.Role;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BranchStaffMapperTest {
    private final BranchStaffMapper mapper = new BranchStaffMapper();

    @Test
    void mapsNewAccountAndRoundTripsEditableFieldsWithoutPassword() {
        HotelBranch branch = new HotelBranch();
        branch.setId(21L);
        BranchStaffFormRequest form = new BranchStaffFormRequest();
        form.setUsername("Staff.HN");
        form.setFullName("  Nhân viên mới  ");
        form.setEmail("Staff@Example.com");
        form.setPhone("  ");
        form.setRole(Role.ROLE_RECEPTIONIST);
        form.setInitialPassword("raw-password");
        form.setIsActive(false);

        Account account = mapper.toNewEntity(form, branch, "encoded-password");
        account.setId(70L);
        BranchStaffRowDTO row = mapper.toRowDto(account);
        BranchStaffFormRequest edit = mapper.toFormRequest(row);

        assertThat(account.getBranch()).isSameAs(branch);
        assertThat(account.getPasswordHash()).isEqualTo("encoded-password");
        assertThat(row.getId()).isEqualTo(70L);
        assertThat(row.getBranchId()).isEqualTo(21L);
        assertThat(edit.getUsername()).isEqualTo("staff.hn");
        assertThat(edit.getFullName()).isEqualTo("Nhân viên mới");
        assertThat(edit.getEmail()).isEqualTo("staff@example.com");
        assertThat(edit.getPhone()).isNull();
        assertThat(edit.getRole()).isEqualTo(Role.ROLE_RECEPTIONIST);
        assertThat(edit.getIsActive()).isFalse();
        assertThat(edit.getInitialPassword()).isNull();

        edit.setRole(Role.ROLE_HOUSEKEEPER);
        edit.setIsActive(true);
        mapper.updateEntity(account, edit);

        assertThat(account.getRole()).isEqualTo(Role.ROLE_HOUSEKEEPER);
        assertThat(account.getIsActive()).isTrue();
        assertThat(account.getUsername()).isEqualTo("staff.hn");
        assertThat(account.getBranch()).isSameAs(branch);
        assertThat(account.getPasswordHash()).isEqualTo("encoded-password");
    }
}
