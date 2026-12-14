package com.hotel.chain.dto.common;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiErrorResponse {
    private boolean success;
    private String message;
    private String errorCode;
    private List<FieldErrorDetail> errors;
    private LocalDateTime timestamp;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FieldErrorDetail {
        private String field;
        private Object rejectedValue;
        private String message;
    }

    public static ApiErrorResponse of(String errorCode, String message, List<FieldErrorDetail> errors) {
        return ApiErrorResponse.builder()
            .success(false)
            .message(message)
            .errorCode(errorCode)
            .errors(errors)
            .timestamp(LocalDateTime.now())
            .build();
    }
}
