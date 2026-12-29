package com.hotel.chain.service;

import com.hotel.chain.dto.request.BookingHoldRequest;
import com.hotel.chain.dto.request.MembershipQuoteRequest;
import com.hotel.chain.dto.request.OnlineBookingCreateRequest;
import com.hotel.chain.dto.response.BookingHoldResponseDTO;
import com.hotel.chain.dto.response.BookingPricingQuoteDTO;
import com.hotel.chain.dto.response.CustomerPrefillDTO;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.dto.response.OnlineServiceOptionDTO;
import com.hotel.chain.dto.response.SessionBookingsSummaryDTO;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Nghiệp vụ đặt phòng trực tuyến và giữ phòng tạm thời 15 phút (UC09 - Task B2.1).
 */
public interface OnlineBookingService {

    /**
     * Khóa tạm thời danh sách phòng vật lý trong 15 phút để tránh trùng đặt phòng.
     */
    BookingHoldResponseDTO holdRooms(BookingHoldRequest request, Long authenticatedAccountId);

    /**
     * Tính toán báo giá phòng, ưu đãi thành viên và dịch vụ bổ sung đặt trước.
     */
    BookingPricingQuoteDTO calculateBookingQuote(MembershipQuoteRequest request, Long authenticatedAccountId);

    /**
     * Lấy danh sách dịch vụ bổ sung đang phục vụ tại chi nhánh cho màn hình đặt phòng online.
     */
    List<OnlineServiceOptionDTO> getAvailableOnlineServices(Long branchId);

    /**
     * Lấy thông tin phiên giữ phòng đang còn hiệu lực.
     */
    default BookingHoldResponseDTO getActiveHold(String holdSessionId) {
        return getActiveHold(holdSessionId, null, Collections.emptySet());
    }

    BookingHoldResponseDTO getActiveHold(
        String holdSessionId,
        Long authenticatedAccountId,
        Set<String> allowedGuestHoldIds
    );

    /**
     * Tạo đơn đặt phòng trực tuyến (hoặc gộp thêm phòng vào đơn PENDING cùng chi nhánh và ngày ở)
     * với tiền cọc quy định 50%.
     */
    default OnlineBookingResponseDTO createOnlineBooking(
        OnlineBookingCreateRequest request,
        Long authenticatedAccountId
    ) {
        return createOnlineBooking(
            request,
            authenticatedAccountId,
            Collections.emptySet(),
            Collections.emptySet()
        );
    }

    OnlineBookingResponseDTO createOnlineBooking(
        OnlineBookingCreateRequest request,
        Long authenticatedAccountId,
        Set<String> allowedGuestHoldIds,
        Set<String> allowedGuestBookingCodes
    );

    /**
     * Lấy thông tin khách hàng đang đăng nhập để tự động điền vào biểu mẫu đặt phòng.
     */
    CustomerPrefillDTO getCustomerPrefill(Long authenticatedAccountId);

    /**
     * Tìm thông tin đơn đặt phòng trực tuyến theo mã đơn (phục vụ chuyển tiếp sang bước thanh toán).
     */
    OnlineBookingResponseDTO getBookingByCode(String bookingCode);

    /**
     * Lấy toàn bộ danh sách đơn đặt phòng của khách hàng đang đăng nhập (mọi trạng thái).
     */
    List<OnlineBookingResponseDTO> getCustomerBookings(Long authenticatedAccountId);

    /**
     * Tra cứu một đơn đặt phòng an toàn bằng mã đơn và số điện thoại khách hàng.
     */
    OnlineBookingResponseDTO lookupBookingByCodeAndPhone(String bookingCode, String phone);

    /**
     * Tổng hợp toàn bộ các phòng đang chờ thanh toán (PENDING) trong phiên làm việc hoặc tài khoản.
     */
    default SessionBookingsSummaryDTO getSessionBookingsSummary(
        List<String> bookingCodes,
        Long authenticatedAccountId
    ) {
        return getSessionBookingsSummary(bookingCodes, authenticatedAccountId, Collections.emptySet());
    }

    SessionBookingsSummaryDTO getSessionBookingsSummary(
        List<String> bookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    );

    /**
     * Gỡ bỏ 1 phòng khỏi đơn đang giữ chỗ (nếu là phòng cuối cùng thì hủy đơn PENDING để trả phòng).
     */
    default SessionBookingsSummaryDTO removePendingBookingItem(
        String bookingCode,
        Long detailId,
        List<String> sessionBookingCodes,
        Long authenticatedAccountId
    ) {
        return removePendingBookingItem(
            bookingCode, detailId, sessionBookingCodes, authenticatedAccountId, Collections.emptySet()
        );
    }

    SessionBookingsSummaryDTO removePendingBookingItem(
        String bookingCode,
        Long detailId,
        List<String> sessionBookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    );

    /**
     * Lấy chi tiết một đơn đặt phòng thuộc quyền sở hữu của hội viên (CUST02).
     */
    OnlineBookingResponseDTO getCustomerBookingDetail(Long bookingId, Long authenticatedAccountId);
}
