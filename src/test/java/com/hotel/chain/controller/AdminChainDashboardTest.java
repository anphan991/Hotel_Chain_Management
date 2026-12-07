package com.hotel.chain.controller;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * UC23 / ADM01 - Executive Dashboard tổng quan toàn chuỗi.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminChainDashboardTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("UC23: khách vãng lai bị chuyển hướng khỏi /admin/dashboard")
    void anonymousRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("UC23: Quản lý chi nhánh không được truy cập dashboard toàn chuỗi")
    @WithUserDetails(value = "manager_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void managerForbidden() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("UC23: Admin xem Executive Dashboard với KPI chuỗi, xếp hạng chi nhánh và đơn mới")
    @WithUserDetails(value = "admin", userDetailsServiceBeanName = "customUserDetailsService")
    void adminSeesChainExecutiveDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/dashboard"))
            .andExpect(model().attributeExists("chainOverview", "currentMonth", "currentYear"))
            .andExpect(content().string(Matchers.containsString("Tổng quan hệ thống UTEHotel Collection")))
            .andExpect(content().string(Matchers.containsString("Doanh thu toàn chuỗi")))
            .andExpect(content().string(Matchers.containsString("Xếp hạng doanh thu toàn chuỗi")))
            .andExpect(content().string(Matchers.containsString("Phát sinh gần nhất trên toàn chuỗi")))
            .andExpect(content().string(Matchers.containsString("CN-HANOI")))
            .andExpect(content().string(Matchers.containsString("CN-DANANG")))
            .andExpect(content().string(Matchers.containsString("chainRevenueBarChart")));
    }

    @Test
    @DisplayName("Shared navbar: Admin thấy liên kết tới các màn hình UC23, UC27, UC29")
    @WithUserDetails(value = "admin", userDetailsServiceBeanName = "customUserDetailsService")
    void adminNavbarLinksUcScreens() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("href=\"/admin/dashboard\"")))
            .andExpect(content().string(Matchers.containsString("href=\"/admin/catalog\"")))
            .andExpect(content().string(Matchers.containsString("href=\"/admin/reports\"")));
    }
}
