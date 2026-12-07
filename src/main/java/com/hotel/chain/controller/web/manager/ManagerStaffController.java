package com.hotel.chain.controller.web.manager;

import com.hotel.chain.dto.request.BranchStaffFormRequest;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.mapper.BranchStaffMapper;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.BranchStaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manager/staff")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
@RequiredArgsConstructor
public class ManagerStaffController {

    private static final String STAFF_PATH = "/manager/staff";
    private static final String REDIRECT_TO_LIST = "redirect:" + STAFF_PATH;

    private final BranchStaffService staffService;
    private final BranchStaffMapper mapper;

    @GetMapping
    public String list(@AuthenticationPrincipal CustomUserDetails actor, Model model) {
        model.addAttribute("branchName", staffService.getBranch(actor).getBranchName());
        model.addAttribute("staff", staffService.list(actor));
        model.addAttribute("pageTitle", "Nhân viên chi nhánh");
        return "manager/staff/list";
    }

    @GetMapping("/new")
    public String showCreateForm(@AuthenticationPrincipal CustomUserDetails actor, Model model) {
        model.addAttribute("staffForm", new BranchStaffFormRequest());
        return renderForm(actor, null, model);
    }

    @PostMapping
    public String create(
        @AuthenticationPrincipal CustomUserDetails actor,
        @Valid @ModelAttribute("staffForm") BranchStaffFormRequest form,
        BindingResult errors,
        Model model,
        RedirectAttributes redirect
    ) {
        if (form.getRole() != null) {
            staffService.requireStaffRole(form.getRole());
        }
        if (!errors.hasErrors()) {
            try {
                staffService.create(actor, form);
                redirect.addFlashAttribute("successMessage", "Đã tạo tài khoản nhân viên.");
                return REDIRECT_TO_LIST;
            } catch (DuplicateResourceException ex) {
                errors.rejectValue(ex.getField(), "duplicate", ex.getMessage());
            } catch (IllegalArgumentException ex) {
                errors.reject("staff.invalid", ex.getMessage());
            }
        }
        return renderForm(actor, null, model);
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(
        @AuthenticationPrincipal CustomUserDetails actor, @PathVariable Long id, Model model
    ) {
        model.addAttribute("staffForm", mapper.toFormRequest(staffService.getStaff(actor, id)));
        return renderForm(actor, id, model);
    }

    @PostMapping("/{id}/edit")
    public String update(
        @AuthenticationPrincipal CustomUserDetails actor,
        @PathVariable Long id,
        @Valid @ModelAttribute("staffForm") BranchStaffFormRequest form,
        BindingResult errors,
        Model model,
        RedirectAttributes redirect
    ) {
        if (form.getRole() != null) {
            staffService.requireStaffRole(form.getRole());
        }
        if (!errors.hasErrors()) {
            try {
                staffService.update(actor, id, form);
                redirect.addFlashAttribute("successMessage", "Đã cập nhật tài khoản nhân viên.");
                return REDIRECT_TO_LIST;
            } catch (DuplicateResourceException ex) {
                errors.rejectValue(ex.getField(), "duplicate", ex.getMessage());
            } catch (IllegalArgumentException ex) {
                errors.reject("staff.invalid", ex.getMessage());
            }
        }
        staffService.getStaff(actor, id);
        return renderForm(actor, id, model);
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(
        @AuthenticationPrincipal CustomUserDetails actor, @PathVariable Long id, RedirectAttributes redirect
    ) {
        staffService.toggleActive(actor, id);
        redirect.addFlashAttribute("successMessage", "Đã cập nhật trạng thái tài khoản.");
        return REDIRECT_TO_LIST;
    }

    private String renderForm(CustomUserDetails actor, Long id, Model model) {
        model.addAttribute("branchName", staffService.getBranch(actor).getBranchName());
        model.addAttribute("staffId", id);
        model.addAttribute("roles", BranchStaffFormRequest.STAFF_ROLES);
        model.addAttribute("pageTitle", id == null ? "Thêm nhân viên" : "Chỉnh sửa nhân viên");
        model.addAttribute("formAction", id == null ? STAFF_PATH : STAFF_PATH + "/" + id + "/edit");
        return "manager/staff/form";
    }
}
