package com.hotel.chain.controller.web.admin;

import com.hotel.chain.dto.request.ReviewModerationRequest;
import com.hotel.chain.dto.response.AdminReviewRowDTO;
import com.hotel.chain.entity.enums.ReviewStatus;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.service.ReviewModerationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * UC28 / ADM06 - Kiểm duyệt đánh giá khách hàng toàn chuỗi.
 */
@Controller
@RequestMapping("/admin/reviews")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReviewController {

    private final ReviewModerationService reviewModerationService;
    private final HotelBranchRepository branchRepository;

    public AdminReviewController(
        ReviewModerationService reviewModerationService,
        HotelBranchRepository branchRepository
    ) {
        this.reviewModerationService = reviewModerationService;
        this.branchRepository = branchRepository;
    }

    @GetMapping
    public String listReviews(
        @RequestParam(value = "status", required = false) String status,
        @RequestParam(value = "branchId", required = false) Long branchId,
        @RequestParam(value = "rating", required = false) Integer rating,
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "10") int size,
        Model model
    ) {
        Page<AdminReviewRowDTO> reviews = reviewModerationService.searchReviews(
            status, branchId, rating, keyword,
            PageRequest.of(Math.max(page, 0), Math.max(size, 1)));

        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("ALL", reviewModerationService.countByStatus("ALL"));
        for (ReviewStatus s : ReviewStatus.values()) {
            counts.put(s.name(), reviewModerationService.countByStatus(s.name()));
        }

        model.addAttribute("reviews", reviews);
        model.addAttribute("counts", counts);
        model.addAttribute("statuses", ReviewStatus.values());
        model.addAttribute("branches", branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedBranchId", branchId);
        model.addAttribute("selectedRating", rating);
        model.addAttribute("keyword", keyword);
        model.addAttribute("pageTitle", "Kiểm duyệt đánh giá khách hàng");
        return "admin/review/list";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(
        @PathVariable("id") Long reviewId,
        @Valid @ModelAttribute ReviewModerationRequest request,
        BindingResult bindingResult,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            String msg = bindingResult.getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getDefaultMessage())
                .orElse("Trạng thái kiểm duyệt không hợp lệ.");
            redirectAttributes.addFlashAttribute("errorMessage", msg);
            return "redirect:/admin/reviews";
        }
        try {
            AdminReviewRowDTO updated = reviewModerationService.updateStatus(
                reviewId, request.getStatus());
            redirectAttributes.addFlashAttribute("successMessage",
                "Đã cập nhật đánh giá #" + updated.getId()
                    + " sang trạng thái " + updated.getStatusLabel() + ".");
        } catch (IllegalArgumentException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/reviews";
    }
}
