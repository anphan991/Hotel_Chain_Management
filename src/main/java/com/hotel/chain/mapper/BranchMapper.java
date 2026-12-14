package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.BranchFormRequest;
import com.hotel.chain.dto.response.BranchAdminRowDTO;
import com.hotel.chain.entity.HotelBranch;
import org.springframework.stereotype.Component;

/**
 * UC24 - Mapper cho chi nhánh khách sạn trong phân hệ quản trị toàn chuỗi.
 */
@Component
public class BranchMapper {

    public BranchAdminRowDTO toAdminRow(HotelBranch branch) {
        return BranchAdminRowDTO.builder()
            .id(branch.getId())
            .branchCode(branch.getBranchCode())
            .branchName(branch.getBranchName())
            .address(branch.getAddress())
            .city(branch.getCity())
            .phone(branch.getPhone())
            .email(branch.getEmail())
            .starRating(branch.getStarRating())
            .imageUrl(branch.getImageUrl())
            .description(branch.getDescription())
            .active(Boolean.TRUE.equals(branch.getIsActive()))
            .createdAt(branch.getCreatedAt())
            .build();
    }

    public BranchFormRequest toFormRequest(BranchAdminRowDTO row) {
        return BranchFormRequest.builder()
            .branchCode(row.getBranchCode())
            .branchName(row.getBranchName())
            .address(row.getAddress())
            .city(row.getCity())
            .phone(row.getPhone())
            .email(row.getEmail())
            .starRating(row.getStarRating())
            .description(row.getDescription())
            .imageUrl(row.getImageUrl())
            .isActive(row.isActive())
            .build();
    }
}
