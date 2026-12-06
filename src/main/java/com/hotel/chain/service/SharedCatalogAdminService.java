package com.hotel.chain.service;

import com.hotel.chain.dto.request.AmenityFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.ServiceCategory;

import java.util.List;

/**
 * UC27 / REQ-032 - Quản trị danh mục dùng chung toàn chuỗi (Tiện nghi chuẩn và Nhóm dịch vụ).
 */
public interface SharedCatalogAdminService {

    List<Amenity> getAllAmenities();

    Amenity saveAmenity(AmenityFormRequest form);

    Amenity toggleAmenityActive(Long amenityId);

    List<ServiceCategory> getAllServiceCategories();

    ServiceCategory saveServiceCategory(ServiceCategoryFormRequest form);
}
