package com.hotel.chain.dto.response;

import lombok.*;

/**
 * Kết quả tải ảnh lên Cloudinary.
 * Chứa cả secure_url (đường dẫn ảnh) và public_id (dùng để quản lý/xóa ảnh sau này).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImageUploadResultDTO {
    private String secureUrl;
    private String publicId;
}
