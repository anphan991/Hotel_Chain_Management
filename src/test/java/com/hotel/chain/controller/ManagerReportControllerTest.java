package com.hotel.chain.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ManagerReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithUserDetails(value = "manager_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void managerCanRenderRevenueReportPage() throws Exception {
        LocalDate today = LocalDate.now();

        mockMvc.perform(get("/manager/reports/revenue")
                .param("month", String.valueOf(today.getMonthValue()))
                .param("year", String.valueOf(today.getYear())))
            .andExpect(status().isOk())
            .andExpect(view().name("manager/revenue/report"))
            .andExpect(model().attributeExists("report", "dailyLabels", "occupancyLabels"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("revenueLineChart")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("revenueDoughnutChart")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("occupancyBarChart")));
    }
}
