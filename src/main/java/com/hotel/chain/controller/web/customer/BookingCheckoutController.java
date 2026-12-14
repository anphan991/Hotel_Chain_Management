package com.hotel.chain.controller.web.customer;

import com.hotel.chain.service.I18nTextService;

import com.hotel.chain.dto.response.BookingPricingQuoteDTO;
import com.hotel.chain.dto.response.CustomerPrefillDTO;
import com.hotel.chain.dto.response.RoomTypeDetailDTO;
import com.hotel.chain.dto.response.RoomTypeSearchResultDTO;
import com.hotel.chain.exception.InvalidDateRangeException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.OnlineBookingService;
import com.hotel.chain.service.RoomSearchService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller màn hình điền thông tin đặt phòng và khóa phòng (BK01 / Task B2.1).
 */
@Controller
@RequestMapping("/booking")
public class BookingCheckoutController {

    private final RoomSearchService roomSearchService;
    private final OnlineBookingService onlineBookingService;
    private final MembershipService membershipService;

    public BookingCheckoutController(
        RoomSearchService roomSearchService,
        OnlineBookingService onlineBookingService,
        MembershipService membershipService
    ) {
        this.roomSearchService = roomSearchService;
        this.onlineBookingService = onlineBookingService;
        this.membershipService = membershipService;
    }

    @GetMapping("/checkout")
    public String showCheckoutPage(
        @RequestParam(required = false) Long branchId,
        @RequestParam(value = "roomTypeId", required = false) Long roomTypeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
        @RequestParam(defaultValue = "1") Integer quantity,
        @RequestParam(defaultValue = "2") Integer numGuests,
        @RequestParam(defaultValue = "STANDARD") String rateType,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        Long resolvedRoomTypeId = roomTypeId;
        if (resolvedRoomTypeId == null) {
            List<RoomTypeSearchResultDTO> featured = roomSearchService.getFeaturedRoomTypes(1);
            if (featured.isEmpty()) {
                throw new ResourceNotFoundException("Không tìm thấy hạng phòng khả dụng.");
            }
            resolvedRoomTypeId = featured.get(0).getId();
        }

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

        int safeGuests = numGuests != null && numGuests > 0 ? numGuests : 2;
        RoomTypeDetailDTO roomType = roomSearchService.getRoomTypeDetail(
            resolvedRoomTypeId, effCheckIn, effCheckOut, safeGuests
        );

        int safeQty = quantity != null && quantity > 0 ? quantity : 1;
        if (roomType.getAvailableRoomCount() > 0 && safeQty > roomType.getAvailableRoomCount()) {
            safeQty = roomType.getAvailableRoomCount();
        }

        int cappedGuests = Math.min(safeGuests, roomType.getMaxCapacity());
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        BookingPricingQuoteDTO quote = membershipService.calculateQuote(
            resolvedRoomTypeId,
            effCheckIn,
            effCheckOut,
            safeQty,
            cappedGuests,
            0,
            accountId
        );

        CustomerPrefillDTO prefill = userDetails != null
            ? onlineBookingService.getCustomerPrefill(accountId)
            : null;

        boolean hasTierDiscount = quote.getTierDiscountPercent() != null
            && quote.getTierDiscountPercent().compareTo(BigDecimal.ZERO) > 0;

        boolean enCheckoutTitle = I18nTextService.isCurrentLocaleEn();
        model.addAttribute("pageTitle", enCheckoutTitle
            ? ("Booking Confirmation Details - " + I18nTextService.localizeRoomName(roomType.getTypeName(), true))
            : ("Xác nhận thông tin đặt phòng - " + roomType.getTypeName()));
        model.addAttribute("roomType", roomType);
        model.addAttribute("checkIn", effCheckIn);
        model.addAttribute("checkOut", effCheckOut);
        model.addAttribute("totalNights", quote.getTotalNights());
        model.addAttribute("quantity", safeQty);
        model.addAttribute("numGuests", cappedGuests);
        model.addAttribute("rateType", hasTierDiscount ? "MEMBER" : "STANDARD");
        model.addAttribute("useMemberRate", quote.isAuthenticatedMember());
        model.addAttribute("standardNightlyPrice", quote.getGrossNightlyPrice());
        model.addAttribute("nightlyPrice", quote.getEffectiveNightlyPrice());
        model.addAttribute("estimatedTotal", quote.getFinalTotalAmount());
        model.addAttribute("requiredDeposit", quote.getRequiredDeposit());
        model.addAttribute("remainingAtCheckOut", quote.getRemainingAtCheckOut());
        model.addAttribute("pricingQuote", quote);
        model.addAttribute("availableServices", onlineBookingService.getAvailableOnlineServices(roomType.getBranchId()));
        model.addAttribute("branchPolicies", membershipService.getEffectivePoliciesForBranch(roomType.getBranchId()));
        model.addAttribute("dateError", dateError);
        model.addAttribute("minDate", LocalDate.now());
        model.addAttribute("prefill", prefill);
        model.addAttribute("isMemberLoggedIn", prefill != null);

        return "customer/checkout";
    }
}
