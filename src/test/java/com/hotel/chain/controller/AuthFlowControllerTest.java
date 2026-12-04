package com.hotel.chain.controller;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.service.impl.AsyncEmailSender;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AsyncEmailSender asyncEmailSender;

    @Test
    @DisplayName("UC02: Đăng nhập thành công với tài khoản mẫu bằng username hoặc email và cấp JWT cookie")
    void webLoginShouldAuthenticateSeededAccountsAndSetJwtCookie() throws Exception {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(view().name("auth/login"));

        // Đăng nhập bằng username
        MvcResult result = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", "admin")
                .param("password", "123456"))
            .andExpect(status().is3xxRedirection())
            .andExpect(cookie().exists("ACCESS_TOKEN"))
            .andReturn();

        Cookie jwtCookie = result.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(jwtCookie).isNotNull();
        assertThat(jwtCookie.getValue()).isNotBlank();

        // Dùng JWT cookie gọi /api/auth/me không cần session
        mockMvc.perform(get("/api/auth/me").cookie(jwtCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.username").value("admin"))
            .andExpect(jsonPath("$.data.role").value("ROLE_ADMIN"));

        // Đăng nhập bằng email
        mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", "khach1@gmail.com")
                .param("password", "123456"))
            .andExpect(status().is3xxRedirection())
            .andExpect(cookie().exists("ACCESS_TOKEN"));

        // Sai mật khẩu -> redirect /login?error=true
        mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", "admin")
                .param("password", "sai_mat_khau"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?error=true"));
    }

    @Test
    @DisplayName("UC01 và UC02: Đăng ký, xác nhận email kích hoạt rồi đăng nhập thành công")
    void webRegisterAndLoginShouldWork() throws Exception {
        mockMvc.perform(get("/register"))
            .andExpect(status().isOk())
            .andExpect(view().name("auth/register"));

        mockMvc.perform(post("/register")
                .with(csrf())
                .param("fullName", "Phạm Minh Tuấn")
                .param("username", "minhtuan_test")
                .param("email", "minhtuan.test@gmail.com")
                .param("phone", "0911223344")
                .param("password", "Secret123")
                .param("confirmPassword", "Secret123"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?registered=true"));

        Account saved = accountRepository.findByUsername("minhtuan_test").orElseThrow();
        assertThat(customerRepository.findByAccountId(saved.getId())).isPresent();
        // Tài khoản mới chưa được kích hoạt và có token xác nhận
        assertThat(saved.getIsActive()).isFalse();
        assertThat(saved.getConfirmationToken()).isNotBlank();

        // Chưa xác nhận -> đăng nhập bị từ chối (chuyển tới thông báo disabled)
        mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", "minhtuan_test")
                .param("password", "Secret123"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?disabled=true"));

        // Nhấn liên kết xác nhận trong email để kích hoạt tài khoản
        mockMvc.perform(get("/confirm-account").param("token", saved.getConfirmationToken()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?confirmed=true"));

        assertThat(accountRepository.findByUsername("minhtuan_test").orElseThrow().getIsActive()).isTrue();

        // Sau khi xác nhận -> đăng nhập thành công và nhận JWT cookie
        mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", "minhtuan_test")
                .param("password", "Secret123"))
            .andExpect(status().is3xxRedirection())
            .andExpect(cookie().exists("ACCESS_TOKEN"));
    }

    @Test
    @DisplayName("API Auth: Đăng nhập REST API trả về Bearer token và kiểm tra quyền")
    void apiAuthLoginAndMeShouldWork() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"usernameOrEmail\":\"customer1\",\"password\":\"123456\",\"rememberMe\":true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.user.role").value("ROLE_CUSTOMER"))
            .andExpect(cookie().exists("ACCESS_TOKEN"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"usernameOrEmail\":\"customer1\",\"password\":\"wrong\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("UC04: Quên mật khẩu tạo OTP 6 số (15 phút), điều hướng trang nhập OTP và đặt lại mật khẩu BCrypt")
    void forgotAndResetPasswordWithOtpShouldWorkEndToEndOnWebAndApi() throws Exception {
        // 1. Trang forgot-password hiển thị bình thường cả VI và EN
        mockMvc.perform(get("/forgot-password"))
            .andExpect(status().isOk())
            .andExpect(view().name("auth/forgot-password"));
        mockMvc.perform(get("/forgot-password").cookie(new Cookie("UTEHOTEL_LANG", "en")))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Send Recovery Request")))
            .andExpect(content().string(Matchers.containsString("Already have an OTP code?")));

        // 2. Email không tồn tại vẫn trả thông báo chung (không rò rỉ dữ liệu người dùng)
        mockMvc.perform(post("/forgot-password")
                .with(csrf())
                .param("email", "notfound_uc04@example.com"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/reset-password?email=notfound_uc04*"));

        // 3. Tạo tài khoản active và gửi yêu cầu quên mật khẩu
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        String username = "uc04_" + suffix;
        String email = username + "@utehotel.vn";
        Account acc = accountRepository.save(Account.builder()
            .username(username)
            .passwordHash(passwordEncoder.encode("InitPass1"))
            .fullName("Người Dùng Quên Mật Khẩu")
            .email(email)
            .phone("0905556677")
            .role(Role.ROLE_CUSTOMER)
            .isActive(true)
            .build());

        mockMvc.perform(post("/forgot-password")
                .with(csrf())
                .param("email", email))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/reset-password?email=*&sent=true"));

        Account afterReq = accountRepository.findById(acc.getId()).orElseThrow();
        assertThat(afterReq.getPasswordResetToken()).startsWith("OTP:").hasSize(10);
        assertThat(afterReq.getPasswordResetTokenExpiresAt())
            .isAfter(LocalDateTime.now().plusMinutes(10))
            .isBefore(LocalDateTime.now().plusMinutes(20));
        String otp = afterReq.getPasswordResetToken().substring(4);

        // 4. Mở trang /reset-password (cả khi nhấn link email hoặc nhập OTP trực tiếp)
        mockMvc.perform(get("/reset-password").param("email", email).param("otp", otp).param("sent", "true"))
            .andExpect(status().isOk())
            .andExpect(view().name("auth/reset-password"))
            .andExpect(content().string(Matchers.containsString(email)))
            .andExpect(content().string(Matchers.containsString(otp)));

        // Sai OTP -> báo lỗi
        mockMvc.perform(post("/reset-password")
                .with(csrf())
                .param("email", email)
                .param("otp", "000000")
                .param("newPassword", "ResetPass2")
                .param("confirmNewPassword", "ResetPass2"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Mã xác thực OTP hoặc email không chính xác")));

        // OTP hết hạn (> 15 phút) -> báo lỗi và xóa OTP
        afterReq.setPasswordResetTokenExpiresAt(LocalDateTime.now().minusMinutes(1));
        accountRepository.save(afterReq);
        mockMvc.perform(post("/reset-password")
                .with(csrf())
                .param("email", email)
                .param("otp", otp)
                .param("newPassword", "ResetPass2")
                .param("confirmNewPassword", "ResetPass2"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Mã xác thực OTP đã hết hạn")));
        assertThat(accountRepository.findById(acc.getId()).orElseThrow().getPasswordResetToken()).isNull();

        // 5. Yêu cầu lại OTP mới và đặt lại mật khẩu thành công trên Web
        mockMvc.perform(post("/forgot-password").with(csrf()).param("email", email))
            .andExpect(status().is3xxRedirection());
        String freshOtp = accountRepository.findById(acc.getId()).orElseThrow().getPasswordResetToken().substring(4);

        mockMvc.perform(post("/reset-password")
                .with(csrf())
                .param("email", email)
                .param("otp", freshOtp)
                .param("newPassword", "ResetPass2")
                .param("confirmNewPassword", "ResetPass2"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?passwordReset=true"));

        Account afterWebReset = accountRepository.findById(acc.getId()).orElseThrow();
        assertThat(afterWebReset.getPasswordResetToken()).isNull();
        assertThat(afterWebReset.getPasswordResetTokenExpiresAt()).isNull();
        assertThat(passwordEncoder.matches("ResetPass2", afterWebReset.getPasswordHash())).isTrue();

        // Mật khẩu cũ không còn đăng nhập được; mật khẩu mới đăng nhập thành công
        mockMvc.perform(post("/login").with(csrf()).param("username", username).param("password", "InitPass1"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?error=true"));
        mockMvc.perform(post("/login").with(csrf()).param("username", username).param("password", "ResetPass2"))
            .andExpect(status().is3xxRedirection())
            .andExpect(cookie().exists("ACCESS_TOKEN"));

        // 6. Kiểm tra REST API /api/auth/forgot-password & /api/auth/reset-password
        mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));

        String apiOtp = accountRepository.findById(acc.getId()).orElseThrow().getPasswordResetToken().substring(4);
        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"otp\":\"999999\",\"newPassword\":\"ApiReset3\",\"confirmNewPassword\":\"ApiReset3\"}"))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"otp\":\"" + apiOtp + "\",\"newPassword\":\"ApiReset3\",\"confirmNewPassword\":\"ApiReset3\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"usernameOrEmail\":\"" + email + "\",\"password\":\"ApiReset3\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        // 7. Nếu Customer.email khác Account.email (vd đặt phòng dùng email khác) vẫn tra cứu & gửi OTP thành công
        String linkedCustomerEmail = "booking_" + suffix + "@utehotel.vn";
        customerRepository.save(Customer.builder()
            .account(acc)
            .fullName(acc.getFullName())
            .phone(acc.getPhone())
            .email(linkedCustomerEmail)
            .vipRank(VipRank.STANDARD)
            .build());

        mockMvc.perform(post("/forgot-password").with(csrf()).param("email", linkedCustomerEmail))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/reset-password?email=*&sent=true"));

        String linkedOtp = accountRepository.findById(acc.getId()).orElseThrow().getPasswordResetToken().substring(4);
        mockMvc.perform(post("/reset-password")
                .with(csrf())
                .param("email", linkedCustomerEmail)
                .param("otp", linkedOtp)
                .param("newPassword", "LinkedReset4")
                .param("confirmNewPassword", "LinkedReset4"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?passwordReset=true"));

        mockMvc.perform(post("/login").with(csrf()).param("username", username).param("password", "LinkedReset4"))
            .andExpect(status().is3xxRedirection())
            .andExpect(cookie().exists("ACCESS_TOKEN"));

        // 8. Kiểm tra template email/password-reset dựng MIME multipart VI/EN sạch lỗi
        Map<String, Object> viMailVars = new LinkedHashMap<>();
        viMailVars.put("isEn", false);
        viMailVars.put("fullName", "Khách Hàng");
        viMailVars.put("otp", "654321");
        viMailVars.put("expiryMinutes", 15L);
        viMailVars.put("resetUrl", "http://localhost:8889/reset-password?email=test%40utehotel.vn&otp=654321");
        MimeMessage viMail = asyncEmailSender.buildMimeMessage(
            "test@utehotel.vn", "Mã OTP", "email/password-reset", viMailVars, null, Locale.forLanguageTag("vi")
        );
        assertThat(extractMimeText(viMail)).contains("654321").contains("http://localhost:8889/reset-password");

        Map<String, Object> enMailVars = new LinkedHashMap<>(viMailVars);
        enMailVars.put("isEn", true);
        MimeMessage enMail = asyncEmailSender.buildMimeMessage(
            "test@utehotel.vn", "OTP Code", "email/password-reset", enMailVars, null, Locale.ENGLISH
        );
        assertThat(extractMimeText(enMail)).contains("654321").contains("Reset Password Now");
    }

    private String extractMimeText(Part part) throws Exception {
        Object content = part.getContent();
        if (content instanceof String str) {
            return str;
        }
        if (content instanceof Multipart mp) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < mp.getCount(); i++) {
                sb.append(extractMimeText(mp.getBodyPart(i))).append('\n');
            }
            return sb.toString();
        }
        return "";
    }
}
