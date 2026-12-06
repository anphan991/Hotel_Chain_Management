package com.hotel.chain.dto.response;

import com.hotel.chain.entity.enums.Role;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class BranchStaffRowDTO {
    Long id;
    String username;
    String fullName;
    String email;
    String phone;
    Role role;
    Long branchId;
    boolean active;
}
