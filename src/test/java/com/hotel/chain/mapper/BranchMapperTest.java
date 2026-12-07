package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.BranchFormRequest;
import com.hotel.chain.dto.response.BranchAdminRowDTO;
import com.hotel.chain.entity.HotelBranch;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BranchMapperTest {

    private final BranchMapper branchMapper = new BranchMapper();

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
    void branchAdminRowAndFormRoundTrip() {
        BranchAdminRowDTO row = branchMapper.toAdminRow(branch());

        assertThat(row.getId()).isEqualTo(3L);
        assertThat(row.getBranchCode()).isEqualTo("CN-HANOI");
        assertThat(row.isActive()).isTrue();

        BranchFormRequest form = branchMapper.toFormRequest(row);
        assertThat(form.getBranchCode()).isEqualTo("CN-HANOI");
        assertThat(form.getBranchName()).isEqualTo("UTEHotel Heritage Hà Nội");
        assertThat(form.getCity()).isEqualTo("Hà Nội");
        assertThat(form.getStarRating()).isEqualTo(5);
        assertThat(form.getIsActive()).isTrue();
    }
}
