package com.hotel.chain.dto.response;

import lombok.*;

/**
 * Kết quả tải ảnh lên dịch vụ lưu trữ đám mây (UC30).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImageUploadResultDTO {
    private String imageUrl;
    private String cloudinaryPublicId;
    private String format;
    private long bytes;
}
