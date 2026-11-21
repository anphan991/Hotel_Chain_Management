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
public class BranchDetailDTO {
    private Long id;
    private String branchCode;
    private String branchName;
    private String collectionName;
    private String collectionSlug;
    private String city;
    private String address;
    private String phone;
    private String email;
    private Integer starRating;
    private String imageUrl;
    private String description;
    private Integer totalPhysicalRooms;
    private BigDecimal startingPrice;
    private Double latitude;
    private Double longitude;
    private String coordinatesLabel;

    @Builder.Default
    private List<RoomTypeSearchResultDTO> roomTypes = new ArrayList<>();
}
