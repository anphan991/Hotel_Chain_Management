package com.hotel.chain.controller.web.manager;

import com.hotel.chain.dto.request.PriceListFormRequest;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.PriceListService;
import com.hotel.chain.service.RoomTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/manager/pricing")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
@RequiredArgsConstructor
public class PriceListController {

    private final PriceListService priceListService;
    private final RoomTypeService roomTypeService;
    private final HotelBranchRepository branchRepository;

    private Long resolveBranchId(CustomUserDetails userDetails, Long requestedBranchId) {
        if (userDetails != null && userDetails.getBranchId() != null) {
            return userDetails.getBranchId();
        }
        if (requestedBranchId != null) {
            return requestedBranchId;
        }
        return branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc().stream()
            .findFirst()
            .map(HotelBranch::getId)
            .orElse(1L);
    }

    @GetMapping
    public String showPricingPage(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        Model model) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        List<HotelBranch> allBranches = branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc();
        boolean canSwitchBranch = userDetails == null || userDetails.getBranchId() == null;
        String branchName = allBranches.stream()
            .filter(b -> b.getId().equals(branchId))
            .map(HotelBranch::getBranchName)
            .findFirst()
            .orElse("Chi nhánh #" + branchId);

        model.addAttribute("branchId", branchId);
        model.addAttribute("branchName", branchName);
        model.addAttribute("canSwitchBranch", canSwitchBranch);
        model.addAttribute("allBranches", allBranches);
        model.addAttribute("priceLists", priceListService.getPriceListsByBranch(branchId));
        model.addAttribute("roomTypes", roomTypeService.getRoomTypesByBranch(branchId));
        model.addAttribute("priceListForm", new PriceListFormRequest());
        model.addAttribute("pageTitle", "Thiết lập bảng giá mùa vụ và lễ tết");

        return "manager/price-list/pricing";
    }

    @PostMapping("/save")
    public String savePriceList(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        @Valid @ModelAttribute("priceListForm") PriceListFormRequest form,
        BindingResult bindingResult,
        RedirectAttributes redirectAttributes,
        Model model) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);

        if (bindingResult.hasErrors()) {
            List<HotelBranch> allBranches = branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc();
            boolean canSwitchBranch = userDetails == null || userDetails.getBranchId() == null;
            model.addAttribute("branchId", branchId);
            model.addAttribute("canSwitchBranch", canSwitchBranch);
            model.addAttribute("allBranches", allBranches);
            model.addAttribute("priceLists", priceListService.getPriceListsByBranch(branchId));
            model.addAttribute("roomTypes", roomTypeService.getRoomTypesByBranch(branchId));
            return "manager/price-list/pricing";
        }

        try {
            priceListService.savePriceList(branchId, form);
            redirectAttributes.addFlashAttribute("successMessage", "Thiết lập bảng giá mùa vụ thành công.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi: " + e.getMessage());
        }

        return (userDetails != null && userDetails.getBranchId() == null && requestedBranchId != null)
            ? "redirect:/manager/pricing?branchId=" + branchId
            : "redirect:/manager/pricing";
    }

    @PostMapping("/{id}/toggle")
    public String toggleStatus(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        @PathVariable("id") Long id,
        RedirectAttributes redirectAttributes) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        try {
            priceListService.togglePriceListStatus(branchId, id);
            redirectAttributes.addFlashAttribute("successMessage", "Thay đổi trạng thái bảng giá thành công.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return (userDetails != null && userDetails.getBranchId() == null && requestedBranchId != null)
            ? "redirect:/manager/pricing?branchId=" + branchId
            : "redirect:/manager/pricing";
    }

    @PostMapping("/{id}/delete")
    public String deletePriceList(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        @PathVariable("id") Long id,
        RedirectAttributes redirectAttributes) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        try {
            priceListService.deletePriceList(branchId, id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa bảng giá.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return (userDetails != null && userDetails.getBranchId() == null && requestedBranchId != null)
            ? "redirect:/manager/pricing?branchId=" + branchId
            : "redirect:/manager/pricing";
    }
}
