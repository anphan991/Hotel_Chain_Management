package com.hotel.chain.controller.web.auth;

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
        Model model
    ) {
        if (disabled != null) {
            model.addAttribute("errorMessage", "Tài khoản đang bị tạm khóa. Vui lòng liên hệ bộ phận hỗ trợ.");
        } else if (error != null) {
            model.addAttribute("errorMessage", "Tên đăng nhập, email hoặc mật khẩu không chính xác.");
        }
        if (logout != null) {
            model.addAttribute("infoMessage", "Đã đăng xuất an toàn khỏi hệ thống.");
        }
        if (registered != null) {
            model.addAttribute("infoMessage", "Đăng ký thành viên thành công. Vui lòng đăng nhập để tiếp tục.");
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
