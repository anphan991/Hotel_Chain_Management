package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatbotRoomSuggestionDTO {
    private Long id;
    private String typeName;
    private String branchName;
    private String branchCity;
    private BigDecimal effectivePrice;
    private Integer maxCapacity;
    private Integer areaM2;
    private int availableRoomCount;
    private String primaryImageUrl;
    private String detailUrl;
}
