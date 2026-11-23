package com.hotel.chain.controller.web.manager;

import com.hotel.chain.dto.request.RoomFormRequest;
import com.hotel.chain.dto.request.RoomTypeFormRequest;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.RoomTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manager")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
@RequiredArgsConstructor
public class ManagerRoomController {

    private final RoomTypeService roomTypeService;

    // Helper giải quyết branchId an toàn
    private Long resolveBranchId(CustomUserDetails userDetails) {
        if (userDetails != null && userDetails.getBranchId() != null) {
            return userDetails.getBranchId();
        }
        return 1L; // Fallback cho ADMIN hoặc tài khoản dev thử nghiệm
    }

    @GetMapping({"", "/", "/dashboard"})
    public String managerDashboardRedirect() {
        return "redirect:/manager/rooms";
    }

    @GetMapping("/rooms")
    public String showRoomManagement(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {
        Long branchId = resolveBranchId(userDetails);

        model.addAttribute("roomTypes", roomTypeService.getRoomTypesByBranch(branchId));
        model.addAttribute("rooms", roomTypeService.getRoomsByBranch(branchId));
        model.addAttribute("amenities", roomTypeService.getAllAmenities());
        model.addAttribute("roomTypeForm", new RoomTypeFormRequest());
        model.addAttribute("roomForm", new RoomFormRequest());
        model.addAttribute("pageTitle", "Quản Lý Hạng Phòng & Phòng");

        return "manager/room-type/room-types";
    }

    @PostMapping("/room-types/save")
    public String saveRoomType(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute("roomTypeForm") RoomTypeFormRequest form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        Long branchId = resolveBranchId(userDetails);

        if (bindingResult.hasErrors()) {
            model.addAttribute("roomTypes", roomTypeService.getRoomTypesByBranch(branchId));
            model.addAttribute("rooms", roomTypeService.getRoomsByBranch(branchId));
            model.addAttribute("amenities", roomTypeService.getAllAmenities());
            model.addAttribute("roomForm", new RoomFormRequest());
            return "manager/room-type/room-types";
        }

        try {
            roomTypeService.saveRoomType(branchId, form);
            redirectAttributes.addFlashAttribute("successMessage", "Lưu thông tin loại phòng thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi: " + e.getMessage());
        }

        return "redirect:/manager/rooms";
    }

    @PostMapping("/rooms/save")
    public String createRoom(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute("roomForm") RoomFormRequest form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        Long branchId = resolveBranchId(userDetails);

        if (bindingResult.hasErrors()) {
            model.addAttribute("roomTypes", roomTypeService.getRoomTypesByBranch(branchId));
            model.addAttribute("rooms", roomTypeService.getRoomsByBranch(branchId));
            model.addAttribute("amenities", roomTypeService.getAllAmenities());
            model.addAttribute("roomTypeForm", new RoomTypeFormRequest());
            return "manager/room-type/room-types";
        }

        try {
            roomTypeService.createRoom(branchId, form);
            redirectAttributes.addFlashAttribute("successMessage", "Thêm mới phòng " + form.getRoomNumber() + " thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/manager/rooms";
    }

    @PostMapping("/rooms/{id}/status")
    public String updateRoomStatus(
            @PathVariable("id") Long roomId,
            @RequestParam("status") RoomStatus status,
            RedirectAttributes redirectAttributes) {
        try {
            roomTypeService.updateRoomStatus(roomId, status);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật trạng thái phòng thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/manager/rooms";
    }
}
