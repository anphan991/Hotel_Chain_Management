package com.hotel.chain.controller.web.pub;

import com.hotel.chain.service.I18nTextService;

import com.hotel.chain.dto.request.RoomSearchFilterRequest;
import com.hotel.chain.dto.response.*;
import com.hotel.chain.exception.InvalidDateRangeException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.RoomSearchService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

@Controller
@RequestMapping("/rooms")
public class RoomPublicController {

    private final RoomSearchService roomSearchService;
    private final MembershipService membershipService;

    public RoomPublicController(RoomSearchService roomSearchService, MembershipService membershipService) {
        this.roomSearchService = roomSearchService;
        this.membershipService = membershipService;
    }

    @GetMapping
    public String searchRooms(
        @RequestParam(required = false) Long branchId,
        @RequestParam(required = false) String city,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
        @RequestParam(defaultValue = "2") Integer numGuests,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) Integer numBeds,
        @RequestParam(required = false) Integer minArea,
        @RequestParam(required = false) List<Long> amenityIds,
        @RequestParam(defaultValue = "price_asc") String sortBy,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "6") int size,
        Model model
    ) {
        LocalDate effCheckIn = checkIn;
        LocalDate effCheckOut = checkOut;
        if (effCheckIn == null && effCheckOut == null) {
            effCheckIn = LocalDate.now().plusDays(1);
            effCheckOut = effCheckIn.plusDays(1);
        }

        RoomSearchFilterRequest filter = RoomSearchFilterRequest.builder()
            .branchId(branchId)
            .city(city)
            .checkIn(effCheckIn)
            .checkOut(effCheckOut)
            .numGuests(numGuests != null && numGuests > 0 ? numGuests : 1)
            .minPrice(minPrice)
            .maxPrice(maxPrice)
            .numBeds(numBeds)
            .minArea(minArea)
            .amenityIds(amenityIds != null ? amenityIds : Collections.emptyList())
            .sortBy(sortBy)
            .page(Math.max(page, 0))
            .size(size > 0 ? size : 6)
            .build();

        Page<RoomTypeSearchResultDTO> roomPage;
        String validationError = null;

        try {
            roomPage = roomSearchService.searchAvailableRoomTypes(filter);
        } catch (InvalidDateRangeException ex) {
            validationError = ex.getMessage();
            roomPage = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, filter.getSize()), 0);
        }

        List<BranchSummaryDTO> branches = roomSearchService.getActiveBranches(null);
        List<AmenityDTO> amenities = roomSearchService.getAllActiveAmenities();

        BranchSummaryDTO selectedBranch = null;
        if (branchId != null) {
            selectedBranch = branches.stream()
                .filter(b -> b.getId().equals(branchId))
                .findFirst()
                .orElse(null);
        }

        model.addAttribute("pageTitle",
            I18nTextService.isCurrentLocaleEn() ? "Search Available Rooms & Rates" : "Tìm kiếm và lọc phòng trống");
        model.addAttribute("roomPage", roomPage);
        model.addAttribute("rooms", roomPage.getContent());
        model.addAttribute("filter", filter);
        model.addAttribute("branches", branches);
        model.addAttribute("selectedBranch", selectedBranch);
        model.addAttribute("amenities", amenities);
        model.addAttribute("validationError", validationError);
        model.addAttribute("minDate", LocalDate.now());

        return "public/rooms/list";
    }

    @GetMapping("/{id}")
    public String viewRoomTypeDetail(
        @PathVariable("id") Long roomTypeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
        @RequestParam(defaultValue = "2") Integer numGuests,
        @RequestParam(defaultValue = "1") Integer quantity,
        @RequestParam(required = false) Integer rating,
        @RequestParam(required = false) Boolean hasImages,
        @RequestParam(defaultValue = "0") int reviewPage,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        LocalDate effCheckIn = checkIn != null ? checkIn : LocalDate.now().plusDays(1);
        LocalDate effCheckOut = checkOut != null ? checkOut : effCheckIn.plusDays(1);
        String dateError = null;

        try {
            roomSearchService.validateDateRange(effCheckIn, effCheckOut);
        } catch (InvalidDateRangeException ex) {
            dateError = ex.getMessage();
            effCheckIn = LocalDate.now().plusDays(1);
            effCheckOut = effCheckIn.plusDays(1);
        }

        RoomTypeDetailDTO roomType = roomSearchService.getRoomTypeDetail(roomTypeId, effCheckIn, effCheckOut, numGuests);
        Page<ReviewDTO> reviewsPage = roomSearchService.getApprovedReviews(roomTypeId, rating, hasImages, reviewPage, 5);

        int safeQuantity = quantity != null && quantity > 0 ? quantity : 1;
        if (roomType.getAvailableRoomCount() > 0 && safeQuantity > roomType.getAvailableRoomCount()) {
            safeQuantity = roomType.getAvailableRoomCount();
        }
        int safeGuests = numGuests != null && numGuests > 0 ? numGuests : 2;
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        BookingPricingQuoteDTO memberQuote = membershipService.calculateQuote(
            roomTypeId, effCheckIn, effCheckOut, safeQuantity, safeGuests, 0, accountId
        );

        boolean enRoomTitle = I18nTextService.isCurrentLocaleEn();
        model.addAttribute("pageTitle",
            I18nTextService.localizeRoomName(roomType.getTypeName(), enRoomTitle) + " - "
                + I18nTextService.localizeBranchName(roomType.getBranchName(), enRoomTitle));
        model.addAttribute("roomType", roomType);
        model.addAttribute("reviewsPage", reviewsPage);
        model.addAttribute("reviews", reviewsPage.getContent());
        model.addAttribute("checkIn", effCheckIn);
        model.addAttribute("checkOut", effCheckOut);
        model.addAttribute("numGuests", safeGuests);
        model.addAttribute("quantity", safeQuantity);
        model.addAttribute("memberQuote", memberQuote);
        model.addAttribute("selectedRating", rating);
        model.addAttribute("hasImages", hasImages);
        model.addAttribute("dateError", dateError);
        model.addAttribute("minDate", LocalDate.now());

        return "public/rooms/detail";
    }
}
