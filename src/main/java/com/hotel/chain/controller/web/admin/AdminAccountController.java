package com.hotel.chain.controller.web.admin;

import com.hotel.chain.dto.request.AccountFormRequest;
import com.hotel.chain.dto.request.AdminIssueTemporaryPasswordRequest;
import com.hotel.chain.dto.response.AccountAdminRowDTO;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.AccountAdminService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAccountController {

    private final AccountAdminService accountAdminService;
    private final HotelBranchRepository branchRepository;

    public AdminAccountController(
        AccountAdminService accountAdminService,
        HotelBranchRepository branchRepository
    ) {
        this.accountAdminService = accountAdminService;
        this.branchRepository = branchRepository;
    }

    @GetMapping
    public String listAccounts(
        @RequestParam(value = "role", required = false) Role role,
        @RequestParam(value = "branchId", required = false) Long branchId,
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "10") int size,
        Model model
    ) {
        Page<AccountAdminRowDTO> accounts = accountAdminService.searchAccounts(
            role, branchId, keyword, PageRequest.of(Math.max(page, 0), Math.max(size, 1)));

        model.addAttribute("accounts", accounts);
        model.addAttribute("roles", Role.values());
        model.addAttribute("branches", branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc());
        model.addAttribute("selectedRole", role);
        model.addAttribute("selectedBranchId", branchId);
        model.addAttribute("keyword", keyword);
        model.addAttribute("pageTitle", "Quản lý tài khoản & Phân quyền");
        return "admin/user/list";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        if (!model.containsAttribute("accountForm")) {
            model.addAttribute("accountForm", new AccountFormRequest());
        }
        prepareFormModel(model, null);
        model.addAttribute("pageTitle", "Tạo tài khoản người dùng");
        return "admin/user/form";
    }

    @PostMapping
    public String createAccount(
        @Valid @ModelAttribute("accountForm") AccountFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            prepareFormModel(model, null);
            model.addAttribute("pageTitle", "Tạo tài khoản người dùng");
            return "admin/user/form";
        }
        try {
            accountAdminService.createAccount(form);
            redirectAttributes.addFlashAttribute("successMessage",
                "Đã tạo tài khoản " + form.getUsername()
                    + ". Hệ thống đã gửi email chứa liên kết đổi mật khẩu tới người dùng.");
            return "redirect:/admin/accounts";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
        } catch (IllegalArgumentException | ResourceNotFoundException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
        }
        prepareFormModel(model, null);
        model.addAttribute("pageTitle", "Tạo tài khoản người dùng");
        return "admin/user/form";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable("id") Long accountId, Model model) {
        if (!model.containsAttribute("accountForm")) {
            AccountAdminRowDTO row = accountAdminService.getAccountRow(accountId);
            model.addAttribute("accountForm", AccountFormRequest.builder()
                .username(row.getUsername())
                .fullName(row.getFullName())
                .email(row.getEmail())
                .phone(row.getPhone())
                .role(row.getRole())
                .branchId(row.getBranchId())
                .isActive(row.isActive())
                .build());
        }
        prepareFormModel(model, accountId);
        model.addAttribute("pageTitle", "Chỉnh sửa tài khoản");
        return "admin/user/form";
    }

    @PostMapping("/{id}")
    public String updateAccount(
        @PathVariable("id") Long accountId,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @ModelAttribute("accountForm") AccountFormRequest form,
        BindingResult bindingResult,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            prepareFormModel(model, accountId);
            model.addAttribute("pageTitle", "Chỉnh sửa tài khoản");
            return "admin/user/form";
        }
        try {
            accountAdminService.updateAccount(
                accountId, form, userDetails != null ? userDetails.getAccountId() : null);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật tài khoản thành công.");
            return "redirect:/admin/accounts";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue(ex.getField(), "duplicate", ex.getMessage());
        } catch (IllegalStateException | IllegalArgumentException | ResourceNotFoundException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
        }
        prepareFormModel(model, accountId);
        model.addAttribute("pageTitle", "Chỉnh sửa tài khoản");
        return "admin/user/form";
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(
        @PathVariable("id") Long accountId,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        RedirectAttributes redirectAttributes
    ) {
        try {
            accountAdminService.toggleActive(
                accountId, userDetails != null ? userDetails.getAccountId() : null);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái tài khoản.");
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{id}/reset-password")
    public String issueTemporaryPassword(
        @PathVariable("id") Long accountId,
        @Valid @ModelAttribute AdminIssueTemporaryPasswordRequest request,
        BindingResult bindingResult,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            String msg = bindingResult.getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getDefaultMessage())
                .orElse("Mật khẩu tạm không hợp lệ.");
            redirectAttributes.addFlashAttribute("errorMessage", msg);
            return "redirect:/admin/accounts";
        }
        try {
            accountAdminService.issueTemporaryPassword(accountId, request.getTemporaryPassword());
            redirectAttributes.addFlashAttribute("successMessage",
                "Đã cấp mật khẩu tạm và gửi email liên kết đổi mật khẩu cho tài khoản.");
        } catch (IllegalStateException | IllegalArgumentException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    private void prepareFormModel(Model model, Long accountId) {
        model.addAttribute("branches", branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc());
        model.addAttribute("roles", Role.values());
        model.addAttribute("accountId", accountId);
        model.addAttribute("formAction",
            accountId == null ? "/admin/accounts" : "/admin/accounts/" + accountId);
    }
}
