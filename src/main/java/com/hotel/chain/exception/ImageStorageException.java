package com.hotel.chain.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Ngoại lệ ném ra khi dịch vụ lưu trữ đám mây gặp sự cố trong quá trình tải ảnh (UC30).
 */
@ResponseStatus(HttpStatus.BAD_GATEWAY)
public class ImageStorageException extends RuntimeException {
    public ImageStorageException(String message) {
        super(message);
    }

    public ImageStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
