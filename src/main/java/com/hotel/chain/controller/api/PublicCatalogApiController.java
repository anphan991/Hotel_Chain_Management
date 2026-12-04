package com.hotel.chain.controller.api;

import com.hotel.chain.dto.common.ApiErrorResponse;
import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.request.NewsletterSubscribeRequest;
import com.hotel.chain.dto.request.RoomSearchFilterRequest;
import com.hotel.chain.dto.response.*;
import com.hotel.chain.entity.NewsletterSubscriber;
import com.hotel.chain.exception.InvalidDateRangeException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.NewsletterSubscriberRepository;
import com.hotel.chain.service.RoomSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/public")
@Tag(name = "2. Public Catalog API", description = "Khám phá chi nhánh, tìm kiếm phòng trống, chi tiết phòng, đánh giá và nhận bản tin")
public class PublicCatalogApiController {

    private final RoomSearchService roomSearchService;
    private final NewsletterSubscriberRepository newsletterSubscriberRepository;

    public PublicCatalogApiController(
        RoomSearchService roomSearchService,
        NewsletterSubscriberRepository newsletterSubscriberRepository
    ) {
        this.roomSearchService = roomSearchService;
        this.newsletterSubscriberRepository = newsletterSubscriberRepository;
    }

    /**
     * 2.1 GET /api/public/branches : Danh sách chi nhánh hoạt động
     */
    @GetMapping("/branches")
    @Operation(summary = "Danh sách chi nhánh hoạt động (UC06)")
    public ResponseEntity<ApiResponse<List<BranchSummaryDTO>>> getBranches(
        @RequestParam(required = false) String city
    ) {
        List<BranchSummaryDTO> branches = roomSearchService.getActiveBranches(city);
        return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách chi nhánh thành công", branches));
    }

