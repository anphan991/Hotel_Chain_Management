package com.hotel.chain.controller.web.customer;

import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.service.MembershipService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/customer")
@PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
public class CustomerProfileController {

    private final MembershipService membershipService;

    public CustomerProfileController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping({"/profile", "/loyalty"})
    public String showMemberProfile(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        model.addAttribute("loyalty", membershipService.getCustomerLoyaltySummary(userDetails.getAccountId()));
        model.addAttribute("pageTitle",
            I18nTextService.isCurrentLocaleEn() ? "Member Profile & Loyalty" : "Hồ sơ hội viên và điểm thưởng");
        return "customer/profile";
    }
}
