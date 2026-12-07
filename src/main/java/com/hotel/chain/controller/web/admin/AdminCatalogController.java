package com.hotel.chain.controller.web.admin;

import com.hotel.chain.dto.request.AmenityFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.dto.response.AmenityAdminRowDTO;
import com.hotel.chain.dto.response.ServiceCategoryAdminRowDTO;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.mapper.SharedCatalogMapper;
import com.hotel.chain.service.SharedCatalogAdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * UC27 - Quản lý danh mục dùng chung: Amenity & ServiceCategory.
 * Hỗ trợ cả giao diện 1 trang (/admin/catalog) và giao diện tách tab (/admin/catalogs, /admin/amenities).
 */
@Controller
@PreAuthorize("hasRole('ADMIN')")
public class AdminCatalogController {

    private static final String REDIRECT_SINGLE_PAGE = "redirect:/admin/catalog";
    private static final String REDIRECT_AMENITIES = "redirect:/admin/catalogs?tab=amenities";
    private static final String REDIRECT_CATEGORIES = "redirect:/admin/catalogs?tab=categories";
    private static final String SINGLE_PAGE_VIEW = "admin/catalog";
    private static final String AMENITY_FORM_VIEW = "admin/amenity/form";
    private static final String CATEGORY_FORM_VIEW = "admin/amenity/category-form";

    private final SharedCatalogAdminService catalogService;
    private final SharedCatalogMapper mapper;

    public AdminCatalogController(SharedCatalogAdminService catalogService, SharedCatalogMapper mapper) {
        this.catalogService = catalogService;
        this.mapper = mapper;
    }

    // ===================== Single-Page (/admin/catalog) =====================

