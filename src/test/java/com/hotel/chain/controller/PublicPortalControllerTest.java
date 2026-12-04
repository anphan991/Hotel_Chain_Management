package com.hotel.chain.controller;

import com.hotel.chain.dto.request.RoomSearchFilterRequest;
import com.hotel.chain.dto.response.BranchSummaryDTO;
import com.hotel.chain.dto.response.RoomTypeDetailDTO;
import com.hotel.chain.dto.response.RoomTypeSearchResultDTO;
import com.hotel.chain.exception.InvalidDateRangeException;
import com.hotel.chain.service.RoomSearchService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PublicPortalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoomSearchService roomSearchService;

    @Test
    @DisplayName("PUB01: Trang chủ hiển thị danh sách chi nhánh và hạng phòng nổi bật")
    void homePageShouldRenderBranchesAndFeaturedRooms() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/index"))
            .andExpect(model().attributeExists("branches", "featuredRooms", "amenities"));
    }

    @Test
    @DisplayName("UC06 / PUB04: Xem danh sách chi nhánh, tọa độ bản đồ Leaflet, lọc bộ sưu tập và chi tiết chi nhánh")
    void branchPagesShouldRenderAndReturn404WhenNotFound() throws Exception {
        List<BranchSummaryDTO> branches = roomSearchService.getActiveBranches(null);
        assertThat(branches).isNotEmpty();
        BranchSummaryDTO firstBranch = branches.get(0);
        Long branchId = firstBranch.getId();
        assertThat(firstBranch.getLatitude()).isNotNull();
        assertThat(firstBranch.getLongitude()).isNotNull();
        assertThat(firstBranch.getCoordinatesLabel()).isNotBlank();

        mockMvc.perform(get("/branches"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/branches/list"))
            .andExpect(model().attributeExists("branches"));

        mockMvc.perform(get("/branches").param("collection", "sanctuary"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/branches/list"));

        mockMvc.perform(get("/branches/{id}", branchId))
            .andExpect(status().isOk())
            .andExpect(view().name("public/branches/detail"))
            .andExpect(model().attributeExists("branch"));

        mockMvc.perform(get("/branches/{id}", 999999L))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("UC05 / PUB02: Tìm kiếm phòng trống theo ngày, chi nhánh, tính giá mùa vụ và Member Rate (-15%)")
    void searchAvailableRoomsShouldFilterAndCalculateSeasonalPrice() throws Exception {
        List<BranchSummaryDTO> danangBranches = roomSearchService.getActiveBranches("Đà Nẵng");
        assertThat(danangBranches).isNotEmpty();
        Long danangId = danangBranches.get(0).getId();

        LocalDate checkIn = LocalDate.of(2026, 12, 20);
        LocalDate checkOut = LocalDate.of(2026, 12, 22);

        RoomSearchFilterRequest filter = RoomSearchFilterRequest.builder()
            .branchId(danangId)
            .checkIn(checkIn)
            .checkOut(checkOut)
            .numGuests(2)
            .build();

        Page<RoomTypeSearchResultDTO> page = roomSearchService.searchAvailableRoomTypes(filter);
        assertThat(page.getContent()).isNotEmpty();

        RoomTypeSearchResultDTO supRoom = page.getContent().stream()
            .filter(r -> "DN-SUP".equals(r.getTypeCode()))
            .findFirst()
            .orElseThrow();
        assertThat(supRoom.isHasSeasonalPrice()).isTrue();
        assertThat(supRoom.getEffectivePrice()).isEqualByComparingTo(new BigDecimal("1450000.00"));
        assertThat(supRoom.getMemberPrice()).isEqualByComparingTo(new BigDecimal("1233000"));
        assertThat(supRoom.getTotalNights()).isEqualTo(2L);
        assertThat(supRoom.getEstimatedTotalPrice()).isEqualByComparingTo(new BigDecimal("2900000.00"));
        assertThat(supRoom.getRequiredDeposit()).isEqualByComparingTo(new BigDecimal("1450000.00"));

        mockMvc.perform(get("/rooms")
                .param("branchId", danangId.toString())
                .param("checkIn", "2026-12-20")
                .param("checkOut", "2026-12-22")
                .param("numGuests", "2"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/rooms/list"))
            .andExpect(model().attributeExists("roomPage", "rooms", "filter"));
    }

    @Test
    @DisplayName("UC05 Exception Flow 2a: Ngày trả phòng nhỏ hơn hoặc bằng ngày nhận phòng báo lỗi")
    void validateDateRangeShouldRejectInvalidDates() throws Exception {
        LocalDate checkIn = LocalDate.of(2026, 12, 25);
        LocalDate checkOut = LocalDate.of(2026, 12, 24);

        assertThatThrownBy(() -> roomSearchService.validateDateRange(checkIn, checkOut))
            .isInstanceOf(InvalidDateRangeException.class)
            .hasMessageContaining("Ngày trả phòng phải sau ngày nhận phòng");

        mockMvc.perform(get("/api/public/rooms/search")
                .param("checkIn", "2026-12-25")
                .param("checkOut", "2026-12-24"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
    }

    @Test
    @DisplayName("UC07 và UC08: Xem chi tiết loại phòng, tiện nghi và danh sách đánh giá")
    void roomTypeDetailAndReviewsShouldWork() throws Exception {
        List<RoomTypeSearchResultDTO> featured = roomSearchService.getFeaturedRoomTypes(5);
        assertThat(featured).isNotEmpty();
        Long roomTypeId = featured.get(0).getId();

        RoomTypeDetailDTO detail = roomSearchService.getRoomTypeDetail(
            roomTypeId, LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 22), 2
        );
        assertThat(detail.getAmenities()).isNotEmpty();
        assertThat(detail.getImages()).isNotEmpty();

        mockMvc.perform(get("/rooms/{id}", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(view().name("public/rooms/detail"))
            .andExpect(model().attributeExists("roomType", "reviewsPage", "reviews"));

        mockMvc.perform(get("/api/public/room-types/{id}/reviews", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/rooms/{id}", 999999L))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUB06: Đăng ký nhận bản tin khuyến mãi qua REST API")
    void newsletterSubscriptionApiShouldValidateAndSucceed() throws Exception {
        mockMvc.perform(post("/api/public/newsletter/subscribe")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"khachhang@utehotel.vn\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.subscribed").value(true));

        mockMvc.perform(post("/api/public/newsletter/subscribe")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"invalid-email\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("OpenAPI 3 / Swagger specification endpoint hoạt động công khai")
    void openApiDocsShouldBeAccessiblePublicly() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("UTEHotel Collection REST API"));
    }
}
