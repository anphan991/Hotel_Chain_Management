package com.hotel.chain.service;

import com.hotel.chain.dto.request.RoomSearchFilterRequest;
import com.hotel.chain.dto.response.*;
import org.springframework.data.domain.Page;

import java.time.LocalDate;
import java.util.List;

public interface RoomSearchService {

    void validateDateRange(LocalDate checkIn, LocalDate checkOut);

    List<BranchSummaryDTO> getActiveBranches(String city);

    BranchDetailDTO getBranchDetail(Long branchId, LocalDate checkIn, LocalDate checkOut);

    Page<RoomTypeSearchResultDTO> searchAvailableRoomTypes(RoomSearchFilterRequest filter);

    List<RoomTypeSearchResultDTO> getFeaturedRoomTypes(int limit);

    RoomTypeDetailDTO getRoomTypeDetail(Long roomTypeId, LocalDate checkIn, LocalDate checkOut, Integer numGuests);

    Page<ReviewDTO> getApprovedReviews(Long roomTypeId, Integer ratingFilter, Boolean hasImages, int page, int size);

    List<AmenityDTO> getAllActiveAmenities();
}
