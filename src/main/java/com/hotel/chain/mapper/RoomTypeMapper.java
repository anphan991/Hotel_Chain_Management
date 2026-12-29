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
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Manual mapper chuyển đổi Entity ↔ DTO cho nhóm RoomType, Room, PriceList, Amenity,
 * Wishlist và Chatbot gợi ý phòng. Không phụ thuộc Repository.
 */
@Component
public class RoomTypeMapper {

    public static final BigDecimal DEPOSIT_RATE = new BigDecimal("0.50");
    public static final String DEFAULT_AMENITY_ICON = "bi-check-circle";

    public static final String FALLBACK_IMAGE_VILLA =
        "https://images.unsplash.com/photo-1580587771525-78b9dba3b914?auto=format&fit=crop&w=1000&q=80";
    public static final String FALLBACK_IMAGE_SUITE =
        "https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1000&q=80";
    public static final String FALLBACK_IMAGE_DELUXE =
        "https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1000&q=80";
    public static final String FALLBACK_IMAGE_DEFAULT =
        "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=1000&q=80";
    public static final String FALLBACK_GALLERY_LOUNGE =
        "https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?auto=format&fit=crop&w=1000&q=80";
    public static final String FALLBACK_GALLERY_BATH =
        "https://images.unsplash.com/photo-1584622650111-993a426fbf0a?auto=format&fit=crop&w=1000&q=80";

    /**
     * Ảnh chụp kết quả tính giá lưu trú do Service tính toán trước khi map sang DTO.
     */
    public record PriceCalculationSnapshot(
        BigDecimal effectiveNightlyPrice,
        BigDecimal totalPrice,
        long totalNights,
        boolean hasSeasonalPrice,
        String seasonalPriceName
    ) {
    }

    public AmenityDTO toAmenityDto(Amenity amenity) {
        if (amenity == null) {
            return null;
        }
        return AmenityDTO.builder()
            .id(amenity.getId())
            .amenityCode(amenity.getAmenityCode())
            .amenityName(amenity.getAmenityName())
            .iconClass(amenity.getIconClass() != null ? amenity.getIconClass() : DEFAULT_AMENITY_ICON)
            .description(amenity.getDescription())
            .build();
    }

    public List<AmenityDTO> toAmenityDtos(Collection<Amenity> amenities) {
        if (amenities == null || amenities.isEmpty()) {
            return Collections.emptyList();
        }
        return amenities.stream()
            .filter(Objects::nonNull)
            .filter(a -> !Boolean.FALSE.equals(a.getIsActive()))
            .sorted(Comparator.comparing(Amenity::getId, Comparator.nullsLast(Comparator.naturalOrder())))
            .map(this::toAmenityDto)
            .collect(Collectors.toList());
    }

    public String resolveFallbackRoomImage(String typeCode) {
        String code = typeCode != null ? typeCode.toUpperCase(Locale.ROOT) : "";
        if (code.contains("VIL")) {
            return FALLBACK_IMAGE_VILLA;
        }
        if (code.contains("SUI")) {
            return FALLBACK_IMAGE_SUITE;
        }
        if (code.contains("DLX") || code.contains("SUP")) {
            return FALLBACK_IMAGE_DELUXE;
        }
        return FALLBACK_IMAGE_DEFAULT;
    }

    public List<RoomImageDTO> toRoomImageDtos(RoomType roomType, List<RoomImage> rawImages) {
        String typeName = roomType != null && roomType.getTypeName() != null ? roomType.getTypeName() : "";
        if (rawImages != null && !rawImages.isEmpty()) {
            return rawImages.stream()
                .filter(Objects::nonNull)
                .map(img -> RoomImageDTO.builder()
                    .id(img.getId())
                    .imageUrl(img.getImageUrl())
                    .caption(img.getCaption() != null ? img.getCaption() : typeName)
                    .isPrimary(Boolean.TRUE.equals(img.getIsPrimary()))
                    .displayOrder(img.getDisplayOrder() != null ? img.getDisplayOrder() : 0)
                    .build())
                .collect(Collectors.toList());
        }
        String primary = resolveFallbackRoomImage(roomType != null ? roomType.getTypeCode() : null);
        return List.of(
            RoomImageDTO.builder()
                .id(1L)
                .imageUrl(primary)
                .caption(typeName + " - Không gian phòng ngủ chính")
                .isPrimary(true)
                .displayOrder(1)
                .build(),
            RoomImageDTO.builder()
                .id(2L)
                .imageUrl(FALLBACK_GALLERY_LOUNGE)
                .caption(typeName + " - Góc thư giãn cùng tầm nhìn")
                .isPrimary(false)
                .displayOrder(2)
                .build(),
            RoomImageDTO.builder()
                .id(3L)
                .imageUrl(FALLBACK_GALLERY_BATH)
                .caption(typeName + " - Phòng tắm cẩm thạch cao cấp")
                .isPrimary(false)
                .displayOrder(3)
                .build()
        );
    }

