package com.hotel.chain.service;

import com.hotel.chain.dto.request.HotelServiceFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.dto.response.HotelServiceResponse;
import com.hotel.chain.entity.HotelService;
import com.hotel.chain.entity.ServiceCategory;

import java.util.List;

public interface HotelServiceCatalogService {

    List<ServiceCategory> getAllCategories();

    ServiceCategory saveCategory(ServiceCategoryFormRequest form);

    List<HotelService> getServicesByBranch(Long branchId, Long categoryId, String keyword);

    HotelService saveService(Long branchId, HotelServiceFormRequest form);

    void toggleServiceStatus(Long branchId, Long serviceId);

    /** Bàn giao cho Bạn C (ghi nhận dịch vụ) và Chatbot */
    List<HotelServiceResponse> getActiveServicesByBranch(Long branchId);
}
