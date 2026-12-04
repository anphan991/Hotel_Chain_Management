package com.hotel.chain.controller.web.auth;

import com.hotel.chain.dto.request.ChangePasswordRequest;
import com.hotel.chain.dto.request.ProfileUpdateRequest;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.FileTooLargeException;
import com.hotel.chain.exception.ImageStorageException;
import com.hotel.chain.exception.UnsupportedImageFormatException;
import com.hotel.chain.service.AccountProfileService;
import com.hotel.chain.service.I18nTextService;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.function.Consumer;

/**
 * Helper dùng chung cho luồng cập nhật hồ sơ, tải avatar và đổi mật khẩu giữa /customer/profile và /profile.
 */
public final class ProfileControllerSupport {

    private ProfileControllerSupport() {
    }

    public static String handleProfileUpdate(
        Long accountId,
        ProfileUpdateRequest profileForm,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes,
        AccountProfileService service,
        Consumer<Model> modelPopulator,
        String viewName,
        String redirectTarget
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (bindingResult.hasErrors()) {
            model.addAttribute("passwordForm", new ChangePasswordRequest());
            modelPopulator.accept(model);
            return viewName;
        }

        try {
            service.updateProfile(accountId, profileForm);
            redirectAttributes.addFlashAttribute("profileSuccess", en
                ? "Your personal profile has been updated."
                : "Đã cập nhật thông tin hồ sơ cá nhân thành công.");
            return "redirect:" + redirectTarget;
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
        } catch (IllegalArgumentException ex) {
            model.addAttribute("profileError", ex.getMessage());
        }

        model.addAttribute("passwordForm", new ChangePasswordRequest());
        modelPopulator.accept(model);
        return viewName;
    }

    public static String handleAvatarUpload(
        Long accountId,
        MultipartFile avatarFile,
        RedirectAttributes redirectAttributes,
        AccountProfileService service,
        String redirectTarget
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        try {
            service.uploadAvatar(accountId, avatarFile);
            redirectAttributes.addFlashAttribute("profileSuccess", en
                ? "Your avatar has been updated."
                : "Đã cập nhật ảnh đại diện thành công.");
        } catch (FileTooLargeException | UnsupportedImageFormatException | ImageStorageException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("profileError", ex.getMessage());
        }
        return "redirect:" + redirectTarget;
    }

    public static String handlePasswordChange(
        Long accountId,
        ChangePasswordRequest passwordForm,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes,
        AccountProfileService service,
        Consumer<Model> modelPopulator,
        String viewName,
        String redirectTarget
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (passwordForm.getNewPassword() != null
            && !passwordForm.getNewPassword().equals(passwordForm.getConfirmNewPassword())) {
            bindingResult.rejectValue("confirmNewPassword", "password.mismatch", en
                ? "Confirmation password does not match."
                : "Mật khẩu xác nhận không khớp.");
        }

        if (bindingResult.hasErrors()) {
            modelPopulator.accept(model);
            return viewName;
        }

        try {
            service.changePassword(accountId, passwordForm);
            redirectAttributes.addFlashAttribute("passwordSuccess", en
                ? "Your password has been changed successfully."
                : "Đã đổi mật khẩu tài khoản thành công.");
            return "redirect:" + redirectTarget;
        } catch (IllegalArgumentException ex) {
            model.addAttribute("passwordError", ex.getMessage());
        }

        modelPopulator.accept(model);
        return viewName;
    }
}
