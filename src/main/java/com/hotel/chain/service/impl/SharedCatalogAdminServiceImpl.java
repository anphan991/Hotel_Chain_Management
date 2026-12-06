package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.AmenityFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.ServiceCategory;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.AmenityRepository;
import com.hotel.chain.repository.ServiceCategoryRepository;
import com.hotel.chain.service.SharedCatalogAdminService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;

@Service
public class SharedCatalogAdminServiceImpl implements SharedCatalogAdminService {

    private static final String DEFAULT_ICON_CLASS = "bi-check2-circle";

    private final AmenityRepository amenityRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;

    public SharedCatalogAdminServiceImpl(
        AmenityRepository amenityRepository,
        ServiceCategoryRepository serviceCategoryRepository
    ) {
        this.amenityRepository = amenityRepository;
        this.serviceCategoryRepository = serviceCategoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Amenity> getAllAmenities() {
        return amenityRepository.findAllByOrderByIdAsc();
    }

    @Override
    @Transactional
    @CacheEvict(value = "activeAmenities", allEntries = true)
    public Amenity saveAmenity(AmenityFormRequest form) {
        String normalizedCode = form.getAmenityCode().trim().toUpperCase(Locale.ROOT);
        Amenity amenity;

        if (form.getId() != null) {
            amenity = amenityRepository.findById(form.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tiện nghi #" + form.getId()));
            if (amenityRepository.existsByAmenityCodeIgnoreCaseAndIdNot(normalizedCode, form.getId())) {
                throw new DuplicateResourceException("amenityCode", "Mã tiện nghi '" + normalizedCode + "' đã tồn tại.");
            }
        } else {
            if (amenityRepository.existsByAmenityCodeIgnoreCase(normalizedCode)) {
                throw new DuplicateResourceException("amenityCode", "Mã tiện nghi '" + normalizedCode + "' đã tồn tại.");
            }
            amenity = new Amenity();
        }

        amenity.setAmenityCode(normalizedCode);
        amenity.setAmenityName(form.getAmenityName().trim());
        amenity.setIconClass(StringUtils.hasText(form.getIconClass()) ? form.getIconClass().trim() : DEFAULT_ICON_CLASS);
        amenity.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null);
        amenity.setIsActive(form.getIsActive() == null || Boolean.TRUE.equals(form.getIsActive()));

        return amenityRepository.save(amenity);
    }

    @Override
    @Transactional
    @CacheEvict(value = "activeAmenities", allEntries = true)
    public Amenity toggleAmenityActive(Long amenityId) {
        Amenity amenity = amenityRepository.findById(amenityId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tiện nghi #" + amenityId));
        amenity.setIsActive(!Boolean.TRUE.equals(amenity.getIsActive()));
        return amenityRepository.save(amenity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceCategory> getAllServiceCategories() {
        return serviceCategoryRepository.findAllByOrderByIdAsc();
    }

    @Override
    @Transactional
    public ServiceCategory saveServiceCategory(ServiceCategoryFormRequest form) {
        String cleanName = form.getCategoryName().trim();
        ServiceCategory category;

        if (form.getId() != null) {
            category = serviceCategoryRepository.findById(form.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhóm dịch vụ #" + form.getId()));
            if (serviceCategoryRepository.existsByCategoryNameIgnoreCaseAndIdNot(cleanName, form.getId())) {
                throw new DuplicateResourceException("categoryName", "Nhóm dịch vụ '" + cleanName + "' đã tồn tại.");
            }
        } else {
            if (serviceCategoryRepository.existsByCategoryNameIgnoreCase(cleanName)) {
                throw new DuplicateResourceException("categoryName", "Nhóm dịch vụ '" + cleanName + "' đã tồn tại.");
            }
            category = new ServiceCategory();
        }

        category.setCategoryName(cleanName);
        category.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null);
        return serviceCategoryRepository.save(category);
    }
}
