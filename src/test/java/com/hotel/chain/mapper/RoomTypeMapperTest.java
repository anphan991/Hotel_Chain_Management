package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.PriceListFormRequest;
import com.hotel.chain.dto.request.RoomFormRequest;
import com.hotel.chain.dto.request.RoomTypeFormRequest;
import com.hotel.chain.dto.response.AmenityDTO;
import com.hotel.chain.dto.response.ChatbotRoomSuggestionDTO;
import com.hotel.chain.dto.response.ImageUploadResultDTO;
import com.hotel.chain.dto.response.PriceAdjustmentDTO;
import com.hotel.chain.dto.response.RoomImageDTO;
import com.hotel.chain.dto.response.RoomTypeDetailDTO;
import com.hotel.chain.dto.response.RoomTypeSearchResultDTO;
import com.hotel.chain.dto.response.WishlistItemDTO;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.PriceList;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.RoomImage;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RoomTypeMapperTest {

    private final RoomTypeMapper mapper = new RoomTypeMapper();

    @Test
    @DisplayName("toAmenityDtos: lọc active, sắp xếp theo id và fallback icon mặc định")
    void toAmenityDtosFiltersSortsAndDefaultsIcon() {
        Amenity a2 = Amenity.builder().id(2L).amenityCode("WIFI").amenityName("Wifi")
            .iconClass(null).isActive(true).build();
        Amenity a1 = Amenity.builder().id(1L).amenityCode("POOL").amenityName("Hồ bơi")
            .iconClass("bi-water").isActive(true).build();
        Amenity inactive = Amenity.builder().id(3L).amenityCode("OLD").amenityName("Cũ")
            .iconClass("bi-x").isActive(false).build();

        List<AmenityDTO> result = mapper.toAmenityDtos(new LinkedHashSet<>(List.of(a2, inactive, a1)));

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getIconClass()).isEqualTo("bi-water");
        assertThat(result.get(1).getId()).isEqualTo(2L);
        assertThat(result.get(1).getIconClass()).isEqualTo(RoomTypeMapper.DEFAULT_AMENITY_ICON);
        assertThat(mapper.toAmenityDtos(null)).isEmpty();
        assertThat(mapper.toAmenityDto(null)).isNull();
    }

    @Test
    @DisplayName("toRoomImageDtos & resolvePrimaryImageUrl: dùng ảnh DB hoặc fallback gallery 3 ảnh")
    void roomImagesAndFallbackGallery() {
        RoomType suite = RoomType.builder().typeCode("SUI-01").typeName("Executive Suite").build();

        List<RoomImageDTO> fallback = mapper.toRoomImageDtos(suite, List.of());
        assertThat(fallback).hasSize(3);
        assertThat(fallback.get(0).getImageUrl()).isEqualTo(RoomTypeMapper.FALLBACK_IMAGE_SUITE);
        assertThat(fallback.get(0).getIsPrimary()).isTrue();
        assertThat(fallback.get(0).getCaption()).contains("Executive Suite");
        assertThat(mapper.resolvePrimaryImageUrl(suite, fallback)).isEqualTo(RoomTypeMapper.FALLBACK_IMAGE_SUITE);

        RoomImage img1 = RoomImage.builder().id(10L).imageUrl("https://cdn/1.jpg").caption(null)
            .isPrimary(false).displayOrder(null).build();
        RoomImage img2 = RoomImage.builder().id(11L).imageUrl("https://cdn/2.jpg").caption("View")
            .isPrimary(true).displayOrder(2).build();

        List<RoomImageDTO> persisted = mapper.toRoomImageDtos(suite, List.of(img1, img2));
        assertThat(persisted).hasSize(2);
        assertThat(persisted.get(0).getCaption()).isEqualTo("Executive Suite");
        assertThat(persisted.get(0).getDisplayOrder()).isZero();
        assertThat(mapper.resolvePrimaryImageUrl(suite, persisted)).isEqualTo("https://cdn/2.jpg");
    }

    @Test
    @DisplayName("resolveFallbackRoomImage: phân nhánh VIL, SUI, DLX/SUP và mặc định")
    void resolveFallbackRoomImageByCode() {
        assertThat(mapper.resolveFallbackRoomImage("vil-beach")).isEqualTo(RoomTypeMapper.FALLBACK_IMAGE_VILLA);
        assertThat(mapper.resolveFallbackRoomImage("SUI-KING")).isEqualTo(RoomTypeMapper.FALLBACK_IMAGE_SUITE);
        assertThat(mapper.resolveFallbackRoomImage("DLX-01")).isEqualTo(RoomTypeMapper.FALLBACK_IMAGE_DELUXE);
        assertThat(mapper.resolveFallbackRoomImage("SUP-01")).isEqualTo(RoomTypeMapper.FALLBACK_IMAGE_DELUXE);
        assertThat(mapper.resolveFallbackRoomImage("STD-01")).isEqualTo(RoomTypeMapper.FALLBACK_IMAGE_DEFAULT);
        assertThat(mapper.resolveFallbackRoomImage(null)).isEqualTo(RoomTypeMapper.FALLBACK_IMAGE_DEFAULT);
    }

    @Test
    @DisplayName("calculateMemberRate: giảm 15% và làm tròn hàng nghìn")
    void calculateMemberRateRoundsToThousand() {
        assertThat(mapper.calculateMemberRate(null)).isEqualByComparingTo("0");
        assertThat(mapper.calculateMemberRate(new BigDecimal("1000000"))).isEqualByComparingTo("850000");
        assertThat(mapper.calculateMemberRate(new BigDecimal("1234000"))).isEqualByComparingTo("1049000");
    }

    @Test
    @DisplayName("toSearchResultDto & toDetailDto: map giá, cọc 50%, mặc định areaM2 và starRating")
    void toSearchResultAndDetailDto() {
        HotelBranch branch = HotelBranch.builder()
            .branchCode("HN01").branchName("UTEHotel Hà Nội").city("Hà Nội")
            .address("123 Phố Huế").phone("024111").email("hn@ute.vn").starRating(null).build();
        branch.setId(1L);
        Amenity wifi = Amenity.builder().id(1L).amenityCode("WIFI").amenityName("Wifi").isActive(true).build();
        RoomType rt = RoomType.builder()
            .branch(branch).typeCode("DLX-01").typeName("Deluxe King")
            .maxCapacity(2).numBeds(1).areaM2(null).basePrice(new BigDecimal("2000000"))
            .description("Phòng đẹp").amenities(Set.of(wifi)).build();
        rt.setId(5L);

        RoomTypeMapper.PriceCalculationSnapshot snap = new RoomTypeMapper.PriceCalculationSnapshot(
            new BigDecimal("2200000"), new BigDecimal("4400000"), 2L, true, "Lễ 30/4"
        );
        List<RoomImageDTO> images = mapper.toRoomImageDtos(rt, List.of());

        RoomTypeSearchResultDTO searchDto = mapper.toSearchResultDto(rt, snap, 3, 5, images, 4.8, 12);
        assertThat(searchDto.getBranchStarRating()).isEqualTo(5);
        assertThat(searchDto.getAreaM2()).isEqualTo(30);
        assertThat(searchDto.getRequiredDeposit()).isEqualByComparingTo("2200000.00");
        assertThat(searchDto.getMemberPrice()).isEqualByComparingTo("1870000");
        assertThat(searchDto.isHasSeasonalPrice()).isTrue();
        assertThat(searchDto.getImageUrls()).hasSize(3);
        assertThat(searchDto.getAmenities()).hasSize(1);

        List<PriceAdjustmentDTO> adjustments = mapper.toPriceAdjustmentDtos(List.of(
            PriceList.builder().id(9L).priceName("Lễ 30/4")
                .startDate(LocalDate.of(2026, 4, 30)).endDate(LocalDate.of(2026, 5, 2))
                .price(new BigDecimal("2200000")).build()
        ));

        RoomTypeDetailDTO detailDto = mapper.toDetailDto(
            rt, snap, 3, 5, images, adjustments, 4.8, 12,
            Map.of(5, 10L), Map.of(5, 83), List.of(searchDto)
        );
        assertThat(detailDto.getBranchPhone()).isEqualTo("024111");
        assertThat(detailDto.getSeasonalPrices()).hasSize(1);
        assertThat(detailDto.getRelatedRoomTypes()).hasSize(1);
        assertThat(detailDto.getRequiredDeposit()).isEqualByComparingTo("2200000.00");

        LocalDateTime addedAt = LocalDateTime.of(2026, 12, 15, 10, 0);
        WishlistItemDTO wishlist = mapper.toWishlistItemDto(detailDto, addedAt);
        assertThat(wishlist.getRoomTypeId()).isEqualTo(5L);
        assertThat(wishlist.getAddedAt()).isEqualTo(addedAt);
        assertThat(mapper.toWishlistItemDto(null, addedAt)).isNull();

        ChatbotRoomSuggestionDTO suggestion = mapper.toChatbotSuggestionDto(searchDto);
        assertThat(suggestion.getDetailUrl()).isEqualTo("/rooms/5");
        assertThat(suggestion.getEffectivePrice()).isEqualByComparingTo("2200000");
        assertThat(mapper.toChatbotSuggestionDto(null)).isNull();
    }

    @Test
    @DisplayName("toNewRoomType, updateRoomType, toNewRoom, toNewRoomImage, toNewPriceList")
    void entityFormMappings() {
        HotelBranch branch = HotelBranch.builder().branchCode("DN").branchName("Đà Nẵng").build();
        branch.setId(1L);
        Amenity a1 = Amenity.builder().id(1L).amenityCode("TV").amenityName("TV").build();
        RoomTypeFormRequest form = RoomTypeFormRequest.builder()
            .typeCode("  dlx_sea ")
            .typeName("  Deluxe Hướng Biển  ")
            .maxCapacity(3)
            .numBeds(2)
            .basePrice(new BigDecimal("1800000"))
            .areaM2(40)
            .description("Desc")
            .isActive(null)
            .build();

        RoomType rt = mapper.toNewRoomType(branch, form, List.of(a1));
        assertThat(rt.getTypeCode()).isEqualTo("DLX_SEA");
        assertThat(rt.getTypeName()).isEqualTo("Deluxe Hướng Biển");
        assertThat(rt.getIsActive()).isTrue();
        assertThat(rt.getAmenities()).containsExactly(a1);

        form.setIsActive(false);
        mapper.updateRoomType(rt, form, List.of());
        assertThat(rt.getIsActive()).isFalse();
        assertThat(rt.getAmenities()).isEmpty();

        Room room = mapper.toNewRoom(branch, rt, RoomFormRequest.builder()
            .roomNumber("  301 ").floorNum(3).description("Góc").build());
        assertThat(room.getRoomNumber()).isEqualTo("301");
        assertThat(room.getStatus()).isEqualTo(RoomStatus.AVAILABLE);
        assertThat(room.getCleaningStatus()).isEqualTo(CleaningStatus.CLEAN);

        RoomImage img = mapper.toNewRoomImage(rt,
            ImageUploadResultDTO.builder().imageUrl("/uploads/a.jpg").cloudinaryPublicId("p1").build(),
            "   ", true, 1);
        assertThat(img.getCaption()).isEqualTo("Deluxe Hướng Biển");
        assertThat(img.getIsPrimary()).isTrue();

        PriceListFormRequest plForm = PriceListFormRequest.builder()
            .priceName("  Tết Dương Lịch  ")
            .startDate(LocalDate.of(2026, 12, 31))
            .endDate(LocalDate.of(2027, 1, 2))
            .price(new BigDecimal("2500000"))
            .isActive(null)
            .build();
        PriceList pl = mapper.toNewPriceList(branch, rt, plForm);
        assertThat(pl.getPriceName()).isEqualTo("Tết Dương Lịch");
        assertThat(pl.getIsActive()).isTrue();

        plForm.setIsActive(false);
        mapper.updatePriceList(pl, rt, plForm);
        assertThat(pl.getIsActive()).isFalse();
    }
}
