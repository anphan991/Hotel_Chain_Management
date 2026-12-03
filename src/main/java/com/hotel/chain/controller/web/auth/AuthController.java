package com.hotel.chain.controller.web.auth;

import com.hotel.chain.dto.request.ChangePasswordByTokenRequest;
import com.hotel.chain.dto.request.RegisterRequest;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
        @RequestParam(value = "confirmError", required = false) String confirmError,
        Model model
    ) {
        if (confirmError != null) {
            model.addAttribute("errorMessage",
                "Liên kết xác nhận không hợp lệ hoặc đã hết hạn. Vui lòng đăng ký lại hoặc liên hệ hỗ trợ.");
        } else if (disabled != null) {
            model.addAttribute("errorMessage",
                "Tài khoản chưa được xác nhận hoặc đang bị tạm khóa. Vui lòng kiểm tra email để xác nhận tài khoản.");
        } else if (error != null) {
            model.addAttribute("errorMessage", "Tên đăng nhập, email hoặc mật khẩu không chính xác.");
        }
        if (logout != null) {
            model.addAttribute("infoMessage", "Đã đăng xuất khỏi hệ thống.");
        }
        if (confirmed != null) {
            model.addAttribute("infoMessage", "Xác nhận tài khoản thành công. Vui lòng đăng nhập để tiếp tục.");
        }
        if (passwordChanged != null) {
            model.addAttribute("infoMessage",
                "Đổi mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới của bạn.");
        }
        if (registered != null) {
            model.addAttribute("infoMessage",
                "Đăng ký thành công. Vui lòng kiểm tra email để xác nhận tài khoản trước khi đăng nhập.");
        }
        model.addAttribute("pageTitle", "Đăng nhập hệ thống");
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        if (!model.containsAttribute("registerRequest")) {
            model.addAttribute("registerRequest", new RegisterRequest());
        }
        model.addAttribute("pageTitle", "Đăng ký thành viên");
        return "auth/register";
    }

    @PostMapping("/register")
    public String handleRegister(
        @Valid @ModelAttribute("registerRequest") RegisterRequest registerRequest,
        BindingResult bindingResult,
        Model model
    ) {
        model.addAttribute("pageTitle", "Đăng ký thành viên");

        if (registerRequest.getPassword() != null
            && !registerRequest.getPassword().equals(registerRequest.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Mật khẩu xác nhận không khớp");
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
        @RequestParam("token") String token,
        Model model
    ) {
        if (!model.containsAttribute("changePasswordRequest")) {
            model.addAttribute("changePasswordRequest",
                ChangePasswordByTokenRequest.builder().token(token).build());
        }
        model.addAttribute("pageTitle", "Đổi mật khẩu tài khoản");
        return "auth/change-password";
    }

    @PostMapping("/change-password")
    public String handleChangePassword(
        @Valid @ModelAttribute("changePasswordRequest") ChangePasswordByTokenRequest request,
        BindingResult bindingResult,
        Model model
    ) {
        model.addAttribute("pageTitle", "Đổi mật khẩu tài khoản");

        if (request.getNewPassword() != null
            && !request.getNewPassword().equals(request.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Mật khẩu xác nhận không khớp");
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
        model.addAttribute("pageTitle", "Khôi phục mật khẩu");
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String handleForgotPassword(
        @RequestParam("email") String email,
        Model model
    ) {
        model.addAttribute("pageTitle", "Khôi phục mật khẩu");
        model.addAttribute("infoMessage",
            "Nếu email " + email + " đã được đăng ký, hướng dẫn đặt lại mật khẩu đã được ghi nhận xử lý.");
        return "auth/forgot-password";
    }
}
