package com.hotel.chain.controller.web.admin;

import com.hotel.chain.dto.request.AmenityFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.ServiceCategory;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.service.SharedCatalogAdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * UC27 / REQ-032 - Quản trị danh mục dùng chung toàn chuỗi (Tiện nghi chuẩn và Nhóm dịch vụ mẫu).
 */
@Controller
@RequestMapping("/admin/catalog")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCatalogController {

    private final SharedCatalogAdminService sharedCatalogAdminService;

    public AdminCatalogController(SharedCatalogAdminService sharedCatalogAdminService) {
        this.sharedCatalogAdminService = sharedCatalogAdminService;
    }

    @GetMapping
    public String showCatalogPage(Model model) {
        if (!model.containsAttribute("amenityForm")) {
            model.addAttribute("amenityForm", AmenityFormRequest.builder()
                .iconClass("bi-check2-circle")
                .isActive(true)
                .build());
        }
        if (!model.containsAttribute("categoryForm")) {
            model.addAttribute("categoryForm", new ServiceCategoryFormRequest());
        }
        populateCatalogModel(model);
        return "admin/catalog";
    }

    @PostMapping("/amenities/save")
    public String saveAmenity(
        @Valid @ModelAttribute("amenityForm") AmenityFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categoryForm", new ServiceCategoryFormRequest());
            populateCatalogModel(model);
            return "admin/catalog";
        }
        try {
            Amenity saved = sharedCatalogAdminService.saveAmenity(form);
            redirectAttributes.addFlashAttribute("successMessage",
                "Đã lưu tiện nghi chuẩn '" + saved.getAmenityName() + "' (" + saved.getAmenityCode() + ").");
            return "redirect:/admin/catalog";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
        } catch (ResourceNotFoundException | IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
        }
        model.addAttribute("categoryForm", new ServiceCategoryFormRequest());
        populateCatalogModel(model);
        return "admin/catalog";
    }

    @PostMapping("/amenities/{id}/toggle")
    public String toggleAmenity(
        @PathVariable("id") Long amenityId,
        RedirectAttributes redirectAttributes
    ) {
        try {
            Amenity updated = sharedCatalogAdminService.toggleAmenityActive(amenityId);
            String state = Boolean.TRUE.equals(updated.getIsActive()) ? "kích hoạt" : "tạm ẩn";
            redirectAttributes.addFlashAttribute("successMessage",
                "Đã " + state + " tiện nghi '" + updated.getAmenityName() + "'.");
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/catalog";
    }

    @PostMapping("/categories/save")
    public String saveServiceCategory(
        @Valid @ModelAttribute("categoryForm") ServiceCategoryFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("amenityForm", AmenityFormRequest.builder()
                .iconClass("bi-check2-circle")
                .isActive(true)
                .build());
            populateCatalogModel(model);
            return "admin/catalog";
        }
        try {
            ServiceCategory saved = sharedCatalogAdminService.saveServiceCategory(form);
            redirectAttributes.addFlashAttribute("successMessage",
                "Đã lưu nhóm dịch vụ chung '" + saved.getCategoryName() + "'.");
            return "redirect:/admin/catalog";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
        } catch (ResourceNotFoundException | IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
        }
        model.addAttribute("amenityForm", AmenityFormRequest.builder()
            .iconClass("bi-check2-circle")
            .isActive(true)
            .build());
        populateCatalogModel(model);
        return "admin/catalog";
    }

    private void populateCatalogModel(Model model) {
        model.addAttribute("amenities", sharedCatalogAdminService.getAllAmenities());
        model.addAttribute("categories", sharedCatalogAdminService.getAllServiceCategories());
        model.addAttribute("pageTitle", "Quản lý danh mục dùng chung toàn chuỗi");
    }
}
