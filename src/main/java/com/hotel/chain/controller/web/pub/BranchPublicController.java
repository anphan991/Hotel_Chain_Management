package com.hotel.chain.controller.web.pub;

import com.hotel.chain.service.I18nTextService;

import com.hotel.chain.dto.response.BranchDetailDTO;
import com.hotel.chain.dto.response.BranchSummaryDTO;
import com.hotel.chain.exception.InvalidDateRangeException;
import com.hotel.chain.service.RoomSearchService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/branches")
public class BranchPublicController {

    private final RoomSearchService roomSearchService;

    public BranchPublicController(RoomSearchService roomSearchService) {
        this.roomSearchService = roomSearchService;
    }

    @GetMapping
    public String listBranches(
        @RequestParam(required = false) String city,
        @RequestParam(required = false) String collection,
        Model model
    ) {
        List<BranchSummaryDTO> allBranches = roomSearchService.getActiveBranches(null);
        List<BranchSummaryDTO> filteredBranches = (city != null && !city.isBlank())
            ? roomSearchService.getActiveBranches(city)
            : allBranches;

        if (collection != null && !collection.isBlank()) {
            String targetSlug = collection.trim().toLowerCase();
            filteredBranches = filteredBranches.stream()
                .filter(b -> targetSlug.equalsIgnoreCase(b.getCollectionSlug()))
                .collect(Collectors.toList());
        }

        List<String> availableCities = allBranches.stream()
            .map(BranchSummaryDTO::getCity)
            .filter(Objects::nonNull)
            .distinct()
            .collect(Collectors.toList());

        model.addAttribute("pageTitle",
            I18nTextService.isCurrentLocaleEn() ? "UTEHotel Collection Destinations" : "Hệ Thống Điểm Đến UTEHotel Toàn Quốc");
        model.addAttribute("branches", filteredBranches);
        model.addAttribute("availableCities", availableCities);
        model.addAttribute("selectedCity", city);
        model.addAttribute("selectedCollection", collection);

        return "public/branches/list";
    }

    @GetMapping("/{id}")
    public String viewBranchDetail(
        @PathVariable("id") Long branchId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
        Model model
    ) {
        LocalDate effCheckIn = checkIn != null ? checkIn : LocalDate.now().plusDays(1);
        LocalDate effCheckOut = checkOut != null ? checkOut : effCheckIn.plusDays(1);
        String dateError = null;

        try {
            if (checkIn != null || checkOut != null) {
                roomSearchService.validateDateRange(effCheckIn, effCheckOut);
            }
        } catch (InvalidDateRangeException ex) {
            dateError = ex.getMessage();
            effCheckIn = LocalDate.now().plusDays(1);
            effCheckOut = effCheckIn.plusDays(1);
        }

        BranchDetailDTO branch = roomSearchService.getBranchDetail(branchId, effCheckIn, effCheckOut);
        List<BranchSummaryDTO> otherBranches = roomSearchService.getActiveBranches(null).stream()
            .filter(b -> !b.getId().equals(branchId))
            .collect(Collectors.toList());

        model.addAttribute("pageTitle",
            I18nTextService.localizeBranchName(branch.getBranchName(), I18nTextService.isCurrentLocaleEn()));
        model.addAttribute("branch", branch);
        model.addAttribute("otherBranches", otherBranches);
        model.addAttribute("checkIn", effCheckIn);
        model.addAttribute("checkOut", effCheckOut);
        model.addAttribute("minDate", LocalDate.now());
        model.addAttribute("dateError", dateError);

        return "public/branches/detail";
    }
}
