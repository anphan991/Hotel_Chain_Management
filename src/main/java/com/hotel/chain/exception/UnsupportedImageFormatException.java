package com.hotel.chain.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Ngoại lệ ném ra khi tệp tải lên không phải định dạng ảnh hợp lệ (UC30 - 415 Unsupported Media Type).
 */
@ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
public class UnsupportedImageFormatException extends RuntimeException {
    public UnsupportedImageFormatException(String message) {
        super(message);
    }
}