    /**
     * 2.2 GET /api/public/branches/{id} : Chi tiết một chi nhánh
     */
    @GetMapping("/branches/{id}")
    @Operation(summary = "Chi tiết một chi nhánh và các hạng phòng trực thuộc (UC06)")
    public ResponseEntity<?> getBranchDetail(
        @PathVariable("id") Long branchId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut
    ) {
        try {
            BranchDetailDTO detail = roomSearchService.getBranchDetail(branchId, checkIn, checkOut);
            return ResponseEntity.ok(ApiResponse.ok("Lấy thông tin chi nhánh thành công", detail));
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.of("RESOURCE_NOT_FOUND", ex.getMessage(), Collections.emptyList()));
        } catch (InvalidDateRangeException ex) {
            return buildDateValidationErrorResponse(ex);
        }
    }

    /**
     * 2.3 GET /api/public/rooms/search : Tìm kiếm và Lọc phòng trống
     */
    @GetMapping("/rooms/search")
    @Operation(summary = "Tìm kiếm và lọc phòng trống theo ngày, chi nhánh, tiện nghi (UC05)")
    public ResponseEntity<?> searchRooms(
        @RequestParam(required = false) Long branchId,
        @RequestParam(required = false) String city,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
        @RequestParam(defaultValue = "1") Integer numGuests,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) Integer numBeds,
        @RequestParam(required = false) Integer minArea,
        @RequestParam(required = false) String amenityIds,
        @RequestParam(defaultValue = "price_asc") String sortBy,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        try {
            List<Long> parsedAmenityIds = parseAmenityIds(amenityIds);
            RoomSearchFilterRequest filter = RoomSearchFilterRequest.builder()
                .branchId(branchId)
                .city(city)
                .checkIn(checkIn)
                .checkOut(checkOut)
                .numGuests(numGuests)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .numBeds(numBeds)
                .minArea(minArea)
                .amenityIds(parsedAmenityIds)
                .sortBy(sortBy)
                .page(page)
                .size(size)
                .build();

            Page<RoomTypeSearchResultDTO> result = roomSearchService.searchAvailableRoomTypes(filter);
            return ResponseEntity.ok(ApiResponse.ok("Tìm kiếm phòng trống thành công", result));
        } catch (InvalidDateRangeException ex) {
            return buildDateValidationErrorResponse(ex);
        }
    }

    /**
     * 2.4 GET /api/public/room-types/{id} : Chi tiết một hạng phòng
     */
    @GetMapping("/room-types/{id}")
    @Operation(summary = "Chi tiết hạng phòng, tiện nghi, bộ ảnh và giá mùa vụ (UC07)")
    public ResponseEntity<?> getRoomTypeDetail(
        @PathVariable("id") Long roomTypeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
        @RequestParam(defaultValue = "2") Integer numGuests
    ) {
        try {
            RoomTypeDetailDTO detail = roomSearchService.getRoomTypeDetail(roomTypeId, checkIn, checkOut, numGuests);
            return ResponseEntity.ok(ApiResponse.ok("Lấy chi tiết hạng phòng thành công", detail));
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.of("RESOURCE_NOT_FOUND", ex.getMessage(), Collections.emptyList()));
        }
    }

    /**
     * 2.5 GET /api/public/room-types/{id}/reviews : Danh sách đánh giá đã duyệt của hạng phòng
     */
    @GetMapping("/room-types/{id}/reviews")
    @Operation(summary = "Danh sách đánh giá đã duyệt của hạng phòng (UC08)")
    public ResponseEntity<?> getRoomTypeReviews(
        @PathVariable("id") Long roomTypeId,
        @RequestParam(required = false) Integer rating,
        @RequestParam(required = false) Boolean hasImages,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "5") int size
    ) {
        try {
            Page<ReviewDTO> reviews = roomSearchService.getApprovedReviews(roomTypeId, rating, hasImages, page, size);
            return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách đánh giá thành công", reviews));
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.of("RESOURCE_NOT_FOUND", ex.getMessage(), Collections.emptyList()));
        }
    }

    /**
     * 2.6 POST /api/public/newsletter/subscribe : Đăng ký nhận tin khuyến mãi (PUB06)
     */
    @PostMapping("/newsletter/subscribe")
    @Transactional
    @Operation(summary = "Đăng ký nhận bản tin ưu đãi (PUB06)")
    public ResponseEntity<?> subscribeNewsletter(
        @Valid @RequestBody NewsletterSubscribeRequest request,
        BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            List<ApiErrorResponse.FieldErrorDetail> errors = bindingResult.getFieldErrors().stream()
                .map(fe -> ApiErrorResponse.FieldErrorDetail.builder()
                    .field(fe.getField())
                    .rejectedValue(fe.getRejectedValue())
                    .message(fe.getDefaultMessage())
                    .build())
                .collect(Collectors.toList());
            return ResponseEntity.badRequest()
                .body(ApiErrorResponse.of("VALIDATION_FAILED", "Dữ liệu gửi lên không hợp lệ", errors));
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        Optional<NewsletterSubscriber> existingOpt = newsletterSubscriberRepository.findByEmailIgnoreCase(normalizedEmail);

        boolean alreadySubscribed = false;
        if (existingOpt.isPresent()) {
            NewsletterSubscriber existing = existingOpt.get();
            if (Boolean.TRUE.equals(existing.getIsActive())) {
                alreadySubscribed = true;
            } else {
                existing.setIsActive(true);
                newsletterSubscriberRepository.save(existing);
            }
        } else {
            newsletterSubscriberRepository.save(NewsletterSubscriber.builder()
                .email(normalizedEmail)
                .isActive(true)
                .build());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("email", normalizedEmail);
        payload.put("subscribed", true);
        payload.put("alreadySubscribed", alreadySubscribed);
        String msg = alreadySubscribed
            ? "Email này đã được đăng ký nhận bản tin ưu đãi UTEHotel từ trước."
            : "Đăng ký nhận bản tin ưu đãi UTEHotel thành công!";
        return ResponseEntity.ok(ApiResponse.ok(msg, payload));
    }

    private List<Long> parseAmenityIds(String amenityIds) {
        if (amenityIds == null || amenityIds.isBlank()) {
            return Collections.emptyList();
        }
        List<Long> ids = new ArrayList<>();
        for (String part : amenityIds.split(",")) {
            try {
                ids.add(Long.parseLong(part.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return ids;
    }

    private ResponseEntity<ApiErrorResponse> buildDateValidationErrorResponse(InvalidDateRangeException ex) {
        ApiErrorResponse.FieldErrorDetail detail = ApiErrorResponse.FieldErrorDetail.builder()
            .field(ex.getField())
            .rejectedValue(ex.getRejectedValue())
            .message(ex.getMessage())
            .build();
        return ResponseEntity.badRequest()
            .body(ApiErrorResponse.of("VALIDATION_FAILED", ex.getMessage(), List.of(detail)));
    }
}
