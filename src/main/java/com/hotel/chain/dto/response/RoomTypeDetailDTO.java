package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomTypeDetailDTO {
    private Long id;
    private Long branchId;
    private String branchCode;
    private String branchName;
    private String branchCity;
    private String branchAddress;
    private String branchPhone;
    private String branchEmail;
    private Integer branchStarRating;
    private String typeCode;
    private String typeName;
    private Integer maxCapacity;
    private Integer numBeds;
    private Integer areaM2;
    private String description;
    private BigDecimal basePrice;
    private BigDecimal effectivePrice;
    private BigDecimal memberPrice;
    private boolean hasSeasonalPrice;
    private String seasonalPriceName;
    private long totalNights;
    private BigDecimal estimatedTotalPrice;
    private BigDecimal requiredDeposit;
    private int availableRoomCount;
    private int totalRoomCount;
    private String primaryImageUrl;

    @Builder.Default
    private List<RoomImageDTO> images = new ArrayList<>();

    @Builder.Default
    private List<AmenityDTO> amenities = new ArrayList<>();

    @Builder.Default
    private List<PriceAdjustmentDTO> seasonalPrices = new ArrayList<>();

    private double averageRating;
    private long reviewCount;

    @Builder.Default
    private Map<Integer, Long> ratingCounts = new LinkedHashMap<>();

    @Builder.Default
    private Map<Integer, Integer> ratingPercentages = new LinkedHashMap<>();

    @Builder.Default
    private List<RoomTypeSearchResultDTO> relatedRoomTypes = new ArrayList<>();
}