    public String resolvePrimaryImageUrl(RoomType roomType, List<RoomImageDTO> mappedImages) {
        if (mappedImages == null || mappedImages.isEmpty()) {
            return resolveFallbackRoomImage(roomType != null ? roomType.getTypeCode() : null);
        }
        return mappedImages.stream()
            .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
            .map(RoomImageDTO::getImageUrl)
            .findFirst()
            .orElseGet(() -> mappedImages.get(0).getImageUrl());
    }

    public BigDecimal calculateMemberRate(BigDecimal effectivePrice) {
        if (effectivePrice == null) {
            return BigDecimal.ZERO;
        }
        return effectivePrice.multiply(new BigDecimal("0.85"))
            .divide(new BigDecimal("1000"), 0, RoundingMode.HALF_UP)
            .multiply(new BigDecimal("1000"));
    }

    public PriceAdjustmentDTO toPriceAdjustmentDto(PriceList priceList) {
        if (priceList == null) {
            return null;
        }
        return PriceAdjustmentDTO.builder()
            .id(priceList.getId())
            .priceName(priceList.getPriceName())
            .startDate(priceList.getStartDate())
            .endDate(priceList.getEndDate())
            .price(priceList.getPrice())
            .build();
    }

    public List<PriceAdjustmentDTO> toPriceAdjustmentDtos(List<PriceList> priceLists) {
        if (priceLists == null || priceLists.isEmpty()) {
            return Collections.emptyList();
        }
        return priceLists.stream()
            .filter(Objects::nonNull)
            .map(this::toPriceAdjustmentDto)
            .collect(Collectors.toList());
    }

    public RoomTypeSearchResultDTO toSearchResultDto(
        RoomType roomType,
        PriceCalculationSnapshot priceCalc,
        int availableRooms,
        int totalRooms,
        List<RoomImageDTO> mappedImages,
        double averageRating,
        int reviewCount
    ) {
        HotelBranch branch = roomType.getBranch();
        BigDecimal effectivePrice = priceCalc != null ? priceCalc.effectiveNightlyPrice() : roomType.getBasePrice();
        BigDecimal totalPrice = priceCalc != null && priceCalc.totalPrice() != null ? priceCalc.totalPrice() : BigDecimal.ZERO;
        long totalNights = priceCalc != null ? priceCalc.totalNights() : 1L;
        boolean hasSeasonal = priceCalc != null && priceCalc.hasSeasonalPrice();
        String seasonalName = priceCalc != null ? priceCalc.seasonalPriceName() : null;

        List<RoomImageDTO> safeImages = mappedImages != null ? mappedImages : Collections.emptyList();
        String primaryImg = resolvePrimaryImageUrl(roomType, safeImages);

        return RoomTypeSearchResultDTO.builder()
            .id(roomType.getId())
            .branchId(branch != null ? branch.getId() : null)
            .branchCode(branch != null ? branch.getBranchCode() : null)
            .branchName(branch != null ? branch.getBranchName() : null)
            .branchCity(branch != null ? branch.getCity() : null)
            .branchAddress(branch != null ? branch.getAddress() : null)
            .branchStarRating(branch != null && branch.getStarRating() != null ? branch.getStarRating() : 5)
            .typeCode(roomType.getTypeCode())
            .typeName(roomType.getTypeName())
            .maxCapacity(roomType.getMaxCapacity())
            .numBeds(roomType.getNumBeds())
            .areaM2(roomType.getAreaM2() != null ? roomType.getAreaM2() : 30)
            .description(roomType.getDescription())
            .basePrice(roomType.getBasePrice())
            .effectivePrice(effectivePrice)
            .memberPrice(calculateMemberRate(effectivePrice))
            .hasSeasonalPrice(hasSeasonal)
            .seasonalPriceName(seasonalName)
            .totalNights(totalNights)
            .estimatedTotalPrice(totalPrice)
            .requiredDeposit(totalPrice.multiply(DEPOSIT_RATE).setScale(2, RoundingMode.HALF_UP))
            .availableRoomCount(availableRooms)
            .totalRoomCount(totalRooms)
            .primaryImageUrl(primaryImg)
            .imageUrls(safeImages.stream().map(RoomImageDTO::getImageUrl).collect(Collectors.toList()))
            .amenities(toAmenityDtos(roomType.getAmenities()))
            .averageRating(averageRating)
            .reviewCount(reviewCount)
            .build();
    }

