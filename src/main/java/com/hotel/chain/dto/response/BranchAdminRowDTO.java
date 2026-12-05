package com.hotel.chain.dto.response;

import lombok.*;

import java.time.LocalDateTime;

/**
 * UC24 - Dòng hiển thị danh sách chi nhánh trong dashboard quản trị.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BranchAdminRowDTO {
    private Long id;
    private String branchCode;
    private String branchName;
    private String address;
    private String city;
    private String phone;
    private String email;
    private Integer starRating;
    private String imageUrl;
    private String description;
    private boolean active;
    private LocalDateTime createdAt;
}
