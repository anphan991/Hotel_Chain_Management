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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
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

    private Review createPendingReview(String commentToken) {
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
            .commentText("Can kiem duyet boi Admin " + commentToken)
            .status("PENDING")
            .build());
    }

    @Test
    @DisplayName("UC28: Admin duyệt/ẩn đánh giá trên /admin/reviews, đánh giá chỉ công khai khi APPROVED")
    void adminModeratesReviewStatus() throws Exception {
        String token = "UC28-" + UUID.randomUUID().toString().substring(0, 8);
        Review review = createPendingReview(token);
        Long reviewId = review.getId();
        Long roomTypeId = review.getRoomType().getId();

        // 1. Chưa đăng nhập -> chuyển hướng tới /login
        mockMvc.perform(get("/admin/reviews"))
            .andExpect(status().is3xxRedirection());

        // 2. Khách hàng đăng nhập không có quyền ADMIN -> 403
        Cookie customerCookie = loginAs("customer1", "123456");
        mockMvc.perform(get("/admin/reviews").cookie(customerCookie))
            .andExpect(status().isForbidden());

        // 3. Đánh giá PENDING chưa hiển thị trên trang công khai
        //    (dùng jsonPath + mã token ASCII để không phụ thuộc charset của response)
        mockMvc.perform(get("/api/public/room-types/{id}/reviews", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.content[*].commentText",
                Matchers.not(Matchers.hasItem(Matchers.containsString(token)))));

        // 4. Trang kiểm duyệt của Admin hiển thị đánh giá đang chờ duyệt
        Cookie adminCookie = loginAs("admin", "123456");
        mockMvc.perform(get("/admin/reviews").param("status", "PENDING").cookie(adminCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Phạm Khách UC28")))
            .andExpect(content().string(Matchers.containsString("Đang chờ Admin duyệt")));

        // 5. Lọc theo từ khóa trả về đúng bản ghi, sai từ khóa trả về rỗng
        mockMvc.perform(get("/admin/reviews").param("keyword", "uc28_").cookie(adminCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Phạm Khách UC28")));
        mockMvc.perform(get("/admin/reviews").param("keyword", "khong-ton-tai-xyz").cookie(adminCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Không có đánh giá nào phù hợp")));

        // 6. Duyệt bằng form -> đổi sang APPROVED
        mockMvc.perform(post("/admin/reviews/{id}/status", reviewId)
                .with(csrf())
                .cookie(adminCookie)
                .param("status", "APPROVED"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/reviews"))
            .andExpect(flash().attributeExists("successMessage"));
        assertThat(reviewRepository.findById(reviewId).orElseThrow().getStatus())
            .isEqualTo("APPROVED");

        // 7. Đánh giá đã duyệt hiển thị công khai
        mockMvc.perform(get("/api/public/room-types/{id}/reviews", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.content[*].commentText",
                Matchers.hasItem(Matchers.containsString(token))));

        // 8. Ẩn bằng form -> biến mất khỏi trang công khai
        mockMvc.perform(post("/admin/reviews/{id}/status", reviewId)
                .with(csrf())
                .cookie(adminCookie)
                .param("status", "HIDDEN"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/reviews"));
        assertThat(reviewRepository.findById(reviewId).orElseThrow().getStatus())
            .isEqualTo("HIDDEN");

        mockMvc.perform(get("/api/public/room-types/{id}/reviews", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.content[*].commentText",
                Matchers.not(Matchers.hasItem(Matchers.containsString(token)))));

        // 9. Trạng thái không hợp lệ -> giữ nguyên trạng thái và báo lỗi qua flash message
        mockMvc.perform(post("/admin/reviews/{id}/status", reviewId)
                .with(csrf())
                .cookie(adminCookie)
                .param("status", "BOGUS"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/reviews"))
            .andExpect(flash().attributeExists("errorMessage"));
        assertThat(reviewRepository.findById(reviewId).orElseThrow().getStatus())
            .isEqualTo("HIDDEN");

        // 10. Đánh giá không tồn tại -> báo lỗi, không làm sập trang
        mockMvc.perform(post("/admin/reviews/{id}/status", 9_999_999L)
                .with(csrf())
                .cookie(adminCookie)
                .param("status", "APPROVED"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/reviews"))
            .andExpect(flash().attributeExists("errorMessage"));
    }
}
