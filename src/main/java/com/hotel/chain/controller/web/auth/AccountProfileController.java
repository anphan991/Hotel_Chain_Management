package com.hotel.chain.controller.web.auth;

import com.hotel.chain.dto.request.ChangePasswordRequest;
import com.hotel.chain.dto.request.ProfileUpdateRequest;
import com.hotel.chain.dto.response.UserProfileDTO;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.AccountProfileService;
import com.hotel.chain.service.I18nTextService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * AUTH04 / UC11 & UC12 - Trang hồ sơ cá nhân & đổi mật khẩu dùng chung cho mọi tài khoản đã đăng nhập.
 */
@Controller
@RequestMapping("/profile")
@PreAuthorize("isAuthenticated()")
public class AccountProfileController {

    private final AccountProfileService accountProfileService;

    public AccountProfileController(AccountProfileService accountProfileService) {
        this.accountProfileService = accountProfileService;
    }

    @GetMapping
    public String showProfile(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        if (userDetails.getRole() == Role.ROLE_CUSTOMER) {
            return "redirect:/customer/profile";
        }
        populateStaffProfileModel(userDetails.getAccountId(), model);
        return "auth/profile";
    }

    @PostMapping
    public String updateProfile(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @ModelAttribute("profileForm") ProfileUpdateRequest profileForm,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        return ProfileControllerSupport.handleProfileUpdate(
            userDetails.getAccountId(), profileForm, bindingResult, model, redirectAttributes,
            accountProfileService, m -> populateStaffProfileModel(userDetails.getAccountId(), m),
            "auth/profile", "/profile"
        );
    }

    @PostMapping("/avatar")
    public String uploadAvatar(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam("avatarFile") MultipartFile avatarFile,
        RedirectAttributes redirectAttributes
    ) {
        return ProfileControllerSupport.handleAvatarUpload(
            userDetails.getAccountId(), avatarFile, redirectAttributes,
            accountProfileService, "/profile"
        );
    }

    @PostMapping("/change-password")
    public String changePassword(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @ModelAttribute("passwordForm") ChangePasswordRequest passwordForm,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        return ProfileControllerSupport.handlePasswordChange(
            userDetails.getAccountId(), passwordForm, bindingResult, model, redirectAttributes,
            accountProfileService, m -> populateStaffProfileModel(userDetails.getAccountId(), m),
            "auth/profile", "/profile"
        );
    }

    private void populateStaffProfileModel(Long accountId, Model model) {
        UserProfileDTO profile = accountProfileService.getProfile(accountId);
        model.addAttribute("profile", profile);
        if (!model.containsAttribute("profileForm")) {
            model.addAttribute("profileForm", ProfileUpdateRequest.builder()
                .fullName(profile.getFullName())
                .phone(profile.getPhone())
                .identityCard(profile.getIdentityCard())
                .address(profile.getAddress())
                .build());
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new ChangePasswordRequest());
        }
        model.addAttribute("pageTitle",
            I18nTextService.isCurrentLocaleEn() ? "Personal Profile & Password" : "Hồ sơ cá nhân và bảo mật");
    }
}
