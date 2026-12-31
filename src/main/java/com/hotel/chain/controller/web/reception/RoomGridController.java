package com.hotel.chain.controller.web.reception;

import com.hotel.chain.exception.FrontOfficeOperationException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.FrontOfficeService;
import com.hotel.chain.service.RoomGridService;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/reception/room-grid")
public class RoomGridController {
    private final RoomGridService grid;
    private final FrontOfficeService frontOffice;

    public RoomGridController(RoomGridService grid, FrontOfficeService frontOffice) {
        this.grid = grid;
        this.frontOffice = frontOffice;
    }

    @GetMapping
    public String page(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        if (user == null || user.getBranchId() == null) {
            throw new AccessDeniedException("Tài khoản hiện tại chưa được gán chi nhánh để xem sơ đồ phòng.");
        }
        model.addAttribute("pageTitle", "Sơ đồ phòng");
        model.addAttribute("activeMenu", "room-grid");
        model.addAttribute("staffName", user.getFullName());
        model.addAttribute("branchName", frontOffice.getBranchName(user.getBranchId()));
        model.addAttribute("branchId", user.getBranchId());
        model.addAttribute("floors", grid.roomsByFloor(user.getBranchId()));
        return "reception/room-grid";
    }

    @GetMapping("/data")
    public ResponseEntity<?> data(@AuthenticationPrincipal CustomUserDetails user) {
        if (user == null || user.getBranchId() == null) {
            throw new AccessDeniedException("Tài khoản hiện tại chưa được gán chi nhánh.");
        }
        return ResponseEntity.ok(grid.roomsByFloor(user.getBranchId()));
    }

    @PostMapping("/{roomId}/clean")
    public String markClean(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long roomId,
                            RedirectAttributes redirect) {
        try {
            grid.markClean(user.getBranchId(), roomId);
            redirect.addFlashAttribute("success", "Đã hoàn tất dọn phòng.");
        } catch (FrontOfficeOperationException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/reception/room-grid";
    }

    @PostMapping("/{roomId}/dirty")
    public String markDirty(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long roomId,
                            RedirectAttributes redirect) {
        try {
            grid.markDirty(user.getBranchId(), roomId);
            redirect.addFlashAttribute("success", "Đã báo phòng cần dọn tới bộ phận Buồng phòng.");
        } catch (FrontOfficeOperationException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/reception/room-grid";
    }
}
