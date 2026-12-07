package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.AmenityFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.dto.response.AmenityAdminRowDTO;
import com.hotel.chain.dto.response.ServiceCategoryAdminRowDTO;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.ServiceCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SharedCatalogMapperTest {

    private final SharedCatalogMapper mapper = new SharedCatalogMapper();

    @Test
    @DisplayName("toNewAmenity: in hoa mã, trim chuỗi, mặc định active")
    void toNewAmenityNormalizesFields() {
        AmenityFormRequest form = AmenityFormRequest.builder()
            .amenityCode("  pool_view ")
            .amenityName("  Hồ bơi  ")
            .iconClass("  bi-water ")
            .description("   ")
            .isActive(null)
            .build();

        Amenity amenity = mapper.toNewAmenity(form);

        assertThat(amenity.getAmenityCode()).isEqualTo("POOL_VIEW");
        assertThat(amenity.getAmenityName()).isEqualTo("Hồ bơi");
        assertThat(amenity.getIconClass()).isEqualTo("bi-water");
        assertThat(amenity.getDescription()).isNull();
        assertThat(amenity.getIsActive()).isTrue();
    }

    @Test
    @DisplayName("toAmenityRowDto: map usage count và icon mặc định")
    void toAmenityRowDtoDefaultsIcon() {
        Amenity amenity = Amenity.builder().id(7L).amenityCode("TV").amenityName("TV")
            .iconClass(" ").isActive(false).build();

        AmenityAdminRowDTO row = mapper.toAmenityRowDto(amenity, 3);

        assertThat(row.getId()).isEqualTo(7L);
        assertThat(row.getIconClass()).isEqualTo(SharedCatalogMapper.DEFAULT_ICON_CLASS);
        assertThat(row.isActive()).isFalse();
        assertThat(row.getRoomTypeUsageCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("toAmenityForm và updateAmenity: round-trip")
    void amenityFormRoundTripAndUpdate() {
        Amenity amenity = Amenity.builder().id(1L).amenityCode("WIFI").amenityName("Wifi")
            .iconClass("bi-wifi").description("d").isActive(true).build();
        AmenityFormRequest form = mapper.toAmenityForm(mapper.toAmenityRowDto(amenity, 0));

        assertThat(form.getAmenityCode()).isEqualTo("WIFI");
        assertThat(form.getIsActive()).isTrue();

        form.setAmenityName("Wifi tốc độ cao");
        form.setIsActive(false);
        mapper.updateAmenity(amenity, form);

        assertThat(amenity.getAmenityName()).isEqualTo("Wifi tốc độ cao");
        assertThat(amenity.getIsActive()).isFalse();
        assertThat(amenity.getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("ServiceCategory: new, row, form, update")
    void categoryMappings() {
        ServiceCategory category = mapper.toNewCategory(ServiceCategoryFormRequest.builder()
            .categoryName("  Spa  ").description(" Thư giãn ").build());
        assertThat(category.getCategoryName()).isEqualTo("Spa");
        assertThat(category.getDescription()).isEqualTo("Thư giãn");

        category.setId(5L);
        ServiceCategoryAdminRowDTO row = mapper.toCategoryRowDto(category, 4);
        assertThat(row.getServiceCount()).isEqualTo(4);

        ServiceCategoryFormRequest form = mapper.toCategoryForm(row);
        assertThat(form.getId()).isEqualTo(5L);
        form.setCategoryName("Spa & Wellness");
        mapper.updateCategory(category, form);
        assertThat(category.getCategoryName()).isEqualTo("Spa & Wellness");
    }
}
