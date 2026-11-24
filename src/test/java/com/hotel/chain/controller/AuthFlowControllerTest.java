package com.hotel.chain.controller;

import com.hotel.chain.entity.Account;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.CustomerRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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
}
