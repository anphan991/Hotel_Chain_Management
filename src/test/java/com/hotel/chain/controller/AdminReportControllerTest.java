package com.hotel.chain.controller;

import com.hotel.chain.service.ChainFinancialReportExcelExporter;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("UC29: Khách chưa đăng nhập bị chuyển hướng; customer và manager bị từ chối 403")
    void accessControlRejectsNonAdmin() throws Exception {
        mockMvc.perform(get("/admin/reports"))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/admin/reports/export"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("UC29: Customer không thể mở báo cáo tổng hợp toàn chuỗi (403)")
    @WithUserDetails(value = "customer1", userDetailsServiceBeanName = "customUserDetailsService")
    void customerCannotAccessChainFinancialReports() throws Exception {
        mockMvc.perform(get("/admin/reports"))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/reports/export"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("UC29: Manager chi nhánh không thể mở báo cáo tổng hợp toàn chuỗi (403)")
    @WithUserDetails(value = "manager_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void managerCannotAccessChainFinancialReports() throws Exception {
        mockMvc.perform(get("/admin/reports"))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/reports/comparison"))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/reports/export"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("UC29: Admin xem báo cáo so sánh theo tháng, quý, năm, tùy chọn và xuất Excel .xlsx")
    @WithUserDetails(value = "admin", userDetailsServiceBeanName = "customUserDetailsService")
    void adminRendersComparisonViewsAndExportsValidWorkbook() throws Exception {
        int year = LocalDate.now().getYear();
        int month = LocalDate.now().getMonthValue();

        mockMvc.perform(get("/admin/reports")
                .param("periodType", "MONTH")
                .param("month", String.valueOf(month))
                .param("year", String.valueOf(year)))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/report/comparison"))
            .andExpect(model().attributeExists("report", "branchLabels", "roomRevenueValues", "occupancyValues"))
            .andExpect(content().string(Matchers.containsString("chainRevenueBreakdownChart")))
            .andExpect(content().string(Matchers.containsString("chainOccupancyCompareChart")))
            .andExpect(content().string(Matchers.containsString("/admin/reports/export")));

        mockMvc.perform(get("/admin/reports/comparison")
                .param("periodType", "QUARTER")
                .param("quarter", "4")
                .param("year", String.valueOf(year)))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/report/comparison"));

        mockMvc.perform(get("/admin/reports/comparison")
                .param("periodType", "YEAR")
                .param("year", String.valueOf(year)))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/report/comparison"));

        // Ngày kết thúc trước ngày bắt đầu -> fallback nhẹ nhàng kèm errorMessage thay vì 500
        mockMvc.perform(get("/admin/reports")
                .param("periodType", "CUSTOM")
                .param("fromDate", "2026-12-20")
                .param("toDate", "2026-12-01"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/report/comparison"))
            .andExpect(model().attributeExists("errorMessage"));

        MvcResult exportRes = mockMvc.perform(get("/admin/reports/export")
                .param("periodType", "MONTH")
                .param("month", String.valueOf(month))
                .param("year", String.valueOf(year)))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.CONTENT_TYPE,
                Matchers.startsWith(ChainFinancialReportExcelExporter.XLSX_MEDIA_TYPE)))
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                Matchers.containsString(".xlsx")))
            .andReturn();

        Map<String, String> entries = readZipEntries(exportRes.getResponse().getContentAsByteArray());
        assertThat(entries.keySet()).contains(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml"
        );
        assertThat(entries.get("xl/worksheets/sheet1.xml"))
            .contains("Hà Nội")
            .contains("Đà Nẵng");
    }

    private Map<String, String> readZipEntries(byte[] bytes) throws Exception {
        Map<String, String> entries = new HashMap<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(zis.readAllBytes(), StandardCharsets.UTF_8));
                zis.closeEntry();
            }
        }
        return entries;
    }
}
