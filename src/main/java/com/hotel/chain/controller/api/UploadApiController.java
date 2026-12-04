package com.hotel.chain.controller.api;

import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.response.ImageUploadResultDTO;
import com.hotel.chain.storage.CloudinaryStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
@Tag(name = "8. Upload API", description = "Tải hình ảnh lên Cloudinary (UC30)")
public class UploadApiController {

    private final CloudinaryStorageService cloudinaryStorageService;

    /**
     * 8.1 POST /api/upload/image : Tải lên hình ảnh đơn lẻ
     */
    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'CUSTOMER')")
    @Operation(summary = "Tải lên hình ảnh đơn lẻ (UC30)")
    public ResponseEntity<ApiResponse<ImageUploadResultDTO>> uploadImage(
        @RequestParam("file") MultipartFile file,
        @RequestParam(value = "folder", required = false) String folder
    ) {
        ImageUploadResultDTO result = cloudinaryStorageService.uploadImage(file, folder);
        return ResponseEntity.ok(ApiResponse.ok("Upload ảnh thành công", result));
    }
}
