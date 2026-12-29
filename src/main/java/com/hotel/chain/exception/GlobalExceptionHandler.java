package com.hotel.chain.exception;

import com.hotel.chain.dto.common.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Object handleResourceNotFound(
        ResourceNotFoundException ex,
        HttpServletRequest request,
        Model model
    ) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.of("RESOURCE_NOT_FOUND", ex.getMessage(), Collections.emptyList()));
        }
        model.addAttribute("pageTitle", "404 Không tìm thấy");
        model.addAttribute("message", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler(InvalidDateRangeException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidDateRange(InvalidDateRangeException ex) {
        ApiErrorResponse.FieldErrorDetail detail = ApiErrorResponse.FieldErrorDetail.builder()
            .field(ex.getField())
            .rejectedValue(ex.getRejectedValue())
            .message(ex.getMessage())
            .build();
        return ResponseEntity.badRequest()
            .body(ApiErrorResponse.of("VALIDATION_FAILED", ex.getMessage(), List.of(detail)));
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public Object handleDuplicateResource(
        DuplicateResourceException ex,
        HttpServletRequest request
    ) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.of("DUPLICATE_RESOURCE", ex.getMessage(), Collections.emptyList()));
        }
        ModelAndView mav = new ModelAndView("error/500");
        mav.setStatus(HttpStatus.CONFLICT);
        mav.addObject("pageTitle", "Xung đột dữ liệu");
        mav.addObject("message", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(RoomUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleRoomUnavailable(RoomUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ApiErrorResponse.of("ROOM_UNAVAILABLE", ex.getMessage(), Collections.emptyList()));
    }

    @ExceptionHandler(FileTooLargeException.class)
    public ResponseEntity<ApiErrorResponse> handleFileTooLarge(FileTooLargeException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
            .body(ApiErrorResponse.of("FILE_TOO_LARGE", ex.getMessage(), Collections.emptyList()));
    }

    @ExceptionHandler(UnsupportedImageFormatException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedImageFormat(UnsupportedImageFormatException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
            .body(ApiErrorResponse.of("UNSUPPORTED_MEDIA_TYPE", ex.getMessage(), Collections.emptyList()));
    }

    @ExceptionHandler(ImageStorageException.class)
    public ResponseEntity<ApiErrorResponse> handleImageStorage(ImageStorageException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
            .body(ApiErrorResponse.of(
                "IMAGE_STORAGE_ERROR",
                ex.getMessage(),
                Collections.emptyList()
            ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        List<ApiErrorResponse.FieldErrorDetail> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> ApiErrorResponse.FieldErrorDetail.builder()
                .field(fe.getField())
                .rejectedValue(fe.getRejectedValue())
                .message(fe.getDefaultMessage())
                .build())
            .collect(Collectors.toList());
        return ResponseEntity.badRequest()
            .body(ApiErrorResponse.of("VALIDATION_FAILED", "Dữ liệu gửi lên không hợp lệ", errors));
    }

    @ExceptionHandler({IllegalStateException.class, IllegalArgumentException.class})
    public Object handleIllegalStateOrArgument(
        RuntimeException ex,
        HttpServletRequest request
    ) {
        if (isApiRequest(request)) {
            return ResponseEntity.badRequest()
                .body(ApiErrorResponse.of("BAD_REQUEST", ex.getMessage(), Collections.emptyList()));
        }
        throw ex;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(
        AccessDeniedException ex,
        HttpServletRequest request
    ) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiErrorResponse.of("FORBIDDEN", ex.getMessage(), Collections.emptyList()));
        }
        ModelAndView mav = new ModelAndView("error/403");
        mav.setStatus(HttpStatus.FORBIDDEN);
        mav.addObject("pageTitle", "403 Không có quyền truy cập");
        mav.addObject("message", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object handleMaxUploadSizeExceeded(
        MaxUploadSizeExceededException ex,
        HttpServletRequest request
    ) {
        String msg = "Kích thước tệp ảnh tải lên vượt quá giới hạn cho phép (tối đa 5MB mỗi ảnh).";
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ApiErrorResponse.of("FILE_TOO_LARGE", msg, Collections.emptyList()));
        }
        ModelAndView mav = new ModelAndView("error/404");
        mav.setStatus(HttpStatus.PAYLOAD_TOO_LARGE);
        mav.addObject("pageTitle", "Tệp tải lên quá lớn");
        mav.addObject("message", msg);
        return mav;
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.startsWith("/api/");
    }
}