    public RoomTypeDetailDTO toDetailDto(
        RoomType roomType,
        PriceCalculationSnapshot priceCalc,
        int availableRoomCount,
        int totalRoomCount,
        List<RoomImageDTO> images,
        List<PriceAdjustmentDTO> seasonalPrices,
        double averageRating,
        int reviewCount,
        Map<Integer, Long> ratingCounts,
        Map<Integer, Integer> ratingPercentages,
        List<RoomTypeSearchResultDTO> relatedRoomTypes
    ) {
        HotelBranch branch = roomType.getBranch();
        BigDecimal effectivePrice = priceCalc != null ? priceCalc.effectiveNightlyPrice() : roomType.getBasePrice();
        BigDecimal totalPrice = priceCalc != null && priceCalc.totalPrice() != null ? priceCalc.totalPrice() : BigDecimal.ZERO;
        long totalNights = priceCalc != null ? priceCalc.totalNights() : 1L;
        boolean hasSeasonal = priceCalc != null && priceCalc.hasSeasonalPrice();
        String seasonalName = priceCalc != null ? priceCalc.seasonalPriceName() : null;

        List<RoomImageDTO> safeImages = images != null ? images : Collections.emptyList();
        String primaryImageUrl = resolvePrimaryImageUrl(roomType, safeImages);

        return RoomTypeDetailDTO.builder()
            .id(roomType.getId())
            .branchId(branch != null ? branch.getId() : null)
            .branchCode(branch != null ? branch.getBranchCode() : null)
            .branchName(branch != null ? branch.getBranchName() : null)
            .branchCity(branch != null ? branch.getCity() : null)
            .branchAddress(branch != null ? branch.getAddress() : null)
            .branchPhone(branch != null ? branch.getPhone() : null)
            .branchEmail(branch != null ? branch.getEmail() : null)
            .branchStarRating(branch != null && branch.getStarRating() != null ? branch.getStarRating() : 5)
            .typeCode(roomType.getTypeCode())
            .typeName(roomType.getTypeName())
            .maxCapacity(roomType.getMaxCapacity())
            .numBeds(roomType.getNumBeds())
            .areaM2(roomType.getAreaM2() != null ? roomType.getAreaM2() : 30)
            .description(roomType.getDescription())
            .basePrice(roomType.getBasePrice())
            .effectivePrice(effectivePrice)
            .memberPrice(calculateMemberRate(effectivePrice))
            .hasSeasonalPrice(hasSeasonal)
            .seasonalPriceName(seasonalName)
            .totalNights(totalNights)
            .estimatedTotalPrice(totalPrice)
            .requiredDeposit(totalPrice.multiply(DEPOSIT_RATE).setScale(2, RoundingMode.HALF_UP))
            .availableRoomCount(availableRoomCount)
            .totalRoomCount(totalRoomCount)
            .primaryImageUrl(primaryImageUrl)
            .images(safeImages)
            .amenities(toAmenityDtos(roomType.getAmenities()))
            .seasonalPrices(seasonalPrices != null ? seasonalPrices : Collections.emptyList())
            .averageRating(averageRating)
            .reviewCount(reviewCount)
            .ratingCounts(ratingCounts != null ? ratingCounts : Collections.emptyMap())
            .ratingPercentages(ratingPercentages != null ? ratingPercentages : Collections.emptyMap())
            .relatedRoomTypes(relatedRoomTypes != null ? relatedRoomTypes : Collections.emptyList())
            .build();
    }

