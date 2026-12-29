package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.HotelServiceFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.dto.response.HotelServiceResponse;
import com.hotel.chain.dto.response.OnlineServiceOptionDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.HotelService;
import com.hotel.chain.entity.ServiceCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HotelServiceMapperTest {

    private final HotelServiceMapper mapper = new HotelServiceMapper();

    @Test
    @DisplayName("toNewCategory & updateCategory: trim tên và mô tả")
    void categoryMappings() {
        ServiceCategoryFormRequest form = ServiceCategoryFormRequest.builder()
            .categoryName("  Spa & Wellness  ")
            .description("  Thư giãn cao cấp ")
            .build();

        ServiceCategory category = mapper.toNewCategory(form);
        assertThat(category.getCategoryName()).isEqualTo("Spa & Wellness");
        assertThat(category.getDescription()).isEqualTo("Thư giãn cao cấp");

        form.setCategoryName("Spa VIP");
        form.setDescription(null);
        mapper.updateCategory(category, form);
        assertThat(category.getCategoryName()).isEqualTo("Spa VIP");
        assertThat(category.getDescription()).isNull();
    }

    @Test
    @DisplayName("toNewHotelService & updateHotelService: chuẩn hóa mã, trim chuỗi, mặc định active")
    void hotelServiceFormMappings() {
        HotelBranch branch = HotelBranch.builder().branchName("UTEHotel Hà Nội").build();
        branch.setId(1L);
        ServiceCategory category = ServiceCategory.builder().id(2L).categoryName("Ẩm thực").build();
        HotelServiceFormRequest form = HotelServiceFormRequest.builder()
            .serviceCode("  buffet_bk ")
            .serviceName("  Buffet sáng  ")
            .unit("  Người ")
            .unitPrice(new BigDecimal("250000"))
            .isActive(null)
            .build();

        HotelService service = mapper.toNewHotelService(branch, category, form);
        assertThat(service.getBranch()).isEqualTo(branch);
        assertThat(service.getCategory()).isEqualTo(category);
        assertThat(service.getServiceCode()).isEqualTo("BUFFET_BK");
        assertThat(service.getServiceName()).isEqualTo("Buffet sáng");
        assertThat(service.getUnit()).isEqualTo("Người");
        assertThat(service.getIsActive()).isTrue();

        form.setIsActive(false);
        mapper.updateHotelService(service, category, form);
        assertThat(service.getIsActive()).isFalse();
    }

    @Test
    @DisplayName("toHotelServiceResponses & toOnlineServiceOptionDto: map đầy đủ và fallback tên nhóm")
    void responseAndOnlineOptionMappings() {
        HotelBranch branch = HotelBranch.builder().branchName("UTEHotel Đà Nẵng").build();
        branch.setId(1L);
        ServiceCategory category = ServiceCategory.builder().id(3L).categoryName("Giặt ủi").build();
        HotelService withCat = HotelService.builder()
            .id(10L).branch(branch).category(category)
            .serviceCode("LAUNDRY-01").serviceName("Giặt hấp").unit("Kg")
            .unitPrice(new BigDecimal("80000")).isActive(true).build();
        HotelService withoutCat = HotelService.builder()
            .id(11L).branch(branch).category(null)
            .serviceCode("EXTRA").serviceName("Phụ thu").unit("Lần")
            .unitPrice(new BigDecimal("50000")).isActive(true).build();

        List<HotelServiceResponse> responses = mapper.toHotelServiceResponses(List.of(withCat));
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getBranchId()).isEqualTo(1L);
        assertThat(responses.get(0).getCategoryName()).isEqualTo("Giặt ủi");
        assertThat(mapper.toHotelServiceResponses(null)).isEmpty();

        OnlineServiceOptionDTO optWithCat = mapper.toOnlineServiceOptionDto(withCat);
        assertThat(optWithCat.getCategoryName()).isEqualTo("Giặt ủi");

        OnlineServiceOptionDTO optWithoutCat = mapper.toOnlineServiceOptionDto(withoutCat);
        assertThat(optWithoutCat.getCategoryName()).isEqualTo(HotelServiceMapper.DEFAULT_ONLINE_CATEGORY_NAME);
        assertThat(mapper.toOnlineServiceOptionDto(null)).isNull();
    }
}
