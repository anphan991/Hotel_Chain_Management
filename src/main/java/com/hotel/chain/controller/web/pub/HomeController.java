package com.hotel.chain.controller.web.pub;

import com.hotel.chain.dto.response.AmenityDTO;
import com.hotel.chain.dto.response.BranchSummaryDTO;
import com.hotel.chain.dto.response.RoomTypeSearchResultDTO;
import com.hotel.chain.service.BranchExperienceCatalog;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.service.RoomSearchService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class HomeController {

    private final RoomSearchService roomSearchService;
    private final BranchExperienceCatalog experienceCatalog;

    public HomeController(
        RoomSearchService roomSearchService,
        BranchExperienceCatalog experienceCatalog
    ) {
        this.roomSearchService = roomSearchService;
        this.experienceCatalog = experienceCatalog;
    }

    @GetMapping({"/", "/index", "/home"})
    public String home(Model model) {
        List<BranchSummaryDTO> branches = roomSearchService.getActiveBranches(null);
        List<RoomTypeSearchResultDTO> featuredRooms = roomSearchService.getFeaturedRoomTypes(6);
        List<AmenityDTO> amenities = roomSearchService.getAllActiveAmenities();

        LocalDate defaultCheckIn = LocalDate.now().plusDays(1);
        LocalDate defaultCheckOut = defaultCheckIn.plusDays(1);

        int totalPhysicalRooms = branches.stream()
            .mapToInt(b -> b.getTotalPhysicalRooms() != null ? b.getTotalPhysicalRooms() : 0)
            .sum();

        boolean en = I18nTextService.isCurrentLocaleEn();
        Map<String, List<BranchExperienceCatalog.ParticipatingBranchLink>> experienceBranches = new LinkedHashMap<>();
        for (BranchExperienceCatalog.ExperienceDefinition exp : experienceCatalog.getAllExperiences()) {
            experienceBranches.put(exp.key(), experienceCatalog.participatingBranchLinks(exp.key(), branches, en));
        }

        model.addAttribute("pageTitle", en
            ? "UTEHotel Collection - Luxury Hotels & Resorts"
            : "UTEHotel Collection - Hệ thống Khách sạn và Khu nghỉ dưỡng");
        model.addAttribute("branches", branches);
        model.addAttribute("featuredRooms", featuredRooms);
        model.addAttribute("amenities", amenities);
        model.addAttribute("experienceBranches", experienceBranches);
        model.addAttribute("defaultExperienceLinks", experienceBranches.getOrDefault("wellness", List.of()));
        model.addAttribute("defaultCheckIn", defaultCheckIn);
        model.addAttribute("defaultCheckOut", defaultCheckOut);
        model.addAttribute("minDate", LocalDate.now());
        model.addAttribute("totalBranches", branches.size());
        model.addAttribute("totalRooms", totalPhysicalRooms);

        return "public/index";
    }
}
