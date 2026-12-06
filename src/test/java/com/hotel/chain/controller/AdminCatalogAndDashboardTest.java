package com.hotel.chain.controller;

import com.hotel.chain.dto.response.AmenityDTO;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.ServiceCategory;
import com.hotel.chain.repository.AmenityRepository;
import com.hotel.chain.repository.ServiceCategoryRepository;
import com.hotel.chain.service.RoomSearchService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminCatalogAndDashboardTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AmenityRepository amenityRepository;

    @Autowired
    private ServiceCategoryRepository serviceCategoryRepository;

    @Autowired
    private RoomSearchService roomSearchService;

    @Test
    @DisplayName("Admin routes: chưa đăng nhập bị chuyển hướng về login")
    void anonymousAccessRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/admin/catalog"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("Admin routes: Manager và Lễ tân bị chặn 403 trên /admin/dashboard và /admin/catalog, web 403 không trả JSON")
    @WithUserDetails(value = "manager_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void managerCannotAccessAdminRoutes() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
            .andExpect(status().isForbidden())
            .andExpect(content().string(Matchers.not(Matchers.containsString("\"errorCode\":\"FORBIDDEN\""))));
        mockMvc.perform(get("/admin/catalog"))
            .andExpect(status().isForbidden())
            .andExpect(content().string(Matchers.not(Matchers.containsString("\"errorCode\":\"FORBIDDEN\""))));
        mockMvc.perform(get("/api/customer/bookings"))
            .andExpect(status().isForbidden())
            .andExpect(content().string(Matchers.containsString("\"errorCode\":\"FORBIDDEN\"")));
        mockMvc.perform(get("/manager/rooms"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("ute-user-dropdown-menu")))
            .andExpect(content().string(Matchers.containsString("/reception/dashboard")))
            .andExpect(content().string(Matchers.containsString("/housekeeping/dashboard")))
            .andExpect(content().string(Matchers.containsString("/manager/staff")));
    }

    @Test
    @DisplayName("Customer không thấy menu vận hành hay quản trị")
    @WithUserDetails(value = "customer1", userDetailsServiceBeanName = "customUserDetailsService")
    void customerDropdownExcludesOperationsAndAdminLinks() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("/customer/bookings")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Vận hành quầy - Buồng phòng"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("/admin/dashboard"))));
    }

    @Test
    @DisplayName("Admin Dashboard hoạt động 200 và menu Admin ẩn các mục vận hành quầy, buồng phòng, khách hàng")
    @WithUserDetails(value = "admin", userDetailsServiceBeanName = "customUserDetailsService")
    void adminDashboardWorksAndAdminDropdownIsTrimmed() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/dashboard"))
            .andExpect(content().string(Matchers.containsString("Tổng quan hệ thống UTEHotel Collection")))
            .andExpect(content().string(Matchers.containsString("CN-HANOI")))
            .andExpect(content().string(Matchers.containsString("CN-DANANG")))
            .andExpect(content().string(Matchers.containsString("/admin/catalog")))
            .andExpect(content().string(Matchers.containsString("ute-user-dropdown-menu")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Vận hành quầy - Buồng phòng"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("/reception/dashboard"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("/housekeeping/dashboard"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("/customer/bookings"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("/customer/profile"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Phòng yêu thích (Wishlist)"))));
    }

    @Test
    @DisplayName("UC27: Admin quản lý tiện nghi chuẩn (evict cache activeAmenities) và nhóm dịch vụ tại /admin/catalog")
    @WithUserDetails(value = "admin", userDetailsServiceBeanName = "customUserDetailsService")
    void adminManagesSharedCatalogAndEvictsAmenityCache() throws Exception {
        mockMvc.perform(get("/admin/vip-policy"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("/admin/catalog")));

        mockMvc.perform(get("/admin/catalog"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/catalog"))
            .andExpect(content().string(Matchers.containsString("Danh mục tiện nghi chuẩn")))
            .andExpect(content().string(Matchers.containsString("Nhóm dịch vụ")));

        roomSearchService.getAllActiveAmenities();

        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String code = "SAUNA_" + suffix;
        String amenityName = "Phòng xông hơi " + suffix;

        mockMvc.perform(post("/admin/catalog/amenities/save")
                .with(csrf())
                .param("amenityCode", code.toLowerCase())
                .param("amenityName", amenityName)
                .param("iconClass", "bi-thermometer-sun")
                .param("description", "Tiện nghi thư giãn chuẩn toàn chuỗi")
                .param("isActive", "true"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/catalog"))
            .andExpect(flash().attributeExists("successMessage"));

        Amenity savedAmenity = amenityRepository.findAllByOrderByIdAsc().stream()
            .filter(a -> code.equals(a.getAmenityCode()))
            .findFirst()
            .orElseThrow();

        List<AmenityDTO> cachedAfterCreate = roomSearchService.getAllActiveAmenities();
        assertThat(cachedAfterCreate).anyMatch(a -> code.equals(a.getAmenityCode()));

        mockMvc.perform(post("/admin/catalog/amenities/save")
                .with(csrf())
                .param("amenityCode", code)
                .param("amenityName", "Tên trùng")
                .param("isActive", "true"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/catalog"))
            .andExpect(model().attributeHasFieldErrors("amenityForm", "amenityCode"));

        mockMvc.perform(post("/admin/catalog/amenities/{id}/toggle", savedAmenity.getId()).with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/catalog"));

        assertThat(amenityRepository.findById(savedAmenity.getId()).orElseThrow().getIsActive()).isFalse();
        assertThat(roomSearchService.getAllActiveAmenities())
            .noneMatch(a -> code.equals(a.getAmenityCode()));

        String catName = "Wellness Package " + suffix;
        mockMvc.perform(post("/admin/catalog/categories/save")
                .with(csrf())
                .param("categoryName", catName)
                .param("description", "Dịch vụ chăm sóc sức khỏe dùng chung"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/catalog"))
            .andExpect(flash().attributeExists("successMessage"));

        ServiceCategory savedCat = serviceCategoryRepository.findAllByOrderByIdAsc().stream()
            .filter(c -> catName.equals(c.getCategoryName()))
            .findFirst()
            .orElseThrow();

        String updatedCatName = "Wellness Sanctuary " + suffix;
        mockMvc.perform(post("/admin/catalog/categories/save")
                .with(csrf())
                .param("id", String.valueOf(savedCat.getId()))
                .param("categoryName", updatedCatName)
                .param("description", "Mô tả đã cập nhật"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/catalog"));

        assertThat(serviceCategoryRepository.findById(savedCat.getId()).orElseThrow().getCategoryName())
            .isEqualTo(updatedCatName);

        mockMvc.perform(post("/admin/catalog/categories/save")
                .with(csrf())
                .param("categoryName", updatedCatName))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/catalog"))
            .andExpect(model().attributeHasFieldErrors("categoryForm", "categoryName"));
    }
}
