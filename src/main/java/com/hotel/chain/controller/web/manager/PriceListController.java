package com.hotel.chain.controller.web.manager;

import com.hotel.chain.dto.request.PriceListFormRequest;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.PriceListService;
import com.hotel.chain.service.RoomTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manager/pricing")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
@RequiredArgsConstructor
public class PriceListController {

    private final PriceListService priceListService;
    private final RoomTypeService roomTypeService;

    private Long resolveBranchId(CustomUserDetails userDetails) {
        return (userDetails != null && userDetails.getBranchId() != null) ? userDetails.getBranchId() : 1L;
    }

    @GetMapping
    public String showPricingPage(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model) {
        Long branchId = resolveBranchId(userDetails);

        model.addAttribute("priceLists", priceListService.getPriceListsByBranch(branchId));
        model.addAttribute("roomTypes", roomTypeService.getRoomTypesByBranch(branchId));
        model.addAttribute("priceListForm", new PriceListFormRequest());
        model.addAttribute("pageTitle", "Thiết Lập Bảng Giá Mùa Vụ & Lễ Tết");

        return "manager/price-list/pricing";
    }

    @PostMapping("/save")
    public String savePriceList(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @ModelAttribute("priceListForm") PriceListFormRequest form,
        BindingResult bindingResult,
        RedirectAttributes redirectAttributes,
        Model model) {
        Long branchId = resolveBranchId(userDetails);

        if (bindingResult.hasErrors()) {
            model.addAttribute("priceLists", priceListService.getPriceListsByBranch(branchId));
            model.addAttribute("roomTypes", roomTypeService.getRoomTypesByBranch(branchId));
            return "manager/price-list/pricing";
        }

        try {
            priceListService.savePriceList(branchId, form);
            redirectAttributes.addFlashAttribute("successMessage", "Thiết lập bảng giá mùa vụ thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi: " + e.getMessage());
        }

        return "redirect:/manager/pricing";
    }

    @PostMapping("/{id}/toggle")
    public String toggleStatus(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        priceListService.togglePriceListStatus(id);
        redirectAttributes.addFlashAttribute("successMessage", "Thay đổi trạng thái bảng giá thành công!");
        return "redirect:/manager/pricing";
    }

    @PostMapping("/{id}/delete")
    public String deletePriceList(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        priceListService.deletePriceList(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa bảng giá!");
        return "redirect:/manager/pricing";
    }
}
