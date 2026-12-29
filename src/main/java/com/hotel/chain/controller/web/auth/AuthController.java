package com.hotel.chain.controller.web.auth;

import com.hotel.chain.dto.request.ChangePasswordByTokenRequest;
import com.hotel.chain.dto.request.RegisterRequest;
import com.hotel.chain.dto.request.ResetPasswordOtpRequest;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.service.AuthService;
import com.hotel.chain.service.I18nTextService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String loginPage(
        @RequestParam(value = "error", required = false) String error,
        @RequestParam(value = "disabled", required = false) String disabled,
        @RequestParam(value = "logout", required = false) String logout,
        @RequestParam(value = "registered", required = false) String registered,
        @RequestParam(value = "confirmed", required = false) String confirmed,
        @RequestParam(value = "passwordChanged", required = false) String passwordChanged,
        @RequestParam(value = "passwordReset", required = false) String passwordReset,
        @RequestParam(value = "confirmError", required = false) String confirmError,
        Model model
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (confirmError != null) {
            model.addAttribute("errorMessage", en
                ? "Invalid or expired confirmation link. Please register again or contact support."
                : "Liên kết xác nhận không hợp lệ hoặc đã hết hạn. Vui lòng đăng ký lại hoặc liên hệ hỗ trợ.");
        } else if (disabled != null) {
            model.addAttribute("errorMessage", en
                ? "Your account has not been verified or is temporarily locked. Please check your email to confirm your account."
                : "Tài khoản chưa được xác nhận hoặc đang bị tạm khóa. Vui lòng kiểm tra email để xác nhận tài khoản.");
        } else if (error != null) {
            model.addAttribute("errorMessage", en
                ? "Incorrect username, email, or password."
                : "Tên đăng nhập, email hoặc mật khẩu không chính xác.");
        }
        if (logout != null) {
            model.addAttribute("infoMessage", en
                ? "You have been signed out."
                : "Đã đăng xuất khỏi hệ thống.");
        }
        if (confirmed != null) {
            model.addAttribute("infoMessage", en
                ? "Account verified successfully. Please sign in to continue."
                : "Xác nhận tài khoản thành công. Vui lòng đăng nhập để tiếp tục.");
        }
        if (passwordChanged != null) {
            model.addAttribute("infoMessage", en
                ? "Password changed successfully. Please sign in with your new password."
                : "Đổi mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới của bạn.");
        }
        if (passwordReset != null) {
            model.addAttribute("infoMessage", en
                ? "Password reset successfully. Please sign in with your new password."
                : "Đặt lại mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới của bạn.");
        }
        if (registered != null) {
            model.addAttribute("infoMessage", en
                ? "Registration successful. Please check your email to confirm your account before signing in."
                : "Đăng ký thành công. Vui lòng kiểm tra email để xác nhận tài khoản trước khi đăng nhập.");
        }
        model.addAttribute("pageTitle", en ? "Sign In" : "Đăng nhập hệ thống");
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        if (!model.containsAttribute("registerRequest")) {
            model.addAttribute("registerRequest", new RegisterRequest());
        }
        model.addAttribute("pageTitle",
            I18nTextService.isCurrentLocaleEn() ? "Member Registration" : "Đăng ký thành viên");
        return "auth/register";
    }

    @PostMapping("/register")
    public String handleRegister(
        @Valid @ModelAttribute("registerRequest") RegisterRequest registerRequest,
        BindingResult bindingResult,
        Model model
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        model.addAttribute("pageTitle", en ? "Member Registration" : "Đăng ký thành viên");

        if (registerRequest.getPassword() != null
            && !registerRequest.getPassword().equals(registerRequest.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch",
                en ? "Confirmation password does not match" : "Mật khẩu xác nhận không khớp");
        }

        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        try {
            authService.registerCustomer(registerRequest);
            return "redirect:/login?registered=true";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
            return "auth/register";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/confirm-account")
    public String confirmAccount(@RequestParam("token") String token) {
        try {
            authService.confirmAccount(token);
            return "redirect:/login?confirmed=true";
        } catch (IllegalArgumentException ex) {
            return "redirect:/login?confirmError=true";
        }
    }

    @GetMapping("/change-password")
    public String changePasswordPage(
        @RequestParam(value = "token", required = false) String token,
        Model model
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (token == null || token.isBlank()) {
            model.addAttribute("errorMessage", en
                ? "Password reset link is missing or invalid."
                : "Liên kết đổi mật khẩu không hợp lệ hoặc bị thiếu mã xác thực.");
        }
        if (!model.containsAttribute("changePasswordRequest")) {
            model.addAttribute("changePasswordRequest",
                ChangePasswordByTokenRequest.builder().token(token != null ? token.trim() : "").build());
        }
        model.addAttribute("pageTitle", en ? "Change Account Password" : "Đổi mật khẩu tài khoản");
        return "auth/change-password";
    }

    @PostMapping("/change-password")
    public String handleChangePassword(
        @Valid @ModelAttribute("changePasswordRequest") ChangePasswordByTokenRequest request,
        BindingResult bindingResult,
        Model model
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        model.addAttribute("pageTitle", en ? "Change Account Password" : "Đổi mật khẩu tài khoản");

        if (request.getNewPassword() != null
            && !request.getNewPassword().equals(request.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch",
                en ? "Confirmation password does not match" : "Mật khẩu xác nhận không khớp");
        }
        if (bindingResult.hasErrors()) {
            return "auth/change-password";
        }

        try {
            authService.changePasswordByToken(
                request.getToken(), request.getTemporaryPassword(), request.getNewPassword());
            return "redirect:/login?passwordChanged=true";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/change-password";
        }
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage(Model model) {
        model.addAttribute("pageTitle",
            I18nTextService.isCurrentLocaleEn() ? "Password Recovery" : "Khôi phục mật khẩu");
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String handleForgotPassword(
        @RequestParam("email") String email,
        RedirectAttributes redirectAttributes,
        Model model
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        String trimmedEmail = email != null ? email.trim() : "";
        if (trimmedEmail.isEmpty()) {
            model.addAttribute("pageTitle", en ? "Password Recovery" : "Khôi phục mật khẩu");
            model.addAttribute("errorMessage", en
                ? "Please enter your registered email address."
                : "Vui lòng nhập địa chỉ email đã đăng ký.");
            return "auth/forgot-password";
        }

        authService.requestPasswordReset(trimmedEmail);
        redirectAttributes.addAttribute("email", trimmedEmail);
        redirectAttributes.addAttribute("sent", "true");
        if (en) {
            redirectAttributes.addAttribute("lang", "en");
        }
        return "redirect:/reset-password";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(
        @RequestParam(value = "email", required = false) String email,
        @RequestParam(value = "otp", required = false) String otp,
        @RequestParam(value = "sent", required = false) String sent,
        Model model
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (!model.containsAttribute("resetRequest")) {
            model.addAttribute("resetRequest", ResetPasswordOtpRequest.builder()
                .email(email)
                .otp(otp)
                .build());
        }
        if (sent != null) {
            String displayEmail = email != null ? email.trim() : "";
            model.addAttribute("infoMessage", en
                ? "If " + displayEmail + " is registered, a 6-digit verification code valid for 15 minutes has been sent to your inbox."
                : "Nếu email " + displayEmail + " đã được đăng ký, mã xác thực OTP 6 chữ số (hiệu lực 15 phút) đã được gửi tới hộp thư của bạn.");
        }
        model.addAttribute("pageTitle", en ? "Reset Password" : "Đặt lại mật khẩu");
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String handleResetPassword(
        @Valid @ModelAttribute("resetRequest") ResetPasswordOtpRequest resetRequest,
        BindingResult bindingResult,
        RedirectAttributes redirectAttributes,
        Model model
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        model.addAttribute("pageTitle", en ? "Reset Password" : "Đặt lại mật khẩu");

        if (resetRequest.getNewPassword() != null
            && !resetRequest.getNewPassword().equals(resetRequest.getConfirmNewPassword())) {
            bindingResult.rejectValue("confirmNewPassword", "password.mismatch", en
                ? "Confirmation password does not match."
                : "Mật khẩu xác nhận không khớp.");
        }
        if (bindingResult.hasErrors()) {
            return "auth/reset-password";
        }

        try {
            authService.resetPasswordWithOtp(
                resetRequest.getEmail(),
                resetRequest.getOtp(),
                resetRequest.getNewPassword(),
                resetRequest.getConfirmNewPassword()
            );
            redirectAttributes.addAttribute("passwordReset", "true");
            if (en) {
                redirectAttributes.addAttribute("lang", "en");
            }
            return "redirect:/login";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/reset-password";
        }
    }
}
