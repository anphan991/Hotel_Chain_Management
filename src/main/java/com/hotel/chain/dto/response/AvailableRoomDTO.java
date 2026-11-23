package com.hotel.chain.dto.response;

import java.math.BigDecimal;

public record AvailableRoomDTO(
    Long id,
    String roomNumber,
    Integer floor,
    String roomTypeName,
    Integer maxCapacity,
    BigDecimal pricePerNight
) {
}
