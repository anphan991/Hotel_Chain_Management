package com.hotel.chain.controller;

import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.repository.HotelBranchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ManagerReportControllerAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HotelBranchRepository branchRepository;

    @Test
    @WithUserDetails(value = "manager_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void managerCannotSwitchToAnotherBranchByChangingRequestParameter() throws Exception {
        HotelBranch hanoi = branchRepository.findByBranchCode("CN-HANOI").orElseThrow();
        HotelBranch danang = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();
        LocalDate today = LocalDate.now();

        mockMvc.perform(get("/manager/reports/revenue")
                .param("branchId", String.valueOf(danang.getId()))
                .param("month", String.valueOf(today.getMonthValue()))
                .param("year", String.valueOf(today.getYear())))
            .andExpect(status().isOk())
            .andExpect(view().name("manager/revenue/report"))
            .andExpect(model().attribute("branchId", hanoi.getId()))
            .andExpect(model().attribute("canSwitchBranch", false))
            .andExpect(model().attribute("report", hasProperty("branchId", is(hanoi.getId()))));
    }

    @Test
    @WithUserDetails(value = "admin", userDetailsServiceBeanName = "customUserDetailsService")
    void adminCanSwitchBranch() throws Exception {
        HotelBranch danang = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();
        LocalDate today = LocalDate.now();

        mockMvc.perform(get("/manager/reports/revenue")
                .param("branchId", String.valueOf(danang.getId()))
                .param("month", String.valueOf(today.getMonthValue()))
                .param("year", String.valueOf(today.getYear())))
            .andExpect(status().isOk())
            .andExpect(model().attribute("branchId", danang.getId()))
            .andExpect(model().attribute("canSwitchBranch", true))
            .andExpect(model().attribute("branchName", containsString("Đà Nẵng")))
            .andExpect(model().attribute("report", hasProperty("branchId", is(danang.getId()))));
    }

    @Test
    @WithUserDetails(value = "manager_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void invalidMonthFallsBackToCurrentMonthWithWarning() throws Exception {
        LocalDate today = LocalDate.now();

        mockMvc.perform(get("/manager/reports/revenue")
                .param("month", "13")
                .param("year", String.valueOf(today.getYear())))
            .andExpect(status().isOk())
            .andExpect(view().name("manager/revenue/report"))
            .andExpect(model().attributeExists("errorMessage"))
            .andExpect(model().attribute("reportRequest", hasProperty("month", is(today.getMonthValue()))))
            .andExpect(model().attribute("report", hasProperty("month", is(today.getMonthValue()))));
    }

    @Test
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void receptionistCannotOpenManagerReport() throws Exception {
        mockMvc.perform(get("/manager/reports/revenue"))
            .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/manager/reports/revenue"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login"));
    }
}
