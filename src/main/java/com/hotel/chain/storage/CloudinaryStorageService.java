package com.hotel.chain.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.hotel.chain.dto.response.ImageUploadResultDTO;
import com.hotel.chain.exception.FileTooLargeException;
import com.hotel.chain.exception.ImageStorageException;
import com.hotel.chain.exception.UnsupportedImageFormatException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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
import java.util.regex.Pattern;

/**
 * Dịch vụ dùng chung để tải / xóa ảnh trên Cloudinary (UC30).
 * Được các Use Case nghiệp vụ gọi qua quan hệ «include».
 */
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
    private static final Pattern SAFE_FOLDER = Pattern.compile("^[A-Za-z0-9_-]{1,40}$");

    private final Cloudinary cloudinary;
    private final String defaultFolder;

    @Value("${app.cloudinary.cloud-name:}")
    private String cloudName = "";

    @Value("${app.cloudinary.api-key:}")
    private String apiKey = "";

    @Value("${app.cloudinary.api-secret:}")
    private String apiSecret = "";

    @Value("${app.upload.local-dir:uploads}")
    private String localUploadDir = "uploads";

    @Autowired
    public CloudinaryStorageService(
        Cloudinary cloudinary,
        @Value("${app.cloudinary.folder:hotel-chain}") String defaultFolder
    ) {
        this.cloudinary = cloudinary;
        this.defaultFolder = StringUtils.hasText(defaultFolder) ? defaultFolder.trim() : "hotel-chain";
    }

    public CloudinaryStorageService(Cloudinary cloudinary) {
        this(cloudinary, "hotel-chain");
    }

    /**
     * Kiểm tra đã cấu hình đầy đủ thông tin kết nối Cloudinary hay chưa.
     */
    public boolean isConfigured() {
        return StringUtils.hasText(cloudName)
            && StringUtils.hasText(apiKey)
            && StringUtils.hasText(apiSecret);
    }

    /**
     * Kiểm tra và tải ảnh lên Cloudinary (hoặc lưu cục bộ dự phòng khi môi trường dev/test chưa điền key).
     *
     * @param file      tệp multipart từ request (JPG, PNG, WebP, tối đa 5MB)
     * @param subFolder thư mục con trên Cloudinary (rooms, avatars, reviews, branches)
     * @return thông tin ảnh đã tải lên (URL CDN hoặc URL cục bộ, public_id, định dạng, dung lượng)
     */
    public ImageUploadResultDTO uploadImage(MultipartFile file, String subFolder) {
        validateImage(file);

        String normalizedSubFolder = normalizeSubFolder(subFolder);
        String folder = StringUtils.hasText(normalizedSubFolder)
            ? defaultFolder + "/" + normalizedSubFolder
            : defaultFolder;

        if (isConfigured()) {
            Map<?, ?> uploadResult;
            try {
                uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", folder,
                    "resource_type", "image",
                    "quality", "auto",
                    "fetch_format", "auto",
                    "overwrite", false
                ));
            } catch (IOException ex) {
                log.error("Lỗi đọc tệp ảnh tải lên: {}", ex.getMessage(), ex);
                throw new ImageStorageException("Không thể đọc tệp ảnh tải lên. Vui lòng thử lại.", ex);
            } catch (RuntimeException ex) {
                log.error("Lỗi kết nối Cloudinary khi tải ảnh: {}", ex.getMessage(), ex);
                throw new ImageStorageException("Tải ảnh thất bại do dịch vụ lưu trữ đám mây gặp sự cố.", ex);
            }

            String secureUrl = stringValue(uploadResult.get("secure_url"));
            if (!StringUtils.hasText(secureUrl)) {
                log.error("Cloudinary không trả về secure_url cho tệp {}", file.getOriginalFilename());
                throw new ImageStorageException("Tải ảnh thất bại: dịch vụ lưu trữ không trả về đường dẫn ảnh.");
            }

            ImageUploadResultDTO result = ImageUploadResultDTO.builder()
                .imageUrl(secureUrl)
                .cloudinaryPublicId(stringValue(uploadResult.get("public_id")))
                .format(stringValue(uploadResult.get("format")))
                .bytes(longValue(uploadResult.get("bytes"), file.getSize()))
                .build();
            log.info("Upload ảnh thành công lên Cloudinary: {}", result.getImageUrl());
            return result;
        }

        return saveLocalFallback(file, normalizedSubFolder);
    }

    private ImageUploadResultDTO saveLocalFallback(MultipartFile file, String normalizedSubFolder) {
        String safeExt = resolveSafeExtension(file);
        Path targetDir = StringUtils.hasText(normalizedSubFolder)
            ? Paths.get(localUploadDir, normalizedSubFolder)
            : Paths.get(localUploadDir);
        String storedFilename = UUID.randomUUID() + "." + safeExt;
        Path targetFile = targetDir.resolve(storedFilename);
        try {
            Files.createDirectories(targetDir);
            Files.write(targetFile, file.getBytes());
        } catch (IOException ex) {
            log.error("Lỗi lưu ảnh cục bộ dự phòng tại {}: {}", targetFile, ex.getMessage(), ex);
            throw new ImageStorageException("Không thể lưu tệp ảnh tải lên. Vui lòng thử lại.", ex);
        }

        String publicUrl = StringUtils.hasText(normalizedSubFolder)
            ? "/uploads/" + normalizedSubFolder + "/" + storedFilename
            : "/uploads/" + storedFilename;
        log.warn("Cloudinary chưa được cấu hình, đã lưu ảnh cục bộ dự phòng tại {}", publicUrl);
        return ImageUploadResultDTO.builder()
            .imageUrl(publicUrl)
            .cloudinaryPublicId(null)
            .format(safeExt)
            .bytes(file.getSize())
            .build();
    }

    /**
     * Xóa ảnh trên Cloudinary theo public_id.
     */
    public boolean deleteImage(String publicId) {
        if (!StringUtils.hasText(publicId) || !isConfigured()) {
            return false;
        }
        try {
            Map<?, ?> result = cloudinary.uploader().destroy(publicId.trim(), ObjectUtils.emptyMap());
            return "ok".equals(result.get("result"));
        } catch (IOException | RuntimeException ex) {
            log.error("Lỗi khi xóa ảnh trên Cloudinary (publicId={}): {}", publicId, ex.getMessage());
            return false;
        }
    }

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new UnsupportedImageFormatException("Tệp ảnh tải lên không được để trống.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new FileTooLargeException("Tệp ảnh vượt quá dung lượng cho phép (tối đa 5MB).");
        }

        String contentType = file.getContentType() != null
            ? file.getContentType().trim().toLowerCase(Locale.ROOT)
            : "";
        String extension = extractExtension(file.getOriginalFilename());

        boolean contentTypeAllowed = ALLOWED_CONTENT_TYPES.contains(contentType);
        boolean extensionAllowed = ALLOWED_EXTENSIONS.contains(extension);
        if (!contentTypeAllowed && !extensionAllowed) {
            throw new UnsupportedImageFormatException(
                "Định dạng tệp không được hỗ trợ. Chỉ chấp nhận ảnh JPG, PNG hoặc WebP."
            );
        }
    }

    private String resolveSafeExtension(MultipartFile file) {
        String extension = extractExtension(file.getOriginalFilename());
        if (ALLOWED_EXTENSIONS.contains(extension)) {
            return extension;
        }
        String contentType = file.getContentType();
        if ("image/png".equalsIgnoreCase(contentType)) {
            return "png";
        }
        if ("image/webp".equalsIgnoreCase(contentType)) {
            return "webp";
        }
        return "jpg";
    }

    private String normalizeSubFolder(String subFolder) {
        if (!StringUtils.hasText(subFolder)) {
            return "";
        }
        String normalized = subFolder.trim();
        if (!SAFE_FOLDER.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Tên thư mục lưu ảnh không hợp lệ.");
        }
        return normalized;
    }

    private String extractExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).trim().toLowerCase(Locale.ROOT);
    }

    private String stringValue(Object value) {
        return value != null ? String.valueOf(value) : null;
    }

    private long longValue(Object value, long fallback) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return fallback;
    }
}
