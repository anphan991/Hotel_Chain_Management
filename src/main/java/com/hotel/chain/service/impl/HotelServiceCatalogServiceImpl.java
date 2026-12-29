package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.HotelServiceFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.dto.response.HotelServiceResponse;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.HotelService;
import com.hotel.chain.entity.ServiceCategory;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.mapper.HotelServiceMapper;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.HotelServiceRepository;
import com.hotel.chain.repository.ServiceCategoryRepository;
import com.hotel.chain.service.HotelServiceCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class HotelServiceCatalogServiceImpl implements HotelServiceCatalogService {

    private final ServiceCategoryRepository categoryRepository;
    private final HotelServiceRepository hotelServiceRepository;
    private final HotelBranchRepository branchRepository;
    private final HotelServiceMapper hotelServiceMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ServiceCategory> getAllCategories() {
        return categoryRepository.findAllByOrderByIdAsc();
    }

    @Override
    public ServiceCategory saveCategory(ServiceCategoryFormRequest form) {
        String cleanName = form.getCategoryName().trim();
        ServiceCategory category;

        if (form.getId() != null) {
            category = categoryRepository.findById(form.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhóm dịch vụ ID: " + form.getId()));
            hotelServiceMapper.updateCategory(category, form);
        } else {
            if (categoryRepository.existsByCategoryNameIgnoreCase(cleanName)) {
                throw new DuplicateResourceException("categoryName", "Nhóm dịch vụ '" + cleanName + "' đã tồn tại!");
            }
            category = hotelServiceMapper.toNewCategory(form);
        }

        return categoryRepository.save(category);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HotelService> getServicesByBranch(Long branchId, Long categoryId, String keyword) {
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        return hotelServiceRepository.findByBranchWithFilter(branchId, categoryId, cleanKeyword);
    }

    @Override
    public HotelService saveService(Long branchId, HotelServiceFormRequest form) {
        HotelBranch branch = branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi nhánh ID: " + branchId));

        ServiceCategory category = categoryRepository.findById(form.getCategoryId())
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhóm dịch vụ ID: " + form.getCategoryId()));

        if (form.getUnitPrice() == null || form.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Đơn giá dịch vụ không được là số âm!");
        }

        String normalizedCode = hotelServiceMapper.normalizeServiceCode(form.getServiceCode());
        HotelService service;

        if (form.getId() != null) {
            service = hotelServiceRepository.findByIdWithCategoryAndBranch(form.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dịch vụ ID: " + form.getId()));

            if (!service.getBranch().getId().equals(branchId)) {
                throw new IllegalArgumentException("Bạn không có quyền chỉnh sửa dịch vụ của chi nhánh khác!");
            }

            if (hotelServiceRepository.existsByBranchIdAndServiceCodeIgnoreCaseAndIdNot(branchId, normalizedCode, form.getId())) {
                throw new DuplicateResourceException("serviceCode", "Mã dịch vụ '" + normalizedCode + "' đã tồn tại tại chi nhánh này!");
            }
            hotelServiceMapper.updateHotelService(service, category, form);
        } else {
            if (hotelServiceRepository.existsByBranchIdAndServiceCodeIgnoreCase(branchId, normalizedCode)) {
                throw new DuplicateResourceException("serviceCode", "Mã dịch vụ '" + normalizedCode + "' đã tồn tại tại chi nhánh này!");
            }
            service = hotelServiceMapper.toNewHotelService(branch, category, form);
        }

        return hotelServiceRepository.save(service);
    }

    @Override
    public void toggleServiceStatus(Long branchId, Long serviceId) {
        HotelService service = hotelServiceRepository.findByIdWithCategoryAndBranch(serviceId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dịch vụ ID: " + serviceId));

        if (!service.getBranch().getId().equals(branchId)) {
            throw new IllegalArgumentException("Bạn không có quyền thay đổi dịch vụ của chi nhánh khác!");
        }

        service.setIsActive(!Boolean.TRUE.equals(service.getIsActive()));
        hotelServiceRepository.save(service);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HotelServiceResponse> getActiveServicesByBranch(Long branchId) {
        return hotelServiceMapper.toHotelServiceResponses(
            hotelServiceRepository.findActiveByBranchIdWithCategory(branchId)
        );
    }
}
