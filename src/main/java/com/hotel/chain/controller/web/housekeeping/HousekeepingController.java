package com.hotel.chain.controller.web.housekeeping;

import com.hotel.chain.exception.FrontOfficeOperationException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.FrontOfficeService;
import com.hotel.chain.service.RoomGridService;
import com.hotel.chain.service.UserNotificationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/housekeeping")
public class HousekeepingController {
    private final RoomGridService grid;
    private final FrontOfficeService frontOffice;

    public HousekeepingController(RoomGridService grid, FrontOfficeService frontOffice) {
        this.grid = grid;
        this.frontOffice = frontOffice;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long branchId = user != null ? user.getBranchId() : null;
        if (branchId != null) {
            model.addAttribute("branchId", branchId);
            model.addAttribute("branchName", frontOffice.getBranchName(branchId));
            model.addAttribute("rooms", grid.roomsAwaitingCleaning(branchId));
        }
        return "housekeeping/dashboard";
    }

    @GetMapping("/rooms/data")
    public org.springframework.http.ResponseEntity<java.util.List<RoomGridService.CleaningRoom>> roomsData(
            @AuthenticationPrincipal CustomUserDetails user) {
        Long branchId = user != null ? user.getBranchId() : null;
        if (branchId == null) {
            return org.springframework.http.ResponseEntity.ok(java.util.List.of());
        }
        return org.springframework.http.ResponseEntity.ok(grid.roomsAwaitingCleaning(branchId));
    }

    @GetMapping("/notifications")
    public org.springframework.http.ResponseEntity<java.util.List<java.util.Map<String, Object>>> cleaningNotifications(
            @AuthenticationPrincipal CustomUserDetails user) {
        Long branchId = user != null ? user.getBranchId() : null;
        if (branchId == null) {
            return org.springframework.http.ResponseEntity.ok(java.util.List.of());
        }
        java.util.List<java.util.Map<String, Object>> alerts = grid.roomsAwaitingCleaning(branchId).stream()
            .map(room -> UserNotificationService.buildCleaningPayload(
                room.id(),
                room.number(),
                room.floor(),
                room.roomType(),
                room.cleaningStatus(),
                null
            ))
            .toList();
        return org.springframework.http.ResponseEntity.ok(alerts);
    }

    @PostMapping("/rooms/{roomId}/clean")
    public String markClean(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long roomId,
                            RedirectAttributes redirect) {
        Long branchId = user.getBranchId();
        if (branchId == null) {
            throw new AccessDeniedException("Tài khoản chưa được gán chi nhánh.");
        }
        try {
            grid.markClean(branchId, roomId);
            redirect.addFlashAttribute("cleaningCompleted", true);
        } catch (FrontOfficeOperationException ex) {
            redirect.addFlashAttribute("cleaningError", ex.getMessage());
        }
        return "redirect:/housekeeping/dashboard";
    }
}
