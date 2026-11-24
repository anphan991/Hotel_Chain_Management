package com.hotel.chain.controller.api;

import com.hotel.chain.dto.common.ApiErrorResponse;
import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.request.LoginRequest;
import com.hotel.chain.dto.request.RegisterRequest;
import com.hotel.chain.entity.Account;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.security.jwt.JwtTokenProvider;
import com.hotel.chain.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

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

    public AuthApiController(
        AuthenticationManager authenticationManager,
        JwtTokenProvider jwtTokenProvider,
        AuthService authService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
        @Valid @RequestBody RegisterRequest request,
        BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            List<ApiErrorResponse.FieldErrorDetail> errors = bindingResult.getFieldErrors().stream()
                .map(fe -> ApiErrorResponse.FieldErrorDetail.builder()
                    .field(fe.getField())
                    .rejectedValue(fe.getRejectedValue())
                    .message(fe.getDefaultMessage())
                    .build())
                .collect(Collectors.toList());
            return ResponseEntity.badRequest()
                .body(ApiErrorResponse.of("VALIDATION_FAILED", "Dữ liệu đăng ký không hợp lệ", errors));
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

            Cookie cookie = new Cookie(jwtTokenProvider.getCookieName(), token);
            cookie.setHttpOnly(true);
            cookie.setPath("/");
            cookie.setMaxAge((int) Math.max(ttlMs / 1000, 3600));
            response.addCookie(cookie);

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
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletResponse response) {
        SecurityContextHolder.clearContext();
        Cookie cookie = new Cookie(jwtTokenProvider.getCookieName(), "");
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        return ResponseEntity.ok(ApiResponse.ok("Đăng xuất thành công", null));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails user)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResponse.of("UNAUTHORIZED", "Phiên đăng nhập chưa được xác thực", Collections.emptyList()));
        }
        Map<String, Object> userPayload = new LinkedHashMap<>();
        userPayload.put("id", user.getAccountId());
        userPayload.put("username", user.getUsername());
        userPayload.put("fullName", user.getFullName());
        userPayload.put("email", user.getEmail());
        userPayload.put("role", user.getRole().name());
        userPayload.put("branchId", user.getBranchId());
        return ResponseEntity.ok(ApiResponse.ok("Lấy thông tin tài khoản thành công", userPayload));
    }
}
