package com.hotel.chain.controller.web.admin;

import com.hotel.chain.dto.request.BranchFormRequest;
import com.hotel.chain.dto.response.BranchAdminRowDTO;
import com.hotel.chain.dto.response.ImageUploadResultDTO;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.FileTooLargeException;
import com.hotel.chain.exception.ImageStorageException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.exception.UnsupportedImageFormatException;
import com.hotel.chain.service.BranchAdminService;
import com.hotel.chain.storage.CloudinaryStorageService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * UC24 - Quản lý chi nhánh khách sạn toàn chuỗi.
 * Include UC30 - Tải lên ảnh đại diện chi nhánh qua Cloud Storage.
 */
@Controller
@RequestMapping("/admin/branches")
@PreAuthorize("hasRole('ADMIN')")
public class AdminBranchController {

    private final BranchAdminService branchAdminService;
    private final CloudinaryStorageService storageService;

    public AdminBranchController(
        BranchAdminService branchAdminService,
        CloudinaryStorageService storageService
    ) {
        this.branchAdminService = branchAdminService;
        this.storageService = storageService;
    }

    @GetMapping
    public String listBranches(
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "active", required = false) Boolean active,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "10") int size,
        Model model
    ) {
        Page<BranchAdminRowDTO> branches = branchAdminService.searchBranches(
            keyword, active, PageRequest.of(Math.max(page, 0), Math.max(size, 1)));

        model.addAttribute("branches", branches);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedActive", active);
        model.addAttribute("pageTitle", "Quản lý chi nhánh");
        return "admin/branch/list";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        if (!model.containsAttribute("branchForm")) {
            model.addAttribute("branchForm", new BranchFormRequest());
        }
        prepareFormModel(model, null);
        model.addAttribute("pageTitle", "Mở chi nhánh mới");
        return "admin/branch/form";
    }

    @PostMapping
    public String createBranch(
        @Valid @ModelAttribute("branchForm") BranchFormRequest form,
        BindingResult bindingResult,
        @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            prepareFormModel(model, null);
            model.addAttribute("pageTitle", "Mở chi nhánh mới");
            return "admin/branch/form";
        }
        try {
            uploadBranchImage(form, imageFile);
            branchAdminService.createBranch(form);
            redirectAttributes.addFlashAttribute("successMessage",
                "Đã mở mới chi nhánh " + form.getBranchName() + " thành công.");
            return "redirect:/admin/branches";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
        } catch (FileTooLargeException | UnsupportedImageFormatException | ImageStorageException
                 | IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
        }
        prepareFormModel(model, null);
        model.addAttribute("pageTitle", "Mở chi nhánh mới");
        return "admin/branch/form";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable("id") Long branchId, Model model) {
        if (!model.containsAttribute("branchForm")) {
            BranchAdminRowDTO row = branchAdminService.getBranchRow(branchId);
            model.addAttribute("branchForm", BranchFormRequest.builder()
                .branchCode(row.getBranchCode())
                .branchName(row.getBranchName())
                .address(row.getAddress())
                .city(row.getCity())
                .phone(row.getPhone())
                .email(row.getEmail())
                .starRating(row.getStarRating())
                .description(row.getDescription())
                .imageUrl(row.getImageUrl())
                .isActive(row.isActive())
                .build());
        }
        prepareFormModel(model, branchId);
        model.addAttribute("pageTitle", "Chỉnh sửa chi nhánh");
        return "admin/branch/form";
    }

    @PostMapping("/{id}")
    public String updateBranch(
        @PathVariable("id") Long branchId,
        @Valid @ModelAttribute("branchForm") BranchFormRequest form,
        BindingResult bindingResult,
        @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            prepareFormModel(model, branchId);
            model.addAttribute("pageTitle", "Chỉnh sửa chi nhánh");
            return "admin/branch/form";
        }
        try {
            uploadBranchImage(form, imageFile);
            branchAdminService.updateBranch(branchId, form);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật thông tin chi nhánh thành công.");
            return "redirect:/admin/branches";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
        } catch (FileTooLargeException | UnsupportedImageFormatException | ImageStorageException
                 | IllegalArgumentException | ResourceNotFoundException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
        }
        prepareFormModel(model, branchId);
        model.addAttribute("pageTitle", "Chỉnh sửa chi nhánh");
        return "admin/branch/form";
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(
        @PathVariable("id") Long branchId,
        RedirectAttributes redirectAttributes
    ) {
        try {
            branchAdminService.toggleActive(branchId);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái hoạt động của chi nhánh.");
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/branches";
    }

    private void uploadBranchImage(BranchFormRequest form, MultipartFile imageFile) {
        if (imageFile == null || imageFile.isEmpty()) {
            return;
        }
        ImageUploadResultDTO result = storageService.uploadImage(imageFile, "branches");
        form.setImageUrl(result.getImageUrl());
    }

    private void prepareFormModel(Model model, Long branchId) {
        model.addAttribute("branchId", branchId);
        model.addAttribute("formAction",
            branchId == null ? "/admin/branches" : "/admin/branches/" + branchId);
    }
}
