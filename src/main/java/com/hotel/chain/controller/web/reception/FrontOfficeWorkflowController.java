package com.hotel.chain.controller.web.reception;

import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.exception.FrontOfficeOperationException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.FrontOfficeService;
import com.hotel.chain.service.FrontOfficeWorkflowService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/reception")
public class FrontOfficeWorkflowController {
    private final FrontOfficeWorkflowService workflow;
    private final FrontOfficeService frontOffice;

    public FrontOfficeWorkflowController(FrontOfficeWorkflowService workflow, FrontOfficeService frontOffice) {
        this.workflow = workflow;
        this.frontOffice = frontOffice;
    }

    @GetMapping("/check-in/{bookingId}")
    public String checkInForm(@AuthenticationPrincipal CustomUserDetails user,
                              @PathVariable Long bookingId, Model model, RedirectAttributes redirect) {
        shell(model, user, "check-in", "Thủ tục nhận phòng");
        try {
            model.addAttribute("checkIn", workflow.checkInView(user.getBranchId(), bookingId));
            return "reception/check-in";
        } catch (FrontOfficeOperationException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/reception/bookings";
        }
    }

    @PostMapping("/check-in/{bookingId}")
    public String checkIn(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long bookingId,
                          @RequestParam String identityCard, @RequestParam List<Long> detailIds,
                          @RequestParam List<Long> roomIds, RedirectAttributes redirect) {
        try {
            if (detailIds.size() != roomIds.size()) {
                throw new FrontOfficeOperationException("Vui lòng chọn phòng cho từng hạng phòng.");
            }
            Map<Long, Long> assignments = new HashMap<>();
            for (int i = 0; i < detailIds.size(); i++) assignments.put(detailIds.get(i), roomIds.get(i));
            workflow.checkIn(user.getBranchId(), bookingId, user.getAccountId(), identityCard, assignments);
            redirect.addFlashAttribute("success", "Đã nhận phòng cho đơn đặt phòng.");
            return "redirect:/reception/bookings";
        } catch (FrontOfficeOperationException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/reception/bookings";
        }
    }

    @GetMapping("/services/record")
    public String serviceRecord(@AuthenticationPrincipal CustomUserDetails user,
                                @RequestParam(required = false) Long detailId, Model model) {
        shell(model, user, "services", "Ghi nhận dịch vụ phòng");
        model.addAttribute("record", workflow.serviceRecordView(user.getBranchId(), detailId));
        return "reception/service-record";
    }

    @PostMapping("/services/record")
    public String recordService(@AuthenticationPrincipal CustomUserDetails user,
                                @RequestParam Long detailId, @RequestParam Long serviceId,
                                @RequestParam Integer quantity, RedirectAttributes redirect) {
        try {
            redirect.addFlashAttribute("success", workflow.recordService(
                user.getBranchId(), detailId, user.getAccountId(), serviceId, quantity));
        } catch (FrontOfficeOperationException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/reception/services/record?detailId=" + detailId;
    }

    @GetMapping("/check-out/{bookingId}")
    public String checkOutForm(@AuthenticationPrincipal CustomUserDetails user,
                               @PathVariable Long bookingId, Model model, RedirectAttributes redirect) {
        shell(model, user, "check-out", "Quyết toán trả phòng");
        try {
            model.addAttribute("bill", workflow.checkOutView(user.getBranchId(), bookingId));
            return "reception/check-out";
        } catch (FrontOfficeOperationException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/reception/bookings";
        }
    }

    @PostMapping("/check-out/{bookingId}")
    public String checkOut(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long bookingId,
                           @RequestParam PaymentMethod paymentMethod, RedirectAttributes redirect) {
        try {
            workflow.checkOut(user.getBranchId(), bookingId, user.getAccountId(), paymentMethod);
            return "redirect:/reception/invoices/" + bookingId + "/print?autoPrint=true";
        } catch (FrontOfficeOperationException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/reception/bookings";
        }
    }

    @GetMapping("/invoices/{bookingId}/print")
    public String printInvoice(@AuthenticationPrincipal CustomUserDetails user,
                               @PathVariable Long bookingId,
                               @RequestParam(defaultValue = "false") boolean autoPrint, Model model) {
        model.addAttribute("invoice", workflow.printView(user.getBranchId(), bookingId));
        model.addAttribute("autoPrint", autoPrint);
        return "reception/invoice-print";
    }

    private void shell(Model model, CustomUserDetails user, String activeMenu, String pageTitle) {
        if (user == null) throw new FrontOfficeOperationException("Phiên đăng nhập không hợp lệ.");
        if (user.getBranchId() == null) {
            throw new AccessDeniedException("Tài khoản hiện tại chưa được gán chi nhánh để thao tác tại bàn lễ tân.");
        }
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("activeMenu", activeMenu);
        model.addAttribute("staffName", user.getFullName());
        model.addAttribute("branchName", frontOffice.getBranchName(user.getBranchId()));
    }
}
