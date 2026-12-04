package com.hotel.chain.dto.response;

import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.VipRank;
import lombok.*;

/**
 * Thông tin hồ sơ tài khoản hợp nhất giữa bảng accounts và customers (nếu có).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfileDTO {
    private Long id;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private Role role;
    private Long branchId;
    private String branchName;
    private String avatarUrl;
    private String identityCard;
    private String address;
    private VipRank vipRank;
    private String vipRankName;
}
