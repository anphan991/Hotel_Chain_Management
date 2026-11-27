package com.hotel.chain.controller.web.customer;

import com.hotel.chain.dto.response.CustomerPrefillDTO;
import com.hotel.chain.dto.response.RoomTypeDetailDTO;
import com.hotel.chain.dto.response.RoomTypeSearchResultDTO;
import com.hotel.chain.exception.InvalidDateRangeException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.security.CustomUserDetails;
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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Controller màn hình điền thông tin đặt phòng và khóa phòng (BK01 / Task B2.1).
 */
@Controller
@RequestMapping("/booking")
public class BookingCheckoutController {

    private static final BigDecimal DEPOSIT_RATE = new BigDecimal("0.50");

    private final RoomSearchService roomSearchService;
    private final OnlineBookingService onlineBookingService;

    public BookingCheckoutController(
        RoomSearchService roomSearchService,
        OnlineBookingService onlineBookingService
    ) {
        this.roomSearchService = roomSearchService;
        this.onlineBookingService = onlineBookingService;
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

        long totalNights = Math.max(1L, ChronoUnit.DAYS.between(effCheckIn, effCheckOut));
        boolean useMemberRate = (userDetails != null);
        BigDecimal nightlyPrice = useMemberRate && roomType.getMemberPrice() != null
            ? roomType.getMemberPrice()
            : roomType.getEffectivePrice();

        BigDecimal estimatedTotal = nightlyPrice
            .multiply(BigDecimal.valueOf(totalNights))
            .multiply(BigDecimal.valueOf(safeQty))
            .setScale(0, RoundingMode.HALF_UP);
        BigDecimal requiredDeposit = estimatedTotal
            .multiply(DEPOSIT_RATE)
            .setScale(0, RoundingMode.HALF_UP);
        BigDecimal remainingAtCheckOut = estimatedTotal.subtract(requiredDeposit);

        CustomerPrefillDTO prefill = userDetails != null
            ? onlineBookingService.getCustomerPrefill(userDetails.getAccountId())
            : null;

        model.addAttribute("pageTitle", "Xác nhận thông tin đặt phòng - " + roomType.getTypeName());
        model.addAttribute("roomType", roomType);
        model.addAttribute("checkIn", effCheckIn);
        model.addAttribute("checkOut", effCheckOut);
        model.addAttribute("totalNights", totalNights);
        model.addAttribute("quantity", safeQty);
        model.addAttribute("numGuests", Math.min(safeGuests, roomType.getMaxCapacity()));
        model.addAttribute("rateType", useMemberRate ? "MEMBER" : "STANDARD");
        model.addAttribute("useMemberRate", useMemberRate);
        model.addAttribute("standardNightlyPrice", roomType.getEffectivePrice());
        model.addAttribute("nightlyPrice", nightlyPrice);
        model.addAttribute("estimatedTotal", estimatedTotal);
        model.addAttribute("requiredDeposit", requiredDeposit);
        model.addAttribute("remainingAtCheckOut", remainingAtCheckOut);
        model.addAttribute("dateError", dateError);
        model.addAttribute("minDate", LocalDate.now());
        model.addAttribute("prefill", prefill);
        model.addAttribute("isMemberLoggedIn", prefill != null);

        return "customer/checkout";
    }
}
