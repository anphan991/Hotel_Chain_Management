package com.hotel.chain.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class CloudinaryStorageService {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryStorageService.class);
    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    private final Cloudinary cloudinary;

    public CloudinaryStorageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    @Value("${app.cloudinary.cloud-name:}")
    private String cloudName;

    @Value("${app.cloudinary.api-key:}")
    private String apiKey;

    @Value("${app.cloudinary.api-secret:}")
    private String apiSecret;

    @Value("${app.cloudinary.folder:hotel-chain}")
    private String defaultFolder;

    @Value("${app.upload.local-dir:uploads}")
    private String localUploadDir;

    /**
     * Kiểm tra đã cấu hình đầy đủ thông tin kết nối Cloudinary hay chưa.
     */
    public boolean isConfigured() {
        return StringUtils.hasText(cloudName)
            && StringUtils.hasText(apiKey)
            && StringUtils.hasText(apiSecret);
    }

    /**
     * Upload ảnh lên Cloudinary (hoặc lưu cục bộ dự phòng khi môi trường dev chưa điền key Cloudinary).
     *
     * @param file File multipart từ form (JPG, PNG, WebP, tối đa 5MB)
     * @param subFolder Thư mục con (branches, rooms, avatars, reviews)
     * @return URL an toàn của ảnh
     */
    public String uploadImage(MultipartFile file, String subFolder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File tải lên không được rỗng!");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Dung lượng mỗi ảnh tối đa 5MB.");
        }

        String safeExt = resolveAllowedImageExtension(file);
        String cleanSubFolder = sanitizeSubFolder(subFolder);

        if (isConfigured()) {
            String folder = StringUtils.hasText(cleanSubFolder)
                ? defaultFolder + "/" + cleanSubFolder
                : defaultFolder;

            Map<?, ?> uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                "folder", folder,
                "resource_type", "image"
            ));

            String secureUrl = (String) uploadResult.get("secure_url");
            log.info("Upload ảnh thành công lên Cloudinary: {}", secureUrl);
            return secureUrl;
        }

        Path targetDir = StringUtils.hasText(cleanSubFolder)
            ? Paths.get(localUploadDir, cleanSubFolder)
            : Paths.get(localUploadDir);
        Files.createDirectories(targetDir);

        String storedFilename = UUID.randomUUID() + "." + safeExt;
        Path targetFile = targetDir.resolve(storedFilename);
        Files.write(targetFile, file.getBytes());

        String publicUrl = StringUtils.hasText(cleanSubFolder)
            ? "/uploads/" + cleanSubFolder + "/" + storedFilename
            : "/uploads/" + storedFilename;
        log.warn("Cloudinary chưa được cấu hình, đã lưu ảnh cục bộ dự phòng tại {}", publicUrl);
        return publicUrl;
    }

    private String resolveAllowedImageExtension(MultipartFile file) {
        String contentType = file.getContentType();
        String originalName = file.getOriginalFilename();
        String ext = "";
        if (StringUtils.hasText(originalName) && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf('.') + 1).trim().toLowerCase(Locale.ROOT);
        }

        boolean validMime = StringUtils.hasText(contentType)
            && ALLOWED_CONTENT_TYPES.contains(contentType.trim().toLowerCase(Locale.ROOT));
        boolean validExt = ALLOWED_EXTENSIONS.contains(ext);

        if (!validMime && !validExt) {
            throw new IllegalArgumentException("Chỉ hỗ trợ tải lên ảnh định dạng JPG, PNG hoặc WebP.");
        }

        if (validExt) {
            return ext;
        }
        if ("image/png".equalsIgnoreCase(contentType)) {
            return "png";
        }
        if ("image/webp".equalsIgnoreCase(contentType)) {
            return "webp";
        }
        return "jpg";
    }

    private String sanitizeSubFolder(String subFolder) {
        if (!StringUtils.hasText(subFolder)) {
            return "";
        }
        return subFolder.trim().replaceAll("[^a-zA-Z0-9_-]", "");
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
