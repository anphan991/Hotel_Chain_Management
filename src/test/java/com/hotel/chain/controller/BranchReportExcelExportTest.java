package com.hotel.chain.controller;

import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.service.BranchReportExcelExporter;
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

import jakarta.servlet.http.Cookie;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BranchReportExcelExportTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HotelBranchRepository branchRepository;

    @Test
    @DisplayName("Excel Export: Chưa đăng nhập bị chuyển hướng, Lễ tân bị từ chối 403")
    void unauthorizedAndReceptionistAreRejected() throws Exception {
        mockMvc.perform(get("/manager/reports/revenue/export"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("Excel Export: Lễ tân không được xuất báo cáo doanh thu chi nhánh (403)")
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void receptionistCannotExportReport() throws Exception {
        mockMvc.perform(get("/manager/reports/revenue/export"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Excel Export: Màn hình báo cáo hiển thị nút xuất Excel và Manager xuất đúng file .xlsx chi nhánh mình")
    @WithUserDetails(value = "manager_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void managerExportsValidXlsxIsolatedToOwnBranch() throws Exception {
        HotelBranch hanoi = branchRepository.findByBranchCode("CN-HANOI").orElseThrow();
        HotelBranch danang = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();
        YearMonth now = YearMonth.now();

        mockMvc.perform(get("/manager/reports/revenue")
                .param("month", String.valueOf(now.getMonthValue()))
                .param("year", String.valueOf(now.getYear())))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("/manager/reports/revenue/export")));

        MvcResult result = mockMvc.perform(get("/manager/reports/revenue/export")
                .param("branchId", String.valueOf(danang.getId()))
                .param("month", String.valueOf(now.getMonthValue()))
                .param("year", String.valueOf(now.getYear())))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.CONTENT_TYPE,
                Matchers.startsWith(BranchReportExcelExporter.XLSX_MEDIA_TYPE)))
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                Matchers.containsString(String.format(
                    "attachment; filename=\"branch-report-%d-%d-%02d.xlsx\"",
                    hanoi.getId(), now.getYear(), now.getMonthValue()))))
            .andReturn();

        Map<String, String> zipEntries = readZipEntries(result.getResponse().getContentAsByteArray());
        assertThat(zipEntries.keySet()).contains(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml",
            "xl/worksheets/sheet2.xml"
        );
        assertThat(zipEntries.get("xl/worksheets/sheet1.xml"))
            .contains("Hà Nội")
            .doesNotContain("Đà Nẵng");
        assertThat(zipEntries.get("xl/worksheets/sheet2.xml"))
            .contains("Hà Nội");
    }

    @Test
    @DisplayName("Excel Export: Admin có thể chọn chi nhánh Đà Nẵng và ngôn ngữ EN để xuất báo cáo")
    @WithUserDetails(value = "admin", userDetailsServiceBeanName = "customUserDetailsService")
    void adminCanExportSelectedBranchInEnglishLocale() throws Exception {
        HotelBranch danang = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();
        YearMonth now = YearMonth.now();

        MvcResult result = mockMvc.perform(get("/manager/reports/revenue/export")
                .param("branchId", String.valueOf(danang.getId()))
                .param("month", String.valueOf(now.getMonthValue()))
                .param("year", String.valueOf(now.getYear()))
                .cookie(new Cookie("UTEHOTEL_LANG", "en"))
                .param("lang", "en"))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                Matchers.containsString(String.format(
                    "attachment; filename=\"branch-report-%d-%d-%02d.xlsx\"",
                    danang.getId(), now.getYear(), now.getMonthValue()))))
            .andReturn();

        Map<String, String> zipEntries = readZipEntries(result.getResponse().getContentAsByteArray());
        assertThat(zipEntries.get("xl/workbook.xml"))
            .contains("Overview - Revenue")
            .contains("Room Type Occupancy");
        assertThat(zipEntries.get("xl/worksheets/sheet1.xml"))
            .contains("Da Nang")
            .contains("Key Performance Indicators");
    }

    private Map<String, String> readZipEntries(byte[] zipBytes) throws Exception {
        Map<String, String> entries = new HashMap<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(zis.readAllBytes(), StandardCharsets.UTF_8));
                zis.closeEntry();
            }
        }
        return entries;
    }
}
