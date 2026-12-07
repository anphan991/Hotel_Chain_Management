package com.hotel.chain.service;

import com.hotel.chain.dto.request.AmenityFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.dto.response.AmenityAdminRowDTO;
import com.hotel.chain.dto.response.ServiceCategoryAdminRowDTO;

import java.util.List;

/**
 * UC27 - Quản lý danh mục dùng chung (Amenity & ServiceCategory) cho Admin.
 */
public interface SharedCatalogAdminService {

    List<AmenityAdminRowDTO> listAmenities(String keyword, Boolean active);

    AmenityAdminRowDTO getAmenityRow(Long id);

    AmenityAdminRowDTO createAmenity(AmenityFormRequest form);

    AmenityAdminRowDTO updateAmenity(Long id, AmenityFormRequest form);

    AmenityAdminRowDTO saveAmenity(AmenityFormRequest form);

    AmenityAdminRowDTO toggleAmenityActive(Long id);

    void deleteAmenity(Long id);

    List<ServiceCategoryAdminRowDTO> listCategories(String keyword);

    ServiceCategoryAdminRowDTO getCategoryRow(Long id);

    ServiceCategoryAdminRowDTO createCategory(ServiceCategoryFormRequest form);

    ServiceCategoryAdminRowDTO updateCategory(Long id, ServiceCategoryFormRequest form);

    ServiceCategoryAdminRowDTO saveServiceCategory(ServiceCategoryFormRequest form);

    void deleteCategory(Long id);
}
