package com.hotel.chain.controller.web.manager;

import com.hotel.chain.dto.request.RoomFormRequest;
import com.hotel.chain.dto.request.RoomTypeFormRequest;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.exception.FrontOfficeOperationException;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.RoomGridService;
import com.hotel.chain.service.RoomTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/manager")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
@RequiredArgsConstructor
public class ManagerRoomController {

    private final RoomTypeService roomTypeService;
    private final RoomGridService roomGridService;
    private final HotelBranchRepository branchRepository;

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

    private void populateBranchMeta(CustomUserDetails userDetails, Long branchId, Model model) {
        List<HotelBranch> allBranches = branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc();
        boolean canSwitchBranch = userDetails == null || userDetails.getBranchId() == null;
        String branchName = allBranches.stream()
            .filter(b -> b.getId().equals(branchId))
            .map(HotelBranch::getBranchName)
            .findFirst()
            .orElse("Chi nhánh #" + branchId);
        model.addAttribute("branchId", branchId);
        model.addAttribute("branchName", branchName);
        model.addAttribute("canSwitchBranch", canSwitchBranch);
        model.addAttribute("allBranches", allBranches);
    }

    private String redirectWithBranch(CustomUserDetails userDetails, Long branchId, Long requestedBranchId, String querySuffix) {
        boolean appendBranch = userDetails != null && userDetails.getBranchId() == null && requestedBranchId != null;
        if (!appendBranch && (querySuffix == null || querySuffix.isEmpty())) {
            return "redirect:/manager/rooms";
        }
        StringBuilder sb = new StringBuilder("redirect:/manager/rooms?");
        if (appendBranch) {
            sb.append("branchId=").append(branchId);
            if (querySuffix != null && !querySuffix.isEmpty()) {
                sb.append("&").append(querySuffix);
            }
        } else {
            sb.append(querySuffix);
        }
        return sb.toString();
    }

    @GetMapping({"", "/", "/dashboard"})
    public String managerDashboardRedirect() {
        return "redirect:/manager/rooms";
    }

    @GetMapping("/rooms")
    public String showRoomManagement(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(value = "branchId", required = false) Long requestedBranchId,
            Model model) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        var roomTypes = roomTypeService.getRoomTypesByBranch(branchId);

        populateBranchMeta(userDetails, branchId, model);
        model.addAttribute("roomTypes", roomTypes);
        model.addAttribute("roomImagesMap", roomTypeService.getRoomImagesByRoomTypeIds(
            roomTypes.stream().map(com.hotel.chain.entity.RoomType::getId).toList()));
        model.addAttribute("rooms", roomTypeService.getRoomsByBranch(branchId));
        model.addAttribute("amenities", roomTypeService.getAllAmenities());
        model.addAttribute("roomTypeForm", new RoomTypeFormRequest());
        model.addAttribute("roomForm", new RoomFormRequest());
        model.addAttribute("pageTitle", "Quản lý hạng phòng và phòng");

