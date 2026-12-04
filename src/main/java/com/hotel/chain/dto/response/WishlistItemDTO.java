package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WishlistItemDTO {
    private Long roomTypeId;
    private String typeCode;
    private String typeName;
    private Long branchId;
    private String branchName;
    private String branchCity;
    private BigDecimal basePrice;
    private BigDecimal effectivePrice;
    private boolean hasSeasonalPrice;
    private String seasonalPriceName;
    private Integer areaM2;
    private Integer maxCapacity;
    private Integer numBeds;
    private String primaryImageUrl;
    private double averageRating;
    private long reviewCount;
    private int availableRoomCount;

    @Builder.Default
    private List<AmenityDTO> amenities = new ArrayList<>();

    private LocalDateTime addedAt;
}
