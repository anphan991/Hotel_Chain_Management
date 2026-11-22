package com.hotel.chain.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomFormResponse {
    private Long id;
    private Long branchId;
    private Long roomTypeId;
    private String roomTypeCode;
    private String roomTypeName;
    private String roomNumber;
    private Integer floorNum;
    private String status;         // AVAILABLE, OCCUPIED, MAINTENANCE
    private String statusLabel;    // Trống, Đang có khách, Đang bảo trì
    private String cleaningStatus; // CLEAN, DIRTY, CLEANING
    private String description;
}
