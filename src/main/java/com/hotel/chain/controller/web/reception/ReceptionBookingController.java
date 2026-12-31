package com.hotel.chain.controller.web.reception;

import com.hotel.chain.dto.request.WalkInBookingRequest;
import com.hotel.chain.dto.response.ReceptionBookingDTO;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.exception.FrontOfficeOperationException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.FrontOfficeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/reception")
public class ReceptionBookingController {

    private final FrontOfficeService frontOfficeService;

    public ReceptionBookingController(FrontOfficeService frontOfficeService) {
        this.frontOfficeService = frontOfficeService;
    }

    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(
        @AuthenticationPrincipal CustomUserDetails currentUser,
        Model model
    ) {
        populateReceptionShell(model, currentUser, "dashboard", "Tổng quan bàn lễ tân");
        model.addAttribute("dashboard", frontOfficeService.getDashboard(currentUser.getBranchId()));
        Page<ReceptionBookingDTO> recentBookings = frontOfficeService.searchBookings(
            currentUser.getBranchId(),
            null,
            null,
            null,
            0,
            5
        );
        model.addAttribute("recentBookings", recentBookings.getContent());
        return "reception/dashboard";
    }

    @GetMapping("/bookings")
    public String bookings(
        @AuthenticationPrincipal CustomUserDetails currentUser,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate arrivalDate,
        @RequestParam(required = false) BookingStatus status,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String created,
        Model model
    ) {
        populateReceptionShell(model, currentUser, "bookings", "Danh sách đơn đặt phòng");
        Page<ReceptionBookingDTO> bookingPage = frontOfficeService.searchBookings(
            currentUser.getBranchId(),
            arrivalDate,
            status,
            keyword,
            page,
            size
        );

        model.addAttribute("bookingPage", bookingPage);
        model.addAttribute("bookingStatuses", BookingStatus.values());
        model.addAttribute("arrivalDate", arrivalDate);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("createdCode", created);
        return "reception/bookings";
    }

    @GetMapping("/walk-in")
    public String walkInForm(
        @AuthenticationPrincipal CustomUserDetails currentUser,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkInDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOutDate,
        Model model
    ) {
        LocalDate effectiveCheckIn = checkInDate != null ? checkInDate : LocalDate.now();
        LocalDate effectiveCheckOut = checkOutDate != null ? checkOutDate : effectiveCheckIn.plusDays(1);

        WalkInBookingRequest form = new WalkInBookingRequest();
        form.setCheckInDate(effectiveCheckIn);
        form.setCheckOutDate(effectiveCheckOut);

        populateWalkInModel(model, currentUser, form);
        return "reception/walk-in";
    }

    @PostMapping("/walk-in")
    public String createWalkIn(
        @AuthenticationPrincipal CustomUserDetails currentUser,
        @Valid @ModelAttribute("walkInBookingRequest") WalkInBookingRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (form.getCheckInDate() != null && form.getCheckOutDate() != null
            && !form.getCheckOutDate().isAfter(form.getCheckInDate())) {
            bindingResult.rejectValue(
                "checkOutDate",
                "walkIn.checkOutDate.invalid",
                "Ngày trả phòng phải sau ngày nhận phòng"
            );
        }

        if (bindingResult.hasErrors()) {
            populateWalkInModel(model, currentUser, form);
            return "reception/walk-in";
        }

        try {
            String bookingCode = frontOfficeService.createWalkInBooking(
                currentUser.getBranchId(),
                currentUser.getAccountId(),
                form
            );
            redirectAttributes.addAttribute("created", bookingCode);
            return "redirect:/reception/bookings";
        } catch (FrontOfficeOperationException ex) {
            bindingResult.reject("walkIn.failed", ex.getMessage());
            populateWalkInModel(model, currentUser, form);
            return "reception/walk-in";
        }
    }

    private void populateWalkInModel(
        Model model,
        CustomUserDetails currentUser,
        WalkInBookingRequest form
    ) {
        populateReceptionShell(model, currentUser, "walk-in", "Đặt phòng tại quầy");
        if (!model.containsAttribute("walkInBookingRequest")) {
            model.addAttribute("walkInBookingRequest", form);
        }
        model.addAttribute("paymentMethods", List.of(PaymentMethod.CASH, PaymentMethod.BANK_TRANSFER));

        try {
            model.addAttribute("availableRooms", frontOfficeService.findAvailableRooms(
                currentUser.getBranchId(),
                form.getCheckInDate(),
                form.getCheckOutDate()
            ));
        } catch (FrontOfficeOperationException ex) {
            model.addAttribute("availableRooms", List.of());
            model.addAttribute("availabilityError", ex.getMessage());
        }
    }

    private void populateReceptionShell(
        Model model,
        CustomUserDetails currentUser,
        String activeMenu,
        String pageTitle
    ) {
        if (currentUser == null) {
            throw new FrontOfficeOperationException("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
        }
        if (currentUser.getBranchId() == null) {
            throw new AccessDeniedException("Tài khoản hiện tại chưa được gán chi nhánh để thao tác tại bàn lễ tân.");
        }
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("activeMenu", activeMenu);
        model.addAttribute("staffName", currentUser.getFullName());
        model.addAttribute("branchName", frontOfficeService.getBranchName(currentUser.getBranchId()));
    }
}
