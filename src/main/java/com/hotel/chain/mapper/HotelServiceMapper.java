package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.HotelServiceFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.dto.response.HotelServiceResponse;
import com.hotel.chain.dto.response.OnlineServiceOptionDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.HotelService;
import com.hotel.chain.entity.ServiceCategory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Manual mapper chuyển đổi Entity ↔ DTO cho danh mục dịch vụ chi nhánh (HotelService & ServiceCategory)
 * và tùy chọn dịch vụ đặt phòng trực tuyến. Không phụ thuộc Repository.
 */
@Component
public class HotelServiceMapper {

    public static final String DEFAULT_ONLINE_CATEGORY_NAME = "Dịch vụ chi nhánh";

    public String normalizeServiceCode(String raw) {
        return raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
    }

    public ServiceCategory toNewCategory(ServiceCategoryFormRequest form) {
        ServiceCategory category = new ServiceCategory();
        updateCategory(category, form);
        return category;
    }

    public void updateCategory(ServiceCategory category, ServiceCategoryFormRequest form) {
        category.setCategoryName(form.getCategoryName() != null ? form.getCategoryName().trim() : null);
        category.setDescription(form.getDescription() != null ? form.getDescription().trim() : null);
    }

    public HotelService toNewHotelService(
        HotelBranch branch,
        ServiceCategory category,
        HotelServiceFormRequest form
    ) {
        HotelService service = new HotelService();
        service.setBranch(branch);
        updateHotelService(service, category, form);
        return service;
    }

    public void updateHotelService(
        HotelService service,
        ServiceCategory category,
        HotelServiceFormRequest form
    ) {
        service.setCategory(category);
        service.setServiceCode(normalizeServiceCode(form.getServiceCode()));
        service.setServiceName(form.getServiceName() != null ? form.getServiceName().trim() : null);
        service.setUnit(form.getUnit() != null ? form.getUnit().trim() : null);
        service.setUnitPrice(form.getUnitPrice());
        service.setIsActive(form.getIsActive() == null || form.getIsActive());
    }

    public HotelServiceResponse toHotelServiceResponse(HotelService service) {
        if (service == null) {
            return null;
        }
        HotelBranch branch = service.getBranch();
        ServiceCategory category = service.getCategory();
        return HotelServiceResponse.builder()
            .id(service.getId())
            .branchId(branch != null ? branch.getId() : null)
            .branchName(branch != null ? branch.getBranchName() : null)
            .categoryId(category != null ? category.getId() : null)
            .categoryName(category != null ? category.getCategoryName() : null)
            .serviceCode(service.getServiceCode())
            .serviceName(service.getServiceName())
            .unit(service.getUnit())
            .unitPrice(service.getUnitPrice())
            .isActive(service.getIsActive())
            .build();
    }

    public List<HotelServiceResponse> toHotelServiceResponses(List<HotelService> services) {
        if (services == null || services.isEmpty()) {
            return Collections.emptyList();
        }
        return services.stream()
            .filter(Objects::nonNull)
            .map(this::toHotelServiceResponse)
            .toList();
    }

    public OnlineServiceOptionDTO toOnlineServiceOptionDto(HotelService service) {
        if (service == null) {
            return null;
        }
        String categoryName = (service.getCategory() != null && service.getCategory().getCategoryName() != null)
            ? service.getCategory().getCategoryName()
            : DEFAULT_ONLINE_CATEGORY_NAME;
        return OnlineServiceOptionDTO.builder()
            .id(service.getId())
            .serviceCode(service.getServiceCode())
            .serviceName(service.getServiceName())
            .categoryName(categoryName)
            .unit(service.getUnit())
            .unitPrice(service.getUnitPrice())
            .build();
    }
}
