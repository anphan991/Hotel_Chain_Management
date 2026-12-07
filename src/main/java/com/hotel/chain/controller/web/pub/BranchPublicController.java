package com.hotel.chain.controller.web.pub;

import com.hotel.chain.service.BranchExperienceCatalog;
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
    private final BranchExperienceCatalog experienceCatalog;

    public BranchPublicController(
        RoomSearchService roomSearchService,
        BranchExperienceCatalog experienceCatalog
    ) {
        this.roomSearchService = roomSearchService;
        this.experienceCatalog = experienceCatalog;
    }

    @GetMapping
    public String listBranches(
        @RequestParam(required = false) String city,
        @RequestParam(required = false) String collection,
        @RequestParam(required = false) String experience,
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

        BranchExperienceCatalog.ExperienceDefinition activeExperience =
            experienceCatalog.findByKey(experience).orElse(null);
        String selectedExperience = activeExperience != null ? activeExperience.key() : null;
        if (activeExperience != null) {
            filteredBranches = experienceCatalog.filterBranches(activeExperience.key(), filteredBranches);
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
        model.addAttribute("allExperiences", experienceCatalog.getAllExperiences());
        model.addAttribute("activeExperience", activeExperience);
        model.addAttribute("selectedCity", city);
        model.addAttribute("selectedCollection", collection);
        model.addAttribute("selectedExperience", selectedExperience);

        return "public/branches/list";
    }

    @GetMapping("/{id}")
    public String viewBranchDetail(
        @PathVariable("id") Long branchId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
        @RequestParam(required = false) String experience,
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

        List<BranchExperienceCatalog.ExperienceDefinition> branchExperiences =
            experienceCatalog.experiencesForCollection(branch.getCollectionSlug());
        String selectedExperience = experienceCatalog.findByKey(experience)
            .filter(def -> experienceCatalog.supportsCollection(def.key(), branch.getCollectionSlug()))
            .map(BranchExperienceCatalog.ExperienceDefinition::key)
            .orElse(null);

        model.addAttribute("pageTitle",
            I18nTextService.localizeBranchName(branch.getBranchName(), I18nTextService.isCurrentLocaleEn()));
        model.addAttribute("branch", branch);
        model.addAttribute("otherBranches", otherBranches);
        model.addAttribute("branchExperiences", branchExperiences);
        model.addAttribute("selectedExperience", selectedExperience);
        model.addAttribute("checkIn", effCheckIn);
        model.addAttribute("checkOut", effCheckOut);
        model.addAttribute("minDate", LocalDate.now());
        model.addAttribute("dateError", dateError);

        return "public/branches/detail";
    }
}
