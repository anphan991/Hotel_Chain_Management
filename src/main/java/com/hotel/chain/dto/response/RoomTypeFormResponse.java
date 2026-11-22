package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomTypeFormResponse {
    private Long id;
    private Long branchId;
    private String branchName;
    private String typeCode;
    private String typeName;
    private Integer maxCapacity;
    private Integer numBeds;
    private BigDecimal basePrice;
    private Integer areaM2;
    private String description;
    private Boolean isActive;
    private List<AmenityDTO> amenities; // Tiện nghi kèm theo icon hiển thị
    private int totalRooms; // Tổng số phòng vật lý thuộc loại này
}
