package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.AmenityFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.dto.response.AmenityAdminRowDTO;
import com.hotel.chain.dto.response.ServiceCategoryAdminRowDTO;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.ServiceCategory;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * UC27 - Mapper cho danh mục dùng chung (Amenity & ServiceCategory).
 * Không phụ thuộc repository; service tự tính số lượng sử dụng rồi truyền vào.
 */
@Component
public class SharedCatalogMapper {

    public static final String DEFAULT_ICON_CLASS = "bi-check-circle";

    public String normalizeAmenityCode(String raw) {
        return raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
    }

    public AmenityAdminRowDTO toAmenityRowDto(Amenity amenity, long roomTypeUsageCount) {
        String icon = trimToNull(amenity.getIconClass());
        return AmenityAdminRowDTO.builder()
            .id(amenity.getId())
            .amenityCode(amenity.getAmenityCode())
            .amenityName(amenity.getAmenityName())
            .iconClass(icon == null ? DEFAULT_ICON_CLASS : icon)
            .description(amenity.getDescription())
            .active(Boolean.TRUE.equals(amenity.getIsActive()))
            .roomTypeUsageCount(roomTypeUsageCount)
            .build();
    }

    public AmenityFormRequest toAmenityForm(AmenityAdminRowDTO row) {
        return AmenityFormRequest.builder()
            .id(row.getId())
            .amenityCode(row.getAmenityCode())
            .amenityName(row.getAmenityName())
            .iconClass(row.getIconClass())
            .description(row.getDescription())
            .isActive(row.isActive())
            .build();
    }

    public Amenity toNewAmenity(AmenityFormRequest form) {
        Amenity amenity = new Amenity();
        updateAmenity(amenity, form);
        return amenity;
    }

    public void updateAmenity(Amenity entity, AmenityFormRequest form) {
        entity.setAmenityCode(normalizeAmenityCode(form.getAmenityCode()));
        entity.setAmenityName(trimToNull(form.getAmenityName()));
        entity.setIconClass(trimToNull(form.getIconClass()));
        entity.setDescription(trimToNull(form.getDescription()));
        entity.setIsActive(form.getIsActive() == null ? Boolean.TRUE : form.getIsActive());
    }

    public ServiceCategoryAdminRowDTO toCategoryRowDto(ServiceCategory category, long serviceCount) {
        return ServiceCategoryAdminRowDTO.builder()
            .id(category.getId())
            .categoryName(category.getCategoryName())
            .description(category.getDescription())
            .serviceCount(serviceCount)
            .build();
    }

    public ServiceCategoryFormRequest toCategoryForm(ServiceCategoryAdminRowDTO row) {
        return ServiceCategoryFormRequest.builder()
            .id(row.getId())
            .categoryName(row.getCategoryName())
            .description(row.getDescription())
            .build();
    }

    public ServiceCategory toNewCategory(ServiceCategoryFormRequest form) {
        ServiceCategory category = new ServiceCategory();
        updateCategory(category, form);
        return category;
    }

    public void updateCategory(ServiceCategory entity, ServiceCategoryFormRequest form) {
        entity.setCategoryName(trimToNull(form.getCategoryName()));
        entity.setDescription(trimToNull(form.getDescription()));
    }

    private String trimToNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }
}
