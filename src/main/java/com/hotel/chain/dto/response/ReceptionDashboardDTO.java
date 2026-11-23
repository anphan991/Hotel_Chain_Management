package com.hotel.chain.dto.response;

import java.time.LocalDate;

public record ReceptionDashboardDTO(
    LocalDate businessDate,
    long arrivalsToday,
    long departuresToday,
    long guestsInHouse,
    long availableRooms,
    long reservedRooms
) {
}