    @GetMapping("/admin/catalog")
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
        populateSinglePageModel(model);
        return SINGLE_PAGE_VIEW;
    }

    @PostMapping("/admin/catalog/amenities/save")
    public String saveAmenity(
        @Valid @ModelAttribute("amenityForm") AmenityFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (!bindingResult.hasErrors()) {
            try {
                AmenityAdminRowDTO saved = catalogService.saveAmenity(form);
                redirectAttributes.addFlashAttribute("successMessage",
                    "Đã lưu tiện nghi chuẩn '" + saved.getAmenityName() + "' (" + saved.getAmenityCode() + ").");
                return REDIRECT_SINGLE_PAGE;
            } catch (DuplicateResourceException ex) {
                bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
            } catch (ResourceNotFoundException | IllegalArgumentException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        model.addAttribute("categoryForm", new ServiceCategoryFormRequest());
        populateSinglePageModel(model);
        return SINGLE_PAGE_VIEW;
    }

    @PostMapping("/admin/catalog/amenities/{id}/toggle")
    public String toggleAmenitySinglePage(
        @PathVariable("id") Long amenityId,
        RedirectAttributes redirectAttributes
    ) {
        try {
            AmenityAdminRowDTO updated = catalogService.toggleAmenityActive(amenityId);
            String state = updated.isActive() ? "kích hoạt" : "tạm ẩn";
            redirectAttributes.addFlashAttribute("successMessage",
                "Đã " + state + " tiện nghi '" + updated.getAmenityName() + "'.");
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return REDIRECT_SINGLE_PAGE;
    }

    @PostMapping("/admin/catalog/categories/save")
    public String saveServiceCategory(
        @Valid @ModelAttribute("categoryForm") ServiceCategoryFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (!bindingResult.hasErrors()) {
            try {
                ServiceCategoryAdminRowDTO saved = catalogService.saveServiceCategory(form);
                redirectAttributes.addFlashAttribute("successMessage",
                    "Đã lưu nhóm dịch vụ chung '" + saved.getCategoryName() + "'.");
                return REDIRECT_SINGLE_PAGE;
            } catch (DuplicateResourceException ex) {
                bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
            } catch (ResourceNotFoundException | IllegalArgumentException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        model.addAttribute("amenityForm", AmenityFormRequest.builder()
            .iconClass("bi-check2-circle")
            .isActive(true)
            .build());
        populateSinglePageModel(model);
        return SINGLE_PAGE_VIEW;
    }

    // ===================== Tabbed (/admin/catalogs & /admin/amenities) =====================

    @GetMapping({"/admin/catalogs", "/admin/amenities"})
    public String list(
        @RequestParam(value = "tab", defaultValue = "amenities") String tab,
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "active", required = false) Boolean active,
        Model model
    ) {
        boolean categoriesTab = "categories".equalsIgnoreCase(tab);
        String activeTab = categoriesTab ? "categories" : "amenities";

        var amenities = catalogService.listAmenities(categoriesTab ? null : keyword, categoriesTab ? null : active);
        var categories = catalogService.listCategories(categoriesTab ? keyword : null);

        model.addAttribute("amenities", amenities);
        model.addAttribute("categories", categories);
        model.addAttribute("amenityTotalCount",
            categoriesTab ? catalogService.listAmenities(null, null).size() : amenities.size());
        model.addAttribute("categoryTotalCount",
            categoriesTab ? categories.size() : catalogService.listCategories(null).size());
        model.addAttribute("activeTab", activeTab);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedActive", active);
        model.addAttribute("pageTitle", "Quản lý danh mục dùng chung");
        return "admin/amenity/list";
    }

    // ===================== Amenity =====================

    @GetMapping("/admin/catalogs/amenities/new")
    public String showCreateAmenity(Model model) {
        if (!model.containsAttribute("amenityForm")) {
            model.addAttribute("amenityForm", new AmenityFormRequest());
        }
        prepareAmenityForm(model, null);
        return AMENITY_FORM_VIEW;
    }

    @PostMapping("/admin/catalogs/amenities")
    public String createAmenity(
        @Valid @ModelAttribute("amenityForm") AmenityFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (!bindingResult.hasErrors()) {
            try {
                catalogService.createAmenity(form);
                redirectAttributes.addFlashAttribute("successMessage", "Đã thêm tiện nghi mới thành công.");
                return REDIRECT_AMENITIES;
            } catch (DuplicateResourceException ex) {
                bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
            } catch (IllegalArgumentException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        prepareAmenityForm(model, null);
        return AMENITY_FORM_VIEW;
    }

    @GetMapping("/admin/catalogs/amenities/{id}/edit")
    public String showEditAmenity(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            if (!model.containsAttribute("amenityForm")) {
                AmenityAdminRowDTO row = catalogService.getAmenityRow(id);
                model.addAttribute("amenityForm", mapper.toAmenityForm(row));
            }
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return REDIRECT_AMENITIES;
        }
        prepareAmenityForm(model, id);
        return AMENITY_FORM_VIEW;
    }

    @PostMapping("/admin/catalogs/amenities/{id}")
    public String updateAmenity(
        @PathVariable("id") Long id,
        @Valid @ModelAttribute("amenityForm") AmenityFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (!bindingResult.hasErrors()) {
            try {
                catalogService.updateAmenity(id, form);
                redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật tiện nghi thành công.");
                return REDIRECT_AMENITIES;
            } catch (DuplicateResourceException ex) {
                bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
            } catch (IllegalArgumentException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            } catch (ResourceNotFoundException ex) {
                redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
                return REDIRECT_AMENITIES;
            }
        }
        prepareAmenityForm(model, id);
        return AMENITY_FORM_VIEW;
    }

    @PostMapping("/admin/catalogs/amenities/{id}/toggle-active")
    public String toggleAmenity(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            catalogService.toggleAmenityActive(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái tiện nghi.");
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return REDIRECT_AMENITIES;
    }

    @PostMapping("/admin/catalogs/amenities/{id}/delete")
    public String deleteAmenity(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            catalogService.deleteAmenity(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa tiện nghi.");
        } catch (IllegalStateException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return REDIRECT_AMENITIES;
    }

    // ===================== ServiceCategory =====================

    @GetMapping("/admin/catalogs/categories/new")
    public String showCreateCategory(Model model) {
        if (!model.containsAttribute("categoryForm")) {
            model.addAttribute("categoryForm", new ServiceCategoryFormRequest());
        }
        prepareCategoryForm(model, null);
        return CATEGORY_FORM_VIEW;
    }

    @PostMapping("/admin/catalogs/categories")
    public String createCategory(
        @Valid @ModelAttribute("categoryForm") ServiceCategoryFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (!bindingResult.hasErrors()) {
            try {
                catalogService.createCategory(form);
                redirectAttributes.addFlashAttribute("successMessage", "Đã thêm nhóm dịch vụ mới thành công.");
                return REDIRECT_CATEGORIES;
            } catch (DuplicateResourceException ex) {
                bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
            } catch (IllegalArgumentException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        prepareCategoryForm(model, null);
        return CATEGORY_FORM_VIEW;
    }

    @GetMapping("/admin/catalogs/categories/{id}/edit")
    public String showEditCategory(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            if (!model.containsAttribute("categoryForm")) {
                ServiceCategoryAdminRowDTO row = catalogService.getCategoryRow(id);
                model.addAttribute("categoryForm", mapper.toCategoryForm(row));
            }
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return REDIRECT_CATEGORIES;
        }
        prepareCategoryForm(model, id);
        return CATEGORY_FORM_VIEW;
    }

    @PostMapping("/admin/catalogs/categories/{id}")
    public String updateCategory(
        @PathVariable("id") Long id,
        @Valid @ModelAttribute("categoryForm") ServiceCategoryFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (!bindingResult.hasErrors()) {
            try {
                catalogService.updateCategory(id, form);
                redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật nhóm dịch vụ thành công.");
                return REDIRECT_CATEGORIES;
            } catch (DuplicateResourceException ex) {
                bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
            } catch (IllegalArgumentException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            } catch (ResourceNotFoundException ex) {
                redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
                return REDIRECT_CATEGORIES;
            }
        }
        prepareCategoryForm(model, id);
        return CATEGORY_FORM_VIEW;
    }

    @PostMapping("/admin/catalogs/categories/{id}/delete")
    public String deleteCategory(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            catalogService.deleteCategory(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa nhóm dịch vụ.");
        } catch (IllegalStateException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return REDIRECT_CATEGORIES;
    }

    private void populateSinglePageModel(Model model) {
        model.addAttribute("amenities", catalogService.listAmenities(null, null));
        model.addAttribute("categories", catalogService.listCategories(null));
        model.addAttribute("pageTitle", "Quản lý danh mục dùng chung toàn chuỗi");
    }

    private void prepareAmenityForm(Model model, Long id) {
        model.addAttribute("amenityId", id);
        model.addAttribute("formAction",
            id == null ? "/admin/catalogs/amenities" : "/admin/catalogs/amenities/" + id);
        model.addAttribute("pageTitle", id == null ? "Thêm tiện nghi mới" : "Chỉnh sửa tiện nghi");
    }

    private void prepareCategoryForm(Model model, Long id) {
        model.addAttribute("categoryId", id);
        model.addAttribute("formAction",
            id == null ? "/admin/catalogs/categories" : "/admin/catalogs/categories/" + id);
        model.addAttribute("pageTitle", id == null ? "Thêm nhóm dịch vụ mới" : "Chỉnh sửa nhóm dịch vụ");
    }
}
