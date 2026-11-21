package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomTypeSearchResultDTO {
    private Long id;
    private Long branchId;
    private String branchCode;
    private String branchName;
    private String branchCity;
    private String branchAddress;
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
    private List<String> imageUrls = new ArrayList<>();

    @Builder.Default
    private List<AmenityDTO> amenities = new ArrayList<>();

    private double averageRating;
    private long reviewCount;
}
