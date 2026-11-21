package com.hotel.chain.dto.request;

import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomSearchFilterRequest {

    private Long branchId;

    private String city;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate checkIn;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate checkOut;

    @Builder.Default
    private Integer numGuests = 1;

    private BigDecimal minPrice;

    private BigDecimal maxPrice;

    private Integer numBeds;

    private Integer minArea;

    @Builder.Default
    private List<Long> amenityIds = new ArrayList<>();

    @Builder.Default
    private String sortBy = "price_asc";

    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 9;
}