    public WishlistItemDTO toWishlistItemDto(RoomTypeDetailDTO detail, LocalDateTime addedAt) {
        if (detail == null) {
            return null;
        }
        return WishlistItemDTO.builder()
            .roomTypeId(detail.getId())
            .typeCode(detail.getTypeCode())
            .typeName(detail.getTypeName())
            .branchId(detail.getBranchId())
            .branchName(detail.getBranchName())
            .branchCity(detail.getBranchCity())
            .basePrice(detail.getBasePrice())
            .effectivePrice(detail.getEffectivePrice())
            .hasSeasonalPrice(detail.isHasSeasonalPrice())
            .seasonalPriceName(detail.getSeasonalPriceName())
            .areaM2(detail.getAreaM2())
            .maxCapacity(detail.getMaxCapacity())
            .numBeds(detail.getNumBeds())
            .primaryImageUrl(detail.getPrimaryImageUrl())
            .averageRating(detail.getAverageRating())
            .reviewCount(detail.getReviewCount())
            .availableRoomCount(detail.getAvailableRoomCount())
            .amenities(detail.getAmenities())
            .addedAt(addedAt)
            .build();
    }

    public ChatbotRoomSuggestionDTO toChatbotSuggestionDto(RoomTypeSearchResultDTO result) {
        if (result == null) {
            return null;
        }
        BigDecimal price = result.getEffectivePrice() != null ? result.getEffectivePrice() : result.getBasePrice();
        return ChatbotRoomSuggestionDTO.builder()
            .id(result.getId())
            .typeName(result.getTypeName())
            .branchName(result.getBranchName())
            .branchCity(result.getBranchCity())
            .effectivePrice(price)
            .maxCapacity(result.getMaxCapacity())
            .areaM2(result.getAreaM2())
            .availableRoomCount(result.getAvailableRoomCount())
            .primaryImageUrl(result.getPrimaryImageUrl())
            .detailUrl("/rooms/" + result.getId())
            .build();
    }

    public RoomType toNewRoomType(
        HotelBranch branch,
        RoomTypeFormRequest form,
        Collection<Amenity> selectedAmenities
    ) {
        RoomType roomType = new RoomType();
        roomType.setBranch(branch);
        updateRoomType(roomType, form, selectedAmenities);
        return roomType;
    }

    public void updateRoomType(
        RoomType roomType,
        RoomTypeFormRequest form,
        Collection<Amenity> selectedAmenities
    ) {
        roomType.setTypeCode(form.getTypeCode().trim().toUpperCase(Locale.ROOT));
        roomType.setTypeName(form.getTypeName().trim());
        roomType.setMaxCapacity(form.getMaxCapacity());
        roomType.setNumBeds(form.getNumBeds());
        roomType.setBasePrice(form.getBasePrice());
        roomType.setAreaM2(form.getAreaM2());
        roomType.setDescription(form.getDescription());
        roomType.setIsActive(form.getIsActive() == null || form.getIsActive());

        if (selectedAmenities != null && !selectedAmenities.isEmpty()) {
            roomType.setAmenities(new HashSet<>(selectedAmenities));
        } else if (roomType.getAmenities() != null) {
            roomType.getAmenities().clear();
        } else {
            roomType.setAmenities(new HashSet<>());
        }
    }

    public Room toNewRoom(HotelBranch branch, RoomType roomType, RoomFormRequest form) {
        return Room.builder()
            .branch(branch)
            .roomType(roomType)
            .roomNumber(form.getRoomNumber().trim())
            .floorNum(form.getFloorNum())
            .status(RoomStatus.AVAILABLE)
            .cleaningStatus(CleaningStatus.CLEAN)
            .description(form.getDescription())
            .build();
    }

    public RoomImage toNewRoomImage(
        RoomType roomType,
        ImageUploadResultDTO uploadResult,
        String caption,
        boolean isPrimary,
        int displayOrder
    ) {
        String resolvedCaption = (caption != null && !caption.isBlank())
            ? caption.trim()
            : roomType.getTypeName();
        return RoomImage.builder()
            .roomType(roomType)
            .imageUrl(uploadResult.getImageUrl())
            .cloudinaryPublicId(uploadResult.getCloudinaryPublicId())
            .caption(resolvedCaption)
            .isPrimary(isPrimary)
            .displayOrder(displayOrder)
            .build();
    }

    public PriceList toNewPriceList(HotelBranch branch, RoomType roomType, PriceListFormRequest form) {
        PriceList priceList = new PriceList();
        priceList.setBranch(branch);
        updatePriceList(priceList, roomType, form);
        return priceList;
    }

    public void updatePriceList(PriceList priceList, RoomType roomType, PriceListFormRequest form) {
        priceList.setRoomType(roomType);
        priceList.setPriceName(form.getPriceName().trim());
        priceList.setStartDate(form.getStartDate());
        priceList.setEndDate(form.getEndDate());
        priceList.setPrice(form.getPrice());
        priceList.setIsActive(form.getIsActive() != null ? form.getIsActive() : true);
    }
}