        return "manager/room-type/room-types";
    }

    @PostMapping("/room-types/{id}/images")
    public String uploadRoomTypeImage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(value = "branchId", required = false) Long requestedBranchId,
            @PathVariable("id") Long roomTypeId,
            @RequestParam("imageFile") MultipartFile imageFile,
            @RequestParam(value = "caption", required = false) String caption,
            @RequestParam(value = "isPrimary", defaultValue = "false") boolean isPrimary,
            RedirectAttributes redirectAttributes) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        try {
            roomTypeService.uploadRoomTypeImage(branchId, roomTypeId, imageFile, caption, isPrimary);
            redirectAttributes.addFlashAttribute("successMessage", "Tải ảnh hạng phòng thành công.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return redirectWithBranch(userDetails, branchId, requestedBranchId, "");
    }

    @PostMapping("/room-types/{roomTypeId}/images/{imageId}/primary")
    public String setPrimaryRoomTypeImage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(value = "branchId", required = false) Long requestedBranchId,
            @PathVariable("roomTypeId") Long roomTypeId,
            @PathVariable("imageId") Long imageId,
            RedirectAttributes redirectAttributes) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        try {
            roomTypeService.setPrimaryRoomTypeImage(branchId, roomTypeId, imageId);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật ảnh đại diện cho hạng phòng.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return redirectWithBranch(userDetails, branchId, requestedBranchId, "");
    }

    @PostMapping("/room-types/{roomTypeId}/images/{imageId}/delete")
    public String deleteRoomTypeImage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(value = "branchId", required = false) Long requestedBranchId,
            @PathVariable("roomTypeId") Long roomTypeId,
            @PathVariable("imageId") Long imageId,
            RedirectAttributes redirectAttributes) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        try {
            roomTypeService.deleteRoomTypeImage(branchId, roomTypeId, imageId);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa ảnh hạng phòng.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return redirectWithBranch(userDetails, branchId, requestedBranchId, "");
    }

    @PostMapping("/room-types/{id}/toggle")
    public String toggleRoomTypeStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(value = "branchId", required = false) Long requestedBranchId,
            @PathVariable("id") Long roomTypeId,
            RedirectAttributes redirectAttributes) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        try {
            roomTypeService.toggleRoomTypeStatus(branchId, roomTypeId);
            redirectAttributes.addFlashAttribute("successMessage", "Đã thay đổi trạng thái hạng phòng.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return redirectWithBranch(userDetails, branchId, requestedBranchId, "");
    }

    @PostMapping("/room-types/save")
    public String saveRoomType(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(value = "branchId", required = false) Long requestedBranchId,
            @Valid @ModelAttribute("roomTypeForm") RoomTypeFormRequest form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);

        if (bindingResult.hasErrors()) {
            var roomTypes = roomTypeService.getRoomTypesByBranch(branchId);
            populateBranchMeta(userDetails, branchId, model);
            model.addAttribute("roomTypes", roomTypes);
            model.addAttribute("roomImagesMap", roomTypeService.getRoomImagesByRoomTypeIds(
                roomTypes.stream().map(com.hotel.chain.entity.RoomType::getId).toList()));
            model.addAttribute("rooms", roomTypeService.getRoomsByBranch(branchId));
            model.addAttribute("amenities", roomTypeService.getAllAmenities());
            model.addAttribute("roomForm", new RoomFormRequest());
            return "manager/room-type/room-types";
        }

        try {
            roomTypeService.saveRoomType(branchId, form);
            redirectAttributes.addFlashAttribute("successMessage", "Lưu thông tin loại phòng thành công.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi: " + e.getMessage());
        }

        return redirectWithBranch(userDetails, branchId, requestedBranchId, "");
    }

    @PostMapping("/rooms/save")
    public String createRoom(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(value = "branchId", required = false) Long requestedBranchId,
            @Valid @ModelAttribute("roomForm") RoomFormRequest form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);

        if (bindingResult.hasErrors()) {
            var roomTypes = roomTypeService.getRoomTypesByBranch(branchId);
            populateBranchMeta(userDetails, branchId, model);
            model.addAttribute("roomTypes", roomTypes);
            model.addAttribute("roomImagesMap", roomTypeService.getRoomImagesByRoomTypeIds(
                roomTypes.stream().map(com.hotel.chain.entity.RoomType::getId).toList()));
            model.addAttribute("rooms", roomTypeService.getRoomsByBranch(branchId));
            model.addAttribute("amenities", roomTypeService.getAllAmenities());
            model.addAttribute("roomTypeForm", new RoomTypeFormRequest());
            return "manager/room-type/room-types";
        }

        try {
            roomTypeService.createRoom(branchId, form);
            redirectAttributes.addFlashAttribute("successMessage", "Thêm mới phòng " + form.getRoomNumber() + " thành công.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return redirectWithBranch(userDetails, branchId, requestedBranchId, "tab=rooms");
    }

    @PostMapping("/rooms/{id}/status")
    public String updateRoomStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(value = "branchId", required = false) Long requestedBranchId,
            @PathVariable("id") Long roomId,
            @RequestParam("status") RoomStatus status,
            RedirectAttributes redirectAttributes) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        try {
            roomTypeService.updateRoomStatus(branchId, roomId, status);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật trạng thái phòng thành công.");
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return redirectWithBranch(userDetails, branchId, requestedBranchId, "tab=rooms");
    }

    @PostMapping("/rooms/{id}/dirty")
    public String markRoomDirty(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(value = "branchId", required = false) Long requestedBranchId,
            @PathVariable("id") Long roomId,
            RedirectAttributes redirectAttributes) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        try {
            roomGridService.markDirty(branchId, roomId);
            redirectAttributes.addFlashAttribute("successMessage", "Đã báo phòng cần dọn tới bộ phận buồng phòng.");
        } catch (FrontOfficeOperationException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return redirectWithBranch(userDetails, branchId, requestedBranchId, "tab=rooms");
    }
}
