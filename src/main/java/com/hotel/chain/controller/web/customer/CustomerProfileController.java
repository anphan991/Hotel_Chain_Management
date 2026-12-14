package com.hotel.chain.controller.web.customer;

import com.hotel.chain.controller.web.auth.ProfileControllerSupport;
import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.request.ChangePasswordRequest;
import com.hotel.chain.dto.request.ProfileUpdateRequest;
import com.hotel.chain.dto.response.LoyaltySummaryDTO;
import com.hotel.chain.dto.response.UserProfileDTO;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.AccountProfileService;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.service.MembershipService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customer")
@PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
public class CustomerProfileController {

    private final MembershipService membershipService;
    private final AccountProfileService accountProfileService;

    public CustomerProfileController(
        MembershipService membershipService,
        AccountProfileService accountProfileService
    ) {
        this.membershipService = membershipService;
        this.accountProfileService = accountProfileService;
    }

    @GetMapping({"/profile", "/loyalty"})
    public String showMemberProfile(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        populateCustomerProfileModel(userDetails.getAccountId(), model);
        return "customer/profile";
    }

    @PostMapping("/profile")
    public String updateCustomerProfile(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @ModelAttribute("profileForm") ProfileUpdateRequest profileForm,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        return ProfileControllerSupport.handleProfileUpdate(
            userDetails.getAccountId(), profileForm, bindingResult, model, redirectAttributes,
            accountProfileService, m -> populateCustomerProfileModel(userDetails.getAccountId(), m),
            "customer/profile", "/customer/profile"
        );
    }

    @PutMapping(value = "/profile", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<ApiResponse<UserProfileDTO>> updateCustomerProfileJson(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @RequestBody ProfileUpdateRequest request
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        UserProfileDTO updated = accountProfileService.updateProfile(userDetails.getAccountId(), request);
        return ResponseEntity.ok(ApiResponse.ok(
            en ? "Profile updated successfully." : "Cập nhật hồ sơ cá nhân thành công.",
            updated
        ));
    }

    @PostMapping("/profile/avatar")
    public String uploadCustomerAvatar(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam("avatarFile") MultipartFile avatarFile,
        RedirectAttributes redirectAttributes
    ) {
        return ProfileControllerSupport.handleAvatarUpload(
            userDetails.getAccountId(), avatarFile, redirectAttributes,
            accountProfileService, "/customer/profile"
        );
    }

    @PostMapping("/change-password")
    public String changeCustomerPassword(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @ModelAttribute("passwordForm") ChangePasswordRequest passwordForm,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        return ProfileControllerSupport.handlePasswordChange(
            userDetails.getAccountId(), passwordForm, bindingResult, model, redirectAttributes,
            accountProfileService, m -> populateCustomerProfileModel(userDetails.getAccountId(), m),
            "customer/profile", "/customer/profile"
        );
    }

    private void populateCustomerProfileModel(Long accountId, Model model) {
        LoyaltySummaryDTO loyalty = membershipService.getCustomerLoyaltySummary(accountId);
        model.addAttribute("loyalty", loyalty);
        if (!model.containsAttribute("profileForm")) {
            model.addAttribute("profileForm", ProfileUpdateRequest.builder()
                .fullName(loyalty.getFullName())
                .phone(loyalty.getPhone())
                .identityCard(loyalty.getIdentityCard())
                .address(loyalty.getAddress())
                .build());
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new ChangePasswordRequest());
        }
        model.addAttribute("pageTitle",
            I18nTextService.isCurrentLocaleEn() ? "Member Profile & Loyalty" : "Hồ sơ hội viên và điểm thưởng");
    }
}
