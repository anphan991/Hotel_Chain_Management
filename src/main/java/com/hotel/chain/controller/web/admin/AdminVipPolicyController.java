package com.hotel.chain.controller.web.admin;

import com.hotel.chain.dto.request.MembershipPolicyFormRequest;
import com.hotel.chain.service.MembershipService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/vip-policy")
@PreAuthorize("hasRole('ADMIN')")
public class AdminVipPolicyController {

    private final MembershipService membershipService;

    public AdminVipPolicyController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping
    public String showChainPolicyPage(Model model) {
        model.addAttribute("policies", membershipService.getChainPolicies());
        model.addAttribute("pageTitle", "Cấu hình chính sách thành viên VIP toàn chuỗi");
        return "admin/vip-policy";
    }

    @PostMapping("/save")
    public String saveChainPolicy(
        @Valid @ModelAttribute MembershipPolicyFormRequest form,
        BindingResult bindingResult,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            String msg = bindingResult.getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getDefaultMessage())
                .orElse("Dữ liệu cấu hình không hợp lệ.");
            redirectAttributes.addFlashAttribute("errorMessage", msg);
            return "redirect:/admin/vip-policy";
        }
        membershipService.saveChainPolicy(form);
        redirectAttributes.addFlashAttribute("successMessage",
            "Đã cập nhật chính sách toàn chuỗi cho hạng " + form.getVipRank().name() + ".");
        return "redirect:/admin/vip-policy";
    }
}
