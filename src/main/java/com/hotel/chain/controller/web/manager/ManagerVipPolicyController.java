package com.hotel.chain.controller.web.manager;

import com.hotel.chain.dto.request.MembershipPolicyFormRequest;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.MembershipService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/manager/vip-policy")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
public class ManagerVipPolicyController {

    private final MembershipService membershipService;
    private final HotelBranchRepository branchRepository;

    public ManagerVipPolicyController(
        MembershipService membershipService,
        HotelBranchRepository branchRepository
    ) {
        this.membershipService = membershipService;
        this.branchRepository = branchRepository;
    }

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
    public String showBranchPolicyPage(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        Model model
    ) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        List<HotelBranch> allBranches = branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc();
        String branchName = allBranches.stream()
            .filter(b -> b.getId().equals(branchId))
            .map(HotelBranch::getBranchName)
            .findFirst()
            .orElse("Chi nhánh #" + branchId);

        boolean canSwitchBranch = userDetails == null || userDetails.getBranchId() == null;

        model.addAttribute("branchId", branchId);
        model.addAttribute("branchName", branchName);
        model.addAttribute("canSwitchBranch", canSwitchBranch);
        model.addAttribute("allBranches", allBranches);
        model.addAttribute("policies", membershipService.getEffectivePoliciesForBranch(branchId));
        model.addAttribute("chainPolicies", membershipService.getChainPolicies());
        model.addAttribute("pageTitle", "Tùy chỉnh ưu đãi thành viên chi nhánh");
        return "manager/vip-policy";
    }

    @PostMapping("/save")
    public String saveBranchOverride(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        @Valid @ModelAttribute MembershipPolicyFormRequest form,
        BindingResult bindingResult,
        RedirectAttributes redirectAttributes
    ) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        if (bindingResult.hasErrors()) {
            String msg = bindingResult.getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getDefaultMessage())
                .orElse("Dữ liệu cấu hình không hợp lệ.");
            redirectAttributes.addFlashAttribute("errorMessage", msg);
            return "redirect:/manager/vip-policy?branchId=" + branchId;
        }
        membershipService.saveBranchOverride(branchId, form);
        redirectAttributes.addFlashAttribute("successMessage",
            "Đã lưu chính sách riêng của chi nhánh cho hạng " + form.getVipRank().name() + ".");
        return "redirect:/manager/vip-policy?branchId=" + branchId;
    }

    @PostMapping("/reset/{rank}")
    public String resetBranchOverride(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        @PathVariable("rank") VipRank rank,
        RedirectAttributes redirectAttributes
    ) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        membershipService.resetBranchOverride(branchId, rank);
        redirectAttributes.addFlashAttribute("successMessage",
            "Đã khôi phục hạng " + rank.name() + " về kế thừa mặc định toàn chuỗi.");
        return "redirect:/manager/vip-policy?branchId=" + branchId;
    }
}
