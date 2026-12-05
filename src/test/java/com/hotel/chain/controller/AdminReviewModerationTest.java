package com.hotel.chain.controller;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Review;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.ReviewRepository;
import com.hotel.chain.repository.RoomTypeRepository;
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

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminReviewModerationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private HotelBranchRepository branchRepository;

    @Autowired
    private RoomTypeRepository roomTypeRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Cookie loginAs(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", username)
                .param("password", password))
            .andExpect(status().is3xxRedirection())
            .andReturn();
        Cookie cookie = res.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private Review createPendingReview() {
        HotelBranch branch = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();
        RoomType roomType = roomTypeRepository.findByBranchId(branch.getId()).get(0);

        String suffix = UUID.randomUUID().toString().substring(0, 6);
        Account acc = accountRepository.save(Account.builder()
            .username("uc28cust_" + suffix)
            .passwordHash(passwordEncoder.encode("123456"))
            .fullName("Phạm Khách UC28")
            .email("uc28_" + suffix + "@utehotel.vn")
            .phone("0912000111")
            .role(Role.ROLE_CUSTOMER)
            .isActive(true)
            .build());

        Customer customer = customerRepository.save(Customer.builder()
            .account(acc)
            .fullName("Phạm Khách UC28")
            .phone("0912000111")
            .email("uc28_" + suffix + "@utehotel.vn")
            .vipRank(VipRank.STANDARD)
            .totalSpent(BigDecimal.ZERO)
            .loyaltyPoints(0)
            .build());

        return reviewRepository.save(Review.builder()
            .customer(customer)
            .roomType(roomType)
            .ratingStars(2)
            .commentText("Nội dung đánh giá cần kiểm duyệt bởi Admin.")
            .status("PENDING")
            .build());
    }

    @Test
    @DisplayName("UC28: Admin duyệt/ẩn đánh giá qua Web & API, và phân quyền /api/admin/**")
    void adminModeratesReviewStatus() throws Exception {
        Review review = createPendingReview();
        Long reviewId = review.getId();
        Long roomTypeId = review.getRoomType().getId();

        // 1. Chưa đăng nhập -> /admin/reviews chuyển hướng đăng nhập, API trả 401
        mockMvc.perform(get("/admin/reviews"))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(put("/api/admin/reviews/{id}/status", reviewId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"APPROVED\"}"))
            .andExpect(status().isUnauthorized());

        // 2. Khách hàng đăng nhập không được phép truy cập endpoint admin -> 403
        Cookie customerCookie = loginAs("customer1", "123456");
        mockMvc.perform(put("/api/admin/reviews/{id}/status", reviewId)
                .cookie(customerCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"APPROVED\"}"))
            .andExpect(status().isForbidden());

        // 3. Đánh giá PENDING chưa xuất hiện trên API công khai
        mockMvc.perform(get("/api/public/room-types/{id}/reviews", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.not(Matchers.containsString(
                "Nội dung đánh giá cần kiểm duyệt bởi Admin."))));

        // 4. Admin đăng nhập -> trang kiểm duyệt hiển thị đúng đánh giá
        Cookie adminCookie = loginAs("admin", "123456");
        mockMvc.perform(get("/admin/reviews").param("status", "PENDING").cookie(adminCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Phạm Khách UC28")));

        // 5. Duyệt qua Web form -> đổi trạng thái APPROVED và redirect
        mockMvc.perform(post("/admin/reviews/{id}/status", reviewId)
                .with(csrf())
                .cookie(adminCookie)
                .param("status", "APPROVED"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/reviews"));
        assertThat(reviewRepository.findById(reviewId).orElseThrow().getStatus())
            .isEqualTo("APPROVED");

        // 6. Đánh giá đã duyệt hiển thị công khai trên API
        mockMvc.perform(get("/api/public/room-types/{id}/reviews", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString(
                "Nội dung đánh giá cần kiểm duyệt bởi Admin.")));

        // 7. Ẩn qua API -> biến mất khỏi trang công khai
        mockMvc.perform(put("/api/admin/reviews/{id}/status", reviewId)
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"HIDDEN\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.status").value("HIDDEN"))
            .andExpect(jsonPath("$.data.statusLabel").value("Đã ẩn"));
        assertThat(reviewRepository.findById(reviewId).orElseThrow().getStatus())
            .isEqualTo("HIDDEN");

        mockMvc.perform(get("/api/public/room-types/{id}/reviews", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.not(Matchers.containsString(
                "Nội dung đánh giá cần kiểm duyệt bởi Admin."))));

        // 8. Trạng thái không hợp lệ -> 400
        mockMvc.perform(put("/api/admin/reviews/{id}/status", reviewId)
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"BOGUS\"}"))
            .andExpect(status().isBadRequest());

        // 9. Đánh giá không tồn tại -> 404
        mockMvc.perform(put("/api/admin/reviews/{id}/status", 9_999_999L)
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"APPROVED\"}"))
            .andExpect(status().isNotFound());
    }
}
