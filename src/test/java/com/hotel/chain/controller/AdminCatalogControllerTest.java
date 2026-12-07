package com.hotel.chain.controller;

import com.hotel.chain.dto.response.AmenityDTO;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.ServiceCategory;
import com.hotel.chain.repository.AmenityRepository;
import com.hotel.chain.repository.HotelServiceRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.repository.ServiceCategoryRepository;
import com.hotel.chain.service.RoomSearchService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminCatalogControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AmenityRepository amenityRepository;
    @Autowired private ServiceCategoryRepository categoryRepository;
    @Autowired private RoomTypeRepository roomTypeRepository;
    @Autowired private HotelServiceRepository hotelServiceRepository;
    @Autowired private RoomSearchService roomSearchService;

    private Cookie loginAs(String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/login").with(csrf())
                .param("username", username).param("password", "123456"))
            .andExpect(status().is3xxRedirection()).andReturn();
        Cookie cookie = res.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private String suffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    @DisplayName("Phân quyền: anonymous -> login, customer/manager -> 403, admin -> 200")
    void security() throws Exception {
        mockMvc.perform(get("/admin/catalogs"))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/admin/catalogs").cookie(loginAs("customer1")))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/catalogs").cookie(loginAs("manager_hn")))
            .andExpect(status().isForbidden());
        Cookie admin = loginAs("admin");
        mockMvc.perform(get("/admin/catalogs").cookie(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/amenities").cookie(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/catalogs").param("tab", "categories").cookie(admin))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Tạo tiện nghi: mã in hoa, evict cache, hiện ở /manager/rooms, tắt thì biến mất")
    void amenityLifecycleWithCacheAndManager() throws Exception {
        Cookie admin = loginAs("admin");
        String sfx = suffix();
        String code = "uc27_" + sfx;
        String name = "Tien nghi UC27 " + sfx;

        // mồi cache trước khi tạo
        roomSearchService.getAllActiveAmenities();

        mockMvc.perform(post("/admin/catalogs/amenities").cookie(admin).with(csrf())
                .param("amenityCode", code).param("amenityName", name)
                .param("iconClass", "bi-wifi").param("isActive", "true"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/catalogs?tab=amenities"));

        Amenity saved = amenityRepository.findByAmenityCode(code.toUpperCase()).orElseThrow();
        assertThat(roomSearchService.getAllActiveAmenities())
            .extracting(AmenityDTO::getAmenityName).contains(name);

        String managerHtml = mockMvc.perform(get("/manager/rooms").cookie(loginAs("manager_hn")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(managerHtml).contains(name);

        // trùng mã (không phân biệt hoa thường) -> ở lại form, không thêm bản ghi
        long before = amenityRepository.count();
        mockMvc.perform(post("/admin/catalogs/amenities").cookie(admin).with(csrf())
                .param("amenityCode", code.toUpperCase()).param("amenityName", "Khac"))
            .andExpect(status().isOk());
        assertThat(amenityRepository.count()).isEqualTo(before);

        // toggle -> ẩn khỏi danh sách active
        mockMvc.perform(post("/admin/catalogs/amenities/" + saved.getId() + "/toggle-active")
                .cookie(admin).with(csrf()))
            .andExpect(status().is3xxRedirection());
        assertThat(amenityRepository.findById(saved.getId()).orElseThrow().getIsActive()).isFalse();
        assertThat(roomSearchService.getAllActiveAmenities())
            .extracting(AmenityDTO::getAmenityName).doesNotContain(name);

        // xóa (chưa được tham chiếu) -> thành công
        mockMvc.perform(post("/admin/catalogs/amenities/" + saved.getId() + "/delete")
                .cookie(admin).with(csrf()))
            .andExpect(flash().attributeExists("successMessage"));
        assertThat(amenityRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    @DisplayName("Sửa tiện nghi cập nhật dữ liệu")
    void editAmenity() throws Exception {
        Cookie admin = loginAs("admin");
        String sfx = suffix();
        Amenity a = amenityRepository.save(Amenity.builder()
            .amenityCode("EDIT_" + sfx).amenityName("Old " + sfx).isActive(true).build());

        mockMvc.perform(post("/admin/catalogs/amenities/" + a.getId()).cookie(admin).with(csrf())
                .param("amenityCode", "edit_" + sfx).param("amenityName", "New " + sfx)
                .param("isActive", "true"))
            .andExpect(status().is3xxRedirection());

        assertThat(amenityRepository.findById(a.getId()).orElseThrow().getAmenityName())
            .isEqualTo("New " + sfx);
        amenityRepository.deleteById(a.getId());
    }

    @Test
    @DisplayName("Chặn xóa tiện nghi đang được hạng phòng sử dụng")
    void deleteReferencedAmenityBlocked() throws Exception {
        Amenity used = amenityRepository.findAll().stream()
            .filter(a -> roomTypeRepository.countByAmenityId(a.getId()) > 0)
            .findFirst().orElse(null);
        assumeTrue(used != null, "Cần ít nhất một tiện nghi đang được sử dụng");

        mockMvc.perform(post("/admin/catalogs/amenities/" + used.getId() + "/delete")
                .cookie(loginAs("admin")).with(csrf()))
            .andExpect(flash().attributeExists("errorMessage"));
        assertThat(amenityRepository.existsById(used.getId())).isTrue();
    }

    @Test
    @DisplayName("CRUD nhóm dịch vụ + chặn trùng tên + chặn xóa khi có dịch vụ")
    void categoryFlow() throws Exception {
        Cookie admin = loginAs("admin");
        String name = "Nhom UC27 " + suffix();

        mockMvc.perform(post("/admin/catalogs/categories").cookie(admin).with(csrf())
                .param("categoryName", name).param("description", "mo ta"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/catalogs?tab=categories"));
        ServiceCategory saved = categoryRepository.findByCategoryNameIgnoreCase(name).orElseThrow();

        long before = categoryRepository.count();
        mockMvc.perform(post("/admin/catalogs/categories").cookie(admin).with(csrf())
                .param("categoryName", name.toUpperCase()))
            .andExpect(status().isOk());
        assertThat(categoryRepository.count()).isEqualTo(before);

        mockMvc.perform(post("/admin/catalogs/categories/" + saved.getId()).cookie(admin).with(csrf())
                .param("categoryName", name + " v2"))
            .andExpect(status().is3xxRedirection());
        assertThat(categoryRepository.findById(saved.getId()).orElseThrow().getCategoryName())
            .isEqualTo(name + " v2");

        mockMvc.perform(post("/admin/catalogs/categories/" + saved.getId() + "/delete")
                .cookie(admin).with(csrf()))
            .andExpect(flash().attributeExists("successMessage"));
        assertThat(categoryRepository.existsById(saved.getId())).isFalse();

        ServiceCategory used = categoryRepository.findAll().stream()
            .filter(c -> hotelServiceRepository.existsByCategoryId(c.getId()))
            .findFirst().orElse(null);
        assumeTrue(used != null, "Cần ít nhất một nhóm dịch vụ đang được sử dụng");
        mockMvc.perform(post("/admin/catalogs/categories/" + used.getId() + "/delete")
                .cookie(admin).with(csrf()))
            .andExpect(flash().attributeExists("errorMessage"));
        assertThat(categoryRepository.existsById(used.getId())).isTrue();
    }
}
