package com.hotel.chain.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.hotel.chain.dto.response.ImageUploadResultDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
public class CloudinaryStorageService {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryStorageService.class);

    private final Cloudinary cloudinary;

    public CloudinaryStorageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    @Value("${app.cloudinary.folder:hotel-chain}")
    private String defaultFolder;

    /**
     * Upload ảnh lên Cloudinary
     * @param file File multipart từ form
     * @param subFolder Thư mục con (branches, rooms, avatars)
     * @return Kết quả upload chứa secure_url và public_id
     */
    public ImageUploadResultDTO uploadImage(MultipartFile file, String subFolder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File tải lên không được rỗng!");
        }

        String folder = (subFolder != null && !subFolder.isBlank())
                ? defaultFolder + "/" + subFolder
                : defaultFolder;

        Map<?, ?> uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                "folder", folder,
                "resource_type", "image"
        ));

        String secureUrl = (String) uploadResult.get("secure_url");
        String publicId = (String) uploadResult.get("public_id");
        log.info("Upload ảnh thành công lên Cloudinary: {} (publicId={})", secureUrl, publicId);
        return ImageUploadResultDTO.builder()
                .secureUrl(secureUrl)
                .publicId(publicId)
                .build();
    }

    /**
     * Xóa ảnh trên Cloudinary theo public_id
     */
    public boolean deleteImage(String publicId) {
        try {
            Map<?, ?> result = cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            return "ok".equals(result.get("result"));
        } catch (IOException e) {
            log.error("Lỗi khi xóa ảnh trên Cloudinary (publicId={}): {}", publicId, e.getMessage());
            return false;
        }
    }
}
