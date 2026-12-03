package com.hotel.chain.controller.web.manager;

import com.hotel.chain.dto.request.HotelServiceFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.HotelServiceCatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/manager/services")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
@RequiredArgsConstructor
public class ManagerServiceController {

    private final HotelServiceCatalogService serviceCatalogService;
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
    public String showServicesPage(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        @RequestParam(value = "categoryId", required = false) Long categoryId,
        @RequestParam(value = "keyword", required = false) String keyword,
        Model model
    ) {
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

        model.addAttribute("categories", serviceCatalogService.getAllCategories());
        model.addAttribute("services", serviceCatalogService.getServicesByBranch(branchId, categoryId, keyword));
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("keyword", keyword);

        model.addAttribute("serviceForm", new HotelServiceFormRequest());
        model.addAttribute("categoryForm", new ServiceCategoryFormRequest());
        model.addAttribute("pageTitle", "Quản Lý Dịch Vụ Chi Nhánh");

        return "manager/service/services";
    }

    @PostMapping("/save")
    public String saveService(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        @Valid @ModelAttribute("serviceForm") HotelServiceFormRequest form,
        BindingResult bindingResult,
        RedirectAttributes redirectAttributes
    ) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);

        if (bindingResult.hasErrors()) {
            String err = bindingResult.getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getDefaultMessage())
                .orElse("Dữ liệu dịch vụ không hợp lệ!");
            redirectAttributes.addFlashAttribute("errorMessage", err);
            return "redirect:/manager/services?branchId=" + branchId;
        }

        try {
            boolean isEdit = form.getId() != null;
            serviceCatalogService.saveService(branchId, form);
            redirectAttributes.addFlashAttribute("successMessage",
                isEdit ? "Cập nhật dịch vụ thành công!" : "Thêm mới dịch vụ thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/manager/services?branchId=" + branchId;
    }

    @PostMapping("/{id}/toggle")
    public String toggleServiceStatus(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        @PathVariable("id") Long serviceId,
        RedirectAttributes redirectAttributes
    ) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        try {
            serviceCatalogService.toggleServiceStatus(branchId, serviceId);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái phục vụ của dịch vụ!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/manager/services?branchId=" + branchId;
    }

    @PostMapping("/categories/save")
    public String saveCategory(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        @Valid @ModelAttribute("categoryForm") ServiceCategoryFormRequest form,
        BindingResult bindingResult,
        RedirectAttributes redirectAttributes
    ) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);

        if (bindingResult.hasErrors()) {
            String err = bindingResult.getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getDefaultMessage())
                .orElse("Tên nhóm dịch vụ không hợp lệ!");
            redirectAttributes.addFlashAttribute("errorMessage", err);
            return "redirect:/manager/services?branchId=" + branchId;
        }

        try {
            serviceCatalogService.saveCategory(form);
            redirectAttributes.addFlashAttribute("successMessage", "Lưu nhóm danh mục dịch vụ thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/manager/services?branchId=" + branchId;
    }
}
