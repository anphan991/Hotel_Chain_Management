package com.hotel.chain.controller.api;

import com.hotel.chain.dto.common.ApiErrorResponse;
import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.request.ChangePasswordRequest;
import com.hotel.chain.dto.request.ForgotPasswordRequest;
import com.hotel.chain.dto.request.LoginRequest;
import com.hotel.chain.dto.request.ProfileUpdateRequest;
import com.hotel.chain.dto.request.RegisterRequest;
import com.hotel.chain.dto.request.ResetPasswordOtpRequest;
import com.hotel.chain.dto.response.UserProfileDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.security.jwt.JwtTokenProvider;
import com.hotel.chain.service.AccountProfileService;
import com.hotel.chain.service.AuthService;
import com.hotel.chain.service.I18nTextService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "1. Authentication API", description = "Đăng ký, đăng nhập JWT, đăng xuất và thông tin phiên người dùng")
public class AuthApiController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthService authService;
    private final AccountProfileService accountProfileService;

    public AuthApiController(
        AuthenticationManager authenticationManager,
        JwtTokenProvider jwtTokenProvider,
        AuthService authService,
        AccountProfileService accountProfileService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.authService = authService;
        this.accountProfileService = accountProfileService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
        @Valid @RequestBody RegisterRequest request,
        BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest()
                .body(ApiErrorResponse.of("VALIDATION_FAILED", "Dữ liệu đăng ký không hợp lệ", toFieldErrors(bindingResult)));
        }

        try {
            Account created = authService.registerCustomer(request);
            Map<String, Object> userMap = new LinkedHashMap<>();
            userMap.put("id", created.getId());
            userMap.put("username", created.getUsername());
            userMap.put("fullName", created.getFullName());
            userMap.put("email", created.getEmail());
            userMap.put("role", created.getRole().name());
            return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                    "Đăng ký thành công. Vui lòng kiểm tra email để xác nhận tài khoản trước khi đăng nhập.",
                    userMap));
        } catch (DuplicateResourceException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.of("DUPLICATE_RESOURCE", ex.getMessage(), Collections.emptyList()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                .body(ApiErrorResponse.of("VALIDATION_FAILED", ex.getMessage(), Collections.emptyList()));
        }
    }

    @GetMapping("/confirm")
    public ResponseEntity<?> confirm(@RequestParam("token") String token) {
        try {
            authService.confirmAccount(token);
            return ResponseEntity.ok(
                ApiResponse.ok("Xác nhận tài khoản thành công. Bạn có thể đăng nhập.", null));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                .body(ApiErrorResponse.of("INVALID_TOKEN", ex.getMessage(), Collections.emptyList()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
        @Valid @RequestBody LoginRequest request,
        BindingResult bindingResult,
        HttpServletRequest httpRequest,
        HttpServletResponse response
    ) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest()
                .body(ApiErrorResponse.of("VALIDATION_FAILED", "Vui lòng nhập đầy đủ thông tin đăng nhập", Collections.emptyList()));
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsernameOrEmail(), request.getPassword())
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);

            String token = jwtTokenProvider.generateToken(authentication, request.isRememberMe());
            long ttlMs = request.isRememberMe()
                ? jwtTokenProvider.getRefreshTokenExpirationMs()
                : jwtTokenProvider.getAccessTokenExpirationMs();

            ResponseCookie cookie = ResponseCookie.from(jwtTokenProvider.getCookieName(), token)
                .httpOnly(true)
                .secure(httpRequest.isSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Math.max(ttlMs / 1000, 3600))
                .build();
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

            CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
            Map<String, Object> userPayload = new LinkedHashMap<>();
            userPayload.put("id", user.getAccountId());
            userPayload.put("username", user.getUsername());
            userPayload.put("fullName", user.getFullName());
            userPayload.put("email", user.getEmail());
            userPayload.put("role", user.getRole().name());
            userPayload.put("branchId", user.getBranchId());

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("accessToken", token);
            data.put("tokenType", "Bearer");
            data.put("expiresIn", ttlMs / 1000);
            data.put("user", userPayload);

            return ResponseEntity.ok(ApiResponse.ok("Đăng nhập thành công", data));
        } catch (DisabledException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiErrorResponse.of("ACCOUNT_DISABLED", "Tài khoản đang bị tạm khóa", Collections.emptyList()));
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResponse.of("INVALID_CREDENTIALS", "Tên đăng nhập hoặc mật khẩu không chính xác", Collections.emptyList()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
        HttpServletRequest httpRequest,
        HttpServletResponse response
    ) {
        SecurityContextHolder.clearContext();
        ResponseCookie cookie = ResponseCookie.from(jwtTokenProvider.getCookieName(), "")
            .httpOnly(true)
            .secure(httpRequest.isSecure())
            .sameSite("Lax")
            .path("/")
            .maxAge(0)
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok(ApiResponse.ok("Đăng xuất thành công", null));
    }

    @GetMapping("/me")
    @Operation(summary = "Lấy thông tin tài khoản và hồ sơ đang đăng nhập (AUTH04 / UC11)")
    public ResponseEntity<?> me(Authentication authentication) {
        CustomUserDetails user = resolveUser(authentication);
        if (user == null) {
            return unauthorizedResponse();
        }
        UserProfileDTO profile = accountProfileService.getProfile(user.getAccountId());
        return ResponseEntity.ok(ApiResponse.ok("Lấy thông tin tài khoản thành công", profile));
    }

    @PutMapping("/profile")
    @Operation(summary = "Cập nhật hồ sơ cá nhân, CCCD/Passport và địa chỉ (UC11 / REQ-012 / API 1.5)")
    public ResponseEntity<?> updateProfile(
        @Valid @RequestBody ProfileUpdateRequest request,
        BindingResult bindingResult,
        Authentication authentication
    ) {
        CustomUserDetails user = resolveUser(authentication);
        if (user == null) {
            return unauthorizedResponse();
        }
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body(ApiErrorResponse.of(
                "VALIDATION_FAILED",
                en ? "Invalid profile data." : "Dữ liệu cập nhật hồ sơ không hợp lệ.",
                toFieldErrors(bindingResult)
            ));
        }

        UserProfileDTO updated = accountProfileService.updateProfile(user.getAccountId(), request);
        return ResponseEntity.ok(ApiResponse.ok(
            en ? "Profile updated successfully." : "Cập nhật hồ sơ cá nhân thành công.",
            updated
        ));
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Tải ảnh đại diện lên Cloudinary hoặc thư mục cục bộ dự phòng (UC11, UC30)")
    public ResponseEntity<?> uploadAvatar(
        @RequestParam("file") MultipartFile file,
        Authentication authentication
    ) {
        CustomUserDetails user = resolveUser(authentication);
        if (user == null) {
            return unauthorizedResponse();
        }
        boolean en = I18nTextService.isCurrentLocaleEn();
        UserProfileDTO updated = accountProfileService.uploadAvatar(user.getAccountId(), file);
        return ResponseEntity.ok(ApiResponse.ok(
            en ? "Avatar updated successfully." : "Cập nhật ảnh đại diện thành công.",
            updated
        ));
    }

    @PutMapping("/change-password")
    @Operation(summary = "Đổi mật khẩu tài khoản đang đăng nhập (UC12 / REQ-013 / API 1.6)")
    public ResponseEntity<?> changePassword(
        @Valid @RequestBody ChangePasswordRequest request,
        BindingResult bindingResult,
        Authentication authentication
    ) {
        CustomUserDetails user = resolveUser(authentication);
        if (user == null) {
            return unauthorizedResponse();
        }
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body(ApiErrorResponse.of(
                "VALIDATION_FAILED",
                en ? "Invalid password change data." : "Dữ liệu đổi mật khẩu không hợp lệ.",
                toFieldErrors(bindingResult)
            ));
        }

        accountProfileService.changePassword(user.getAccountId(), request);
        return ResponseEntity.ok(ApiResponse.ok(
            en ? "Password changed successfully." : "Đổi mật khẩu thành công.",
            null
        ));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Yêu cầu gửi mã OTP đặt lại mật khẩu qua email (UC04 / REQ-004)")
    public ResponseEntity<?> forgotPassword(
        @Valid @RequestBody ForgotPasswordRequest request,
        BindingResult bindingResult
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body(ApiErrorResponse.of(
                "VALIDATION_FAILED",
                en ? "Please enter a valid email address." : "Vui lòng nhập địa chỉ email hợp lệ.",
                toFieldErrors(bindingResult)
            ));
        }

        authService.requestPasswordReset(request.getEmail());
        return ResponseEntity.ok(ApiResponse.ok(
            en
                ? "If the email is registered, a 6-digit OTP valid for 15 minutes has been sent to your inbox."
                : "Nếu email đã được đăng ký, mã OTP 6 chữ số (hiệu lực 15 phút) đã được gửi tới hộp thư của bạn.",
            null
        ));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Xác nhận OTP 6 chữ số và đặt lại mật khẩu mới (UC04 / REQ-004)")
    public ResponseEntity<?> resetPassword(
        @Valid @RequestBody ResetPasswordOtpRequest request,
        BindingResult bindingResult
    ) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body(ApiErrorResponse.of(
                "VALIDATION_FAILED",
                en ? "Invalid reset password request." : "Dữ liệu đặt lại mật khẩu không hợp lệ.",
                toFieldErrors(bindingResult)
            ));
        }

        authService.resetPasswordWithOtp(
            request.getEmail(), request.getOtp(), request.getNewPassword(), request.getConfirmNewPassword()
        );
        return ResponseEntity.ok(ApiResponse.ok(
            en ? "Password reset successfully." : "Đặt lại mật khẩu thành công.",
            null
        ));
    }

    private CustomUserDetails resolveUser(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails user) {
            return user;
        }
        return null;
    }

    private ResponseEntity<ApiErrorResponse> unauthorizedResponse() {
        boolean en = I18nTextService.isCurrentLocaleEn();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiErrorResponse.of(
            "UNAUTHORIZED",
            en ? "Authentication is required." : "Phiên đăng nhập chưa được xác thực",
            Collections.emptyList()
        ));
    }

    private List<ApiErrorResponse.FieldErrorDetail> toFieldErrors(BindingResult bindingResult) {
        return bindingResult.getFieldErrors().stream()
            .map(fe -> ApiErrorResponse.FieldErrorDetail.builder()
                .field(fe.getField())
                .rejectedValue(fe.getRejectedValue())
                .message(fe.getDefaultMessage())
                .build())
            .collect(Collectors.toList());
    }
}
