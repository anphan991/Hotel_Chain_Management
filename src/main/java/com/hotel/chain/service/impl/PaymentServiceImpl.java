package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.CancelBookingRequest;
import com.hotel.chain.dto.request.CreatePayosUrlRequest;
import com.hotel.chain.dto.request.PayosWebhookPayload;
import com.hotel.chain.dto.response.BookedRoomItemDTO;
import com.hotel.chain.dto.response.BookingStatusResponseDTO;
import com.hotel.chain.dto.response.CancelBookingResponseDTO;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.dto.response.PayosPaymentResponseDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.ServiceUsage;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.entity.enums.TransactionType;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.exception.RoomUnavailableException;
import com.hotel.chain.mapper.BookingMapper;
import com.hotel.chain.mapper.PaymentMapper;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.repository.RoomImageRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.repository.ServiceUsageRepository;
import com.hotel.chain.service.EmailService;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.OnlineBookingService;
import com.hotel.chain.service.PaymentService;
import com.hotel.chain.service.UserNotificationService;
import com.hotel.chain.service.RoomRealtimeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {

    private static final EnumSet<BookingStatus> ACTIVE_LOCK_STATUSES = EnumSet.of(
        BookingStatus.PENDING,
        BookingStatus.CONFIRMED,
        BookingStatus.CHECKED_IN
    );
    private static final long REMOTE_SYNC_COOLDOWN_SECONDS = 4L;

    private final Object paymentLock = new Object();
    private final Map<Long, LocalDateTime> lastRemoteSyncAt = new ConcurrentHashMap<>();

    private final BookingRepository bookingRepository;
    private final BookingDetailRepository bookingDetailRepository;
    private final RoomRepository roomRepository;
    private final RoomImageRepository roomImageRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ServiceUsageRepository serviceUsageRepository;
    private final PayosGatewayService payosGatewayService;
    private final MembershipService membershipService;
    private final EmailService emailService;
    private final OnlineBookingService onlineBookingService;
    private final UserNotificationService userNotificationService;
    private final RoomRealtimeService roomRealtime;
    private final BookingMapper bookingMapper;
    private final PaymentMapper paymentMapper;
    private final String defaultBaseUrl;
    private final long payosHoldMinutes;

    public PaymentServiceImpl(
        BookingRepository bookingRepository,
        BookingDetailRepository bookingDetailRepository,
        RoomRepository roomRepository,
        RoomImageRepository roomImageRepository,
        InvoiceRepository invoiceRepository,
        PaymentRepository paymentRepository,
        ServiceUsageRepository serviceUsageRepository,
        PayosGatewayService payosGatewayService,
        MembershipService membershipService,
        EmailService emailService,
        OnlineBookingService onlineBookingService,
        UserNotificationService userNotificationService,
        RoomRealtimeService roomRealtime,
        BookingMapper bookingMapper,
        PaymentMapper paymentMapper,
        @Value("${app.base-url:http://localhost:8080}") String defaultBaseUrl,
        @Value("${app.payos.hold-minutes:15}") long payosHoldMinutes
    ) {
        this.bookingRepository = bookingRepository;
        this.bookingDetailRepository = bookingDetailRepository;
        this.roomRepository = roomRepository;
        this.roomImageRepository = roomImageRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.serviceUsageRepository = serviceUsageRepository;
        this.payosGatewayService = payosGatewayService;
        this.membershipService = membershipService;
        this.emailService = emailService;
        this.onlineBookingService = onlineBookingService;
        this.userNotificationService = userNotificationService;
        this.roomRealtime = roomRealtime;
        this.bookingMapper = bookingMapper;
        this.paymentMapper = paymentMapper;
        this.defaultBaseUrl = defaultBaseUrl;
        this.payosHoldMinutes = payosHoldMinutes > 0 ? payosHoldMinutes : 15L;
    }

    @Override
    @Transactional
    public PayosPaymentResponseDTO initiatePayosPayment(
        CreatePayosUrlRequest request,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    ) {
        synchronized (paymentLock) {
            expireOverduePaymentLocks();

            List<Booking> targets = resolveBookingsForPayment(request);
            if (targets.isEmpty()) {
                throw new ResourceNotFoundException("Không tìm thấy đơn đặt phòng cần thanh toán.");
            }
            for (Booking booking : targets) {
                validateBookingOwnership(booking, authenticatedAccountId, allowedGuestBookingCodes);
            }

            if (targets.stream().allMatch(b -> b.getStatus() == BookingStatus.CONFIRMED)) {
                return buildAlreadyPaidResponse(targets);
            }

            List<Booking> pendingTargets = targets.stream()
                .filter(b -> b.getStatus() == BookingStatus.PENDING)
                .toList();

            if (pendingTargets.isEmpty() || pendingTargets.size() < targets.size()) {
                return buildExpiredOrUnavailableResponse(targets);
            }

            LocalDateTime now = LocalDateTime.now();
            if (hasUnifiedActivePaymentLock(pendingTargets, now)) {
                return buildPayosResponseFromLockedBookings(pendingTargets, now);
            }

            // Gỡ khóa tạm cũ nếu khách vừa gộp thêm đơn khác so với phiên PayOS trước đó
            clearPartialOldLocks(pendingTargets);

            // Bước 2 bắt đầu khóa cứng phòng vật lý trong 15 phút
            verifyAndAssignAvailableRoomsForPayment(pendingTargets);

            BigDecimal combinedDeposit = BigDecimal.ZERO;
            BigDecimal combinedTotal = BigDecimal.ZERO;
            StringBuilder roomNames = new StringBuilder();

            for (Booking b : pendingTargets) {
                combinedDeposit = combinedDeposit.add(safeAmount(b.getDepositAmount()));
                combinedTotal = combinedTotal.add(safeAmount(b.getTotalAmount()));
                for (BookingDetail d : activeDetailsOf(b)) {
                    if (roomNames.length() > 0) {
                        roomNames.append(", ");
                    }
                    roomNames.append(d.getRoom().getRoomType().getTypeName());
                }
            }

            long amountVnd = combinedDeposit.setScale(0, RoundingMode.HALF_UP).longValue();
            if (amountVnd <= 0) {
                throw new IllegalStateException("Khoản thanh toán trước phải lớn hơn 0 để khởi tạo giao dịch VietQR.");
            }

            String primaryCode = pendingTargets.get(0).getBookingCode();
            List<String> allCodes = pendingTargets.stream().map(Booking::getBookingCode).toList();
            String joinedCodes = String.join(",", allCodes);

            String defaultReturnUrl = defaultBaseUrl + "/booking/success?bookingCode=" + primaryCode
                + (allCodes.size() > 1 ? "&bookingCodes=" + joinedCodes : "");
            String defaultCancelUrl = defaultBaseUrl + "/booking/payment?bookingCode=" + primaryCode
                + (allCodes.size() > 1 ? "&bookingCodes=" + joinedCodes : "")
                + "&cancelled=true";

            String returnUrl = resolveSafeCallbackUrl(request != null ? request.getReturnUrl() : null, defaultReturnUrl);
            String cancelUrl = resolveSafeCallbackUrl(request != null ? request.getCancelUrl() : null, defaultCancelUrl);

            long orderCode = generateUniqueOrderCode();
            LocalDateTime lockExpiresAt = LocalDateTime.now().plusMinutes(payosHoldMinutes);
            long expiredEpoch = lockExpiresAt.atZone(ZoneId.systemDefault()).toEpochSecond();

            String itemName = roomNames.length() > 0 ? ("Thanh toan truoc " + roomNames) : ("Xac nhan don " + primaryCode);
            if (itemName.length() > 90) {
                itemName = itemName.substring(0, 90);
            }
            List<Map<String, Object>> payosItems = List.of(Map.of(
                "name", itemName,
                "quantity", 1,
                "price", amountVnd
            ));

            Booking primaryBooking = pendingTargets.get(0);
            PayosGatewayService.PayosCreateResult gatewayRes = payosGatewayService.createPaymentLink(
                orderCode,
                amountVnd,
                "TT " + primaryCode.replace("-", ""),
                payosItems,
                primaryBooking.getCustomer().getFullName(),
                primaryBooking.getCustomer().getEmail(),
                primaryBooking.getCustomer().getPhone(),
                returnUrl,
                cancelUrl,
                expiredEpoch
            );

            for (Booking booking : pendingTargets) {
                booking.setPaymentLocked(true);
                booking.setHoldExpiresAt(lockExpiresAt);
                booking.setPayosOrderCode(gatewayRes.orderCode());
                booking.setPayosPaymentLinkId(gatewayRes.paymentLinkId());
                booking.setPayosCheckoutUrl(gatewayRes.checkoutUrl());
                booking.setPayosQrCode(gatewayRes.qrCode());
                bookingRepository.save(booking);

                Invoice invoice = findOrCreateInvoice(booking);
                Payment pendingPayment = Payment.builder()
                    .invoice(invoice)
                    .amount(safeAmount(booking.getDepositAmount()))
                    .paymentMethod(PaymentMethod.PAYOS)
                    .transactionType(TransactionType.DEPOSIT)
                    .transactionCode(String.valueOf(gatewayRes.orderCode()))
                    .paymentStatus(PaymentStatus.PENDING)
                    .build();
                paymentRepository.save(pendingPayment);
            }

            List<BookedRoomItemDTO> items = toBookedRoomItems(pendingTargets);
            PaymentMapper.GatewayDetails gatewayDetails = new PaymentMapper.GatewayDetails(
                gatewayRes.orderCode(),
                gatewayRes.paymentLinkId(),
                gatewayRes.checkoutUrl(),
                gatewayRes.qrCode(),
                gatewayRes.sandboxMode(),
                gatewayRes.bankBin(),
                gatewayRes.accountNumber(),
                gatewayRes.accountName(),
                gatewayRes.transferDescription()
            );
            return paymentMapper.toPendingPayosResponse(
                pendingTargets,
                items,
                gatewayDetails,
                lockExpiresAt,
                payosHoldMinutes,
                LocalDateTime.now()
            );
        }
    }

    @Override
    @Transactional
    public boolean processPayosWebhook(PayosWebhookPayload payload) {
        if (payload == null || payload.getData() == null) {
            return false;
        }
        if (!payosGatewayService.verifyWebhookSignature(payload.getData(), payload.getSignature())) {
            log.warn("Từ chối PayOS webhook do chữ ký HMAC-SHA256 không hợp lệ.");
            return false;
        }

        if (!isWebhookSuccess(payload)) {
            return true;
        }

        Object rawOrderCode = payload.getData().get("orderCode");
        if (rawOrderCode == null) {
            return true;
        }

        long orderCode;
        try {
            orderCode = Long.parseLong(String.valueOf(rawOrderCode));
        } catch (NumberFormatException ex) {
            return true;
        }

        List<Booking> bookings = bookingRepository.findByPayosOrderCode(orderCode);
        if (bookings.isEmpty()) {
            // Ping kiểm thử mặc định của PayOS Dashboard (ví dụ orderCode=123)
            log.info("PayOS webhook hợp lệ nhưng chưa có đơn nội bộ cho orderCode={} (test ping).", orderCode);
            return true;
        }

        Object rawAmount = payload.getData().get("amount");
        if (rawAmount == null) {
            log.warn("Từ chối PayOS webhook cho orderCode={} do thiếu số tiền thanh toán.", orderCode);
            return false;
        }
        long paidAmountVnd;
        try {
            paidAmountVnd = new BigDecimal(String.valueOf(rawAmount).trim())
                .setScale(0, RoundingMode.DOWN)
                .longValue();
        } catch (NumberFormatException ex) {
            log.warn("Từ chối PayOS webhook cho orderCode={} do số tiền không hợp lệ: {}", orderCode, rawAmount);
            return false;
        }
        long expectedDepositVnd = bookings.stream()
            .map(b -> safeAmount(b.getDepositAmount()))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(0, RoundingMode.HALF_UP)
            .longValue();
        if (paidAmountVnd <= 0 || paidAmountVnd < expectedDepositVnd) {
            log.warn("Từ chối PayOS webhook cho orderCode={} do số tiền {} không đủ khoản trả trước {}.",
                orderCode, paidAmountVnd, expectedDepositVnd);
            return false;
        }

        String bankRef = payload.getData().get("reference") != null
            ? String.valueOf(payload.getData().get("reference"))
            : ("VQR-" + orderCode);

        markBookingsAsPaid(bookings, orderCode, bankRef);
        lastRemoteSyncAt.remove(orderCode);
        return true;
    }

    @Override
    @Transactional
    public BookingStatusResponseDTO checkAndSyncPaymentStatus(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        boolean forceRemoteSync,
        Set<String> allowedGuestBookingCodes
    ) {
        expireOverduePaymentLocks();

        List<Booking> targets = loadTargetsByCodesOrOrder(bookingCode, orderCode, bookingCodes);
        if (targets.isEmpty()) {
            throw new ResourceNotFoundException("Không tìm thấy đơn đặt phòng để kiểm tra trạng thái thanh toán.");
        }
        for (Booking booking : targets) {
            validateBookingOwnership(booking, authenticatedAccountId, allowedGuestBookingCodes);
        }

        Booking primary = targets.get(0);
        Long effectiveOrderCode = orderCode != null ? orderCode : primary.getPayosOrderCode();

        if (targets.stream().anyMatch(b -> b.getStatus() == BookingStatus.PENDING)
            && effectiveOrderCode != null
            && payosGatewayService.isLiveConfigured()
            && (forceRemoteSync || shouldQueryPayosRemote(effectiveOrderCode))) {
            String remoteStatus = payosGatewayService.queryPaymentLinkStatus(effectiveOrderCode);
            if ("PAID".equalsIgnoreCase(remoteStatus)) {
                List<Booking> pendingTargets = targets.stream()
                    .filter(b -> b.getStatus() == BookingStatus.PENDING)
                    .toList();
                markBookingsAsPaid(pendingTargets, effectiveOrderCode, "VQR-" + effectiveOrderCode);
                lastRemoteSyncAt.remove(effectiveOrderCode);
                targets = loadTargetsByCodesOrOrder(bookingCode, effectiveOrderCode, bookingCodes);
                primary = targets.get(0);
            }
        }

        return buildStatusResponse(targets, primary);
    }

    @Override
    @Transactional(readOnly = true)
    public String getActivePaymentQrPayload(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    ) {
        List<Booking> targets = loadTargetsByCodesOrOrder(bookingCode, orderCode, bookingCodes);
        if (targets.isEmpty()) {
            throw new ResourceNotFoundException("Không tìm thấy đơn đặt phòng để tạo mã VietQR.");
        }
        for (Booking booking : targets) {
            validateBookingOwnership(booking, authenticatedAccountId, allowedGuestBookingCodes);
        }
        Booking primary = targets.get(0);
        if (primary.getStatus() != BookingStatus.PENDING || !StringUtils.hasText(primary.getPayosQrCode())) {
            return null;
        }
        return primary.getPayosQrCode();
    }

    private boolean shouldQueryPayosRemote(long orderCode) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime lastQueried = lastRemoteSyncAt.get(orderCode);
        if (lastQueried != null && Duration.between(lastQueried, now).getSeconds() < REMOTE_SYNC_COOLDOWN_SECONDS) {
            return false;
        }
        if (lastRemoteSyncAt.size() > 500) {
            lastRemoteSyncAt.clear();
        }
        lastRemoteSyncAt.put(orderCode, now);
        return true;
    }

    @Override
    @Transactional
    public BookingStatusResponseDTO confirmSandboxPayment(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    ) {
        if (!payosGatewayService.isSandboxConfirmEnabled()) {
            throw new IllegalStateException("Chế độ mô phỏng Sandbox đã tắt hoặc hệ thống đang kết nối cổng VietQR trực tiếp.");
        }

        List<Booking> targets = loadTargetsByCodesOrOrder(bookingCode, orderCode, bookingCodes);
        if (targets.isEmpty()) {
            throw new ResourceNotFoundException("Không tìm thấy đơn đặt phòng để xác nhận.");
        }
        for (Booking booking : targets) {
            validateBookingOwnership(booking, authenticatedAccountId, allowedGuestBookingCodes);
        }

        Booking primary = targets.get(0);
        if (primary.getStatus() == BookingStatus.CONFIRMED) {
            return buildStatusResponse(targets, primary);
        }
        if (targets.stream().anyMatch(b -> b.getStatus() == BookingStatus.CANCELLED)) {
            throw new IllegalStateException("Đơn đặt phòng đã hết hạn hoặc đã bị hủy.");
        }

        Long effectiveOrderCode = orderCode != null ? orderCode : primary.getPayosOrderCode();
        if (effectiveOrderCode == null) {
            throw new IllegalStateException("Đơn chưa được khởi tạo mã giao dịch VietQR.");
        }

        BigDecimal combinedDeposit = targets.stream()
            .map(b -> safeAmount(b.getDepositAmount()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> webhookData = new LinkedHashMap<>();
        webhookData.put("orderCode", effectiveOrderCode);
        webhookData.put("amount", combinedDeposit.setScale(0, RoundingMode.HALF_UP).longValue());
        webhookData.put("description", "TT " + primary.getBookingCode().replace("-", ""));
        webhookData.put("accountNumber", "190368689999");
        webhookData.put("reference", "SBX-" + effectiveOrderCode);
        webhookData.put("transactionDateTime", LocalDateTime.now().toString());
        webhookData.put("currency", "VND");
        webhookData.put("code", "00");
        webhookData.put("desc", "success");

        String signature = payosGatewayService.signWebhookData(webhookData);
        PayosWebhookPayload simulatedPayload = PayosWebhookPayload.builder()
            .code("00")
            .desc("success")
            .success(true)
            .data(webhookData)
            .signature(signature)
            .build();

        if (!processPayosWebhook(simulatedPayload)) {
            throw new IllegalStateException("Không thể xác thực chữ ký giao dịch VietQR Sandbox.");
        }

        List<Booking> refreshed = loadTargetsByCodesOrOrder(bookingCode, effectiveOrderCode, bookingCodes);
        return buildStatusResponse(refreshed, refreshed.get(0));
    }

    @Override
    @Transactional
    public void releasePaymentLockToStep1(
        String bookingCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    ) {
        List<Booking> targets = loadTargetsByCodesOrOrder(bookingCode, null, bookingCodes);
        for (Booking booking : targets) {
            validateBookingOwnership(booking, authenticatedAccountId, allowedGuestBookingCodes);
            if (booking.getStatus() != BookingStatus.PENDING) {
                continue;
            }
            Long oldOrderCode = booking.getPayosOrderCode();
            if (oldOrderCode != null) {
                payosGatewayService.cancelPaymentLink(oldOrderCode, "Khach hang quay lai chinh sua thong tin dat phong");
                markPendingPaymentsFailed(oldOrderCode);
            }
            booking.setPaymentLocked(false);
            booking.setHoldExpiresAt(null);
            booking.setPayosOrderCode(null);
            booking.setPayosPaymentLinkId(null);
            booking.setPayosCheckoutUrl(null);
            booking.setPayosQrCode(null);
            bookingRepository.save(booking);

        }
    }

    @Override
    @Transactional
    public int expireOverduePaymentLocks() {
        LocalDateTime now = LocalDateTime.now();
        List<Booking> expired = bookingRepository.findExpiredPaymentLockedBookings(now);
        if (expired.isEmpty()) {
            return 0;
        }
        int releasedCount = 0;
        Set<Long> cancelledOrderCodes = new HashSet<>();

        for (Booking booking : expired) {
            if (booking.getStatus() != BookingStatus.PENDING || !Boolean.TRUE.equals(booking.getPaymentLocked())) {
                continue;
            }
            Long oldOrderCode = booking.getPayosOrderCode();
            if (oldOrderCode != null && cancelledOrderCodes.add(oldOrderCode)) {
                payosGatewayService.cancelPaymentLink(oldOrderCode, "Ket thuc thoi gian giu phong thanh toan 15 phut");
                markPendingPaymentsFailed(oldOrderCode);
            }

            membershipService.refundReservedPoints(
                booking,
                "Hoàn điểm sau khi kết thúc thời gian giữ phòng ưu tiên 15 phút cho đơn " + booking.getBookingCode()
            );

            List<BookingDetail> details = bookingDetailRepository.findByBookingId(booking.getId());
            for (BookingDetail detail : details) {
                if (!"CANCELLED".equalsIgnoreCase(detail.getStatus())) {
                    detail.setStatus("CANCELLED");
                    bookingDetailRepository.save(detail);
                }
            }

            booking.setStatus(BookingStatus.CANCELLED);
            booking.setPaymentLocked(false);
            booking.setHoldExpiresAt(null);
            booking.setTotalAmount(BigDecimal.ZERO);
            booking.setDepositAmount(BigDecimal.ZERO);
            booking.setTierDiscountAmount(BigDecimal.ZERO);
            String note = "Phiên giữ phòng ưu tiên 15 phút vừa khép lại.";
            booking.setNotes(StringUtils.hasText(booking.getNotes()) ? booking.getNotes() + "; " + note : note);
            bookingRepository.save(booking);

            invoiceRepository.findByBookingId(booking.getId()).ifPresent(inv -> {
                inv.setStatus(InvoiceStatus.CANCELLED);
                invoiceRepository.save(inv);
            });
            releasedCount++;
        }
        return releasedCount;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OnlineBookingResponseDTO> getBookingsForSuccessPage(
        String bookingCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    ) {
        LinkedHashSet<String> codes = new LinkedHashSet<>();
        if (StringUtils.hasText(bookingCode)) {
            codes.add(bookingCode.trim());
        }
        if (bookingCodes != null) {
            bookingCodes.stream().filter(StringUtils::hasText).map(String::trim).forEach(codes::add);
        }
        if (codes.isEmpty()) {
            return Collections.emptyList();
        }
        List<Booking> bookings = bookingRepository.findDetailedByBookingCodeIn(codes);
        for (Booking booking : bookings) {
            validateBookingOwnership(booking, authenticatedAccountId, allowedGuestBookingCodes);
        }
        List<OnlineBookingResponseDTO> results = new ArrayList<>();
        for (Booking booking : bookings) {
            results.add(onlineBookingService.getBookingByCode(booking.getBookingCode()));
        }
        return results;
    }

    @Override
    @Transactional
    public CancelBookingResponseDTO cancelBookingByCustomer(
        String bookingCode,
        CancelBookingRequest request,
        Long authenticatedAccountId
    ) {
        if (!StringUtils.hasText(bookingCode)) {
            throw new IllegalArgumentException("Vui lòng cung cấp mã đơn đặt phòng cần hủy.");
        }
        Booking booking = bookingRepository.findDetailedByBookingCode(bookingCode.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt phòng " + bookingCode.trim()));

        Long ownerAccountId = (booking.getCustomer() != null && booking.getCustomer().getAccount() != null)
            ? booking.getCustomer().getAccount().getId()
            : null;
        if (authenticatedAccountId != null) {
            if (ownerAccountId != null && !ownerAccountId.equals(authenticatedAccountId)) {
                throw new IllegalStateException("Bạn không có quyền hủy đơn đặt phòng của tài khoản khác.");
            }
            if (ownerAccountId == null) {
                String phoneInput = request != null && StringUtils.hasText(request.getPhone())
                    ? request.getPhone().trim()
                    : "";
                String ownerPhone = booking.getCustomer() != null && booking.getCustomer().getPhone() != null
                    ? booking.getCustomer().getPhone().trim()
                    : "";
                if (!StringUtils.hasText(phoneInput) || !phoneInput.equals(ownerPhone)) {
                    throw new IllegalStateException("Vui lòng xác nhận đúng số điện thoại liên hệ trên đơn để hủy.");
                }
            }
        } else {
            String phoneInput = request != null && StringUtils.hasText(request.getPhone())
                ? request.getPhone().trim()
                : "";
            String ownerPhone = booking.getCustomer() != null && booking.getCustomer().getPhone() != null
                ? booking.getCustomer().getPhone().trim()
                : "";
            if (!StringUtils.hasText(phoneInput) || !phoneInput.equals(ownerPhone)) {
                throw new IllegalStateException("Vui lòng nhập đúng số điện thoại liên hệ trên đơn để xác nhận hủy.");
            }
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đặt phòng này đã được hủy trước đó.");
        }
        if (booking.getStatus() == BookingStatus.CHECKED_IN || booking.getStatus() == BookingStatus.CHECKED_OUT) {
            throw new IllegalStateException("Đơn đang lưu trú hoặc đã trả phòng, vui lòng liên hệ lễ tân chi nhánh để được hỗ trợ.");
        }

        boolean wasConfirmed = booking.getStatus() == BookingStatus.CONFIRMED;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime freeDeadline = booking.getCheckInDate().atTime(14, 0).minusHours(48);
        boolean refundEligible = wasConfirmed && !now.isAfter(freeDeadline);
        BigDecimal refundAmount = refundEligible ? safeAmount(booking.getDepositAmount()) : BigDecimal.ZERO;

        if (!wasConfirmed && booking.getPayosOrderCode() != null) {
            payosGatewayService.cancelPaymentLink(booking.getPayosOrderCode(), "Khach hang chu dong huy don");
            markPendingPaymentsFailed(booking.getPayosOrderCode());
        }

        int pointsRefunded = (Boolean.TRUE.equals(booking.getPointsReserved()) && booking.getPointsUsed() != null)
            ? booking.getPointsUsed()
            : 0;
        membershipService.refundReservedPoints(
            booking,
            "Hoàn điểm do khách hủy đơn " + booking.getBookingCode()
        );

        List<BookingDetail> details = bookingDetailRepository.findByBookingId(booking.getId());
        for (BookingDetail detail : details) {
            if (!"CANCELLED".equalsIgnoreCase(detail.getStatus())) {
                detail.setStatus("CANCELLED");
                bookingDetailRepository.save(detail);
            }
        }

        String reasonText = (request != null && StringUtils.hasText(request.getReason()))
            ? request.getReason().trim()
            : "Khách chủ động hủy trực tuyến";
        String cancelNote = "Hủy lúc " + now.toString() + " (" + reasonText + "). "
            + (wasConfirmed
                ? (refundEligible
                    ? "Đủ điều kiện hoàn khoản trả trước (" + refundAmount.longValue() + " đ)."
                    : "Hủy trong vòng 48 giờ trước giờ nhận phòng, không áp dụng hoàn khoản trả trước.")
                : "Đơn chưa xác nhận dịch vụ, đã hủy theo yêu cầu.");
        booking.setNotes(StringUtils.hasText(booking.getNotes()) ? booking.getNotes() + "; " + cancelNote : cancelNote);
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setPaymentLocked(false);
        booking.setHoldExpiresAt(null);
        bookingRepository.save(booking);

        invoiceRepository.findByBookingId(booking.getId()).ifPresent(inv -> {
            inv.setStatus(InvoiceStatus.CANCELLED);
            inv.setRemainingAmount(BigDecimal.ZERO);
            invoiceRepository.save(inv);
        });

        if (refundEligible && refundAmount.compareTo(BigDecimal.ZERO) > 0) {
            Invoice invoice = findOrCreateInvoice(booking);
            paymentRepository.save(Payment.builder()
                .invoice(invoice)
                .amount(refundAmount)
                .paymentMethod(PaymentMethod.PAYOS)
                .transactionType(TransactionType.REFUND)
                .transactionCode("RF-" + booking.getBookingCode())
                .paymentStatus(PaymentStatus.PENDING)
                .paymentTime(now)
                .build());
        }

        bookingRepository.findDetailedByBookingCode(booking.getBookingCode()).ifPresent(detailed -> {
            if (wasConfirmed && detailed.getCustomer() != null && StringUtils.hasText(detailed.getCustomer().getEmail())) {
                try {
                    emailService.sendCancellationEmail(detailed, refundEligible);
                } catch (Exception ex) {
                    log.warn("Không thể gửi email hủy đơn {}: {}", detailed.getBookingCode(), ex.getMessage());
                }
            }
            if (detailed.getBranch() != null) {
                try {
                    Map<String, Object> alert = new LinkedHashMap<>();
                    alert.put("type", "ONLINE_BOOKING_CANCELLED");
                    alert.put("bookingCode", detailed.getBookingCode());
                    alert.put("customerName", detailed.getCustomer() != null ? detailed.getCustomer().getFullName() : "Khách hàng");
                    alert.put("refundEligible", refundEligible);
                    alert.put("refundAmount", refundAmount);
                    alert.put("branchId", detailed.getBranch().getId());
                    alert.put("timestamp", now.toString());
                    roomRealtime.sendAfterCommit(
                        "/topic/branch/" + detailed.getBranch().getId() + "/notifications",
                        alert
                    );
                } catch (Exception ex) {
                    log.debug("Bỏ qua lỗi WebSocket hủy đơn {}: {}", detailed.getBookingCode(), ex.getMessage());
                }
            }
            boolean en = com.hotel.chain.service.I18nTextService.isCurrentLocaleEn();
            String userCancelMessage = wasConfirmed
                ? (refundEligible
                    ? (en
                        ? "Booking " + detailed.getBookingCode() + " has been cancelled. Advance payment of "
                            + refundAmount.longValue() + " VND is eligible for a 100% refund."
                        : "Đơn " + detailed.getBookingCode() + " đã được hủy. Khoản trả trước "
                            + refundAmount.longValue() + " đ đủ điều kiện hoàn 100%.")
                    : (en
                        ? "Booking " + detailed.getBookingCode() + " has been cancelled per request."
                        : "Đơn " + detailed.getBookingCode() + " đã hủy theo yêu cầu."))
                : (en
                    ? "Room selection " + detailed.getBookingCode() + " has been cancelled successfully."
                    : "Lựa chọn đặt phòng " + detailed.getBookingCode() + " đã được hủy thành công.");
            userNotificationService.notifyBookingEvent(
                detailed,
                "BOOKING_CANCELLED",
                en ? "Booking Cancelled" : "Đơn đặt phòng đã hủy",
                userCancelMessage
            );
        });

        boolean en = com.hotel.chain.service.I18nTextService.isCurrentLocaleEn();
        return paymentMapper.toCancelBookingResponse(
            booking,
            wasConfirmed,
            refundEligible,
            refundAmount,
            pointsRefunded,
            en
        );
    }

    private void markBookingsAsPaid(List<Booking> bookings, long orderCode, String reference) {
        LocalDateTime paidAt = LocalDateTime.now();
        String txCode = StringUtils.hasText(reference) ? reference : ("VQR-" + orderCode);

        for (Booking booking : bookings) {
            if (booking.getStatus() == BookingStatus.CONFIRMED || booking.getStatus() != BookingStatus.PENDING) {
                continue;
            }

            BigDecimal depositPaid = safeAmount(booking.getDepositAmount());
            Invoice invoice = findOrCreateInvoice(booking);
            BigDecimal invoiceTotal = safeAmount(invoice.getTotalAmount());
            if (invoiceTotal.compareTo(BigDecimal.ZERO) <= 0) {
                invoiceTotal = safeAmount(booking.getTotalAmount());
                invoice.setTotalAmount(invoiceTotal);
            }
            BigDecimal remaining = invoiceTotal.subtract(depositPaid).max(BigDecimal.ZERO);
            invoice.setDepositDeducted(depositPaid);
            invoice.setRemainingAmount(remaining);
            invoice.setStatus(remaining.compareTo(BigDecimal.ZERO) == 0 ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID);
            invoiceRepository.save(invoice);

            List<Payment> existingPending = paymentRepository.findByTransactionCodeOrderByIdAsc(String.valueOf(orderCode)).stream()
                .filter(p -> p.getInvoice() != null && p.getInvoice().getId().equals(invoice.getId()))
                .toList();

            if (!existingPending.isEmpty()) {
                for (Payment p : existingPending) {
                    p.setPaymentStatus(PaymentStatus.SUCCESS);
                    p.setPaymentTime(paidAt);
                    if (StringUtils.hasText(reference)) {
                        p.setTransactionCode(txCode);
                    }
                    paymentRepository.save(p);
                }
            } else {
                paymentRepository.save(Payment.builder()
                    .invoice(invoice)
                    .amount(depositPaid)
                    .paymentMethod(PaymentMethod.PAYOS)
                    .transactionType(TransactionType.DEPOSIT)
                    .transactionCode(txCode)
                    .paymentStatus(PaymentStatus.SUCCESS)
                    .paymentTime(paidAt)
                    .build());
            }

            booking.setStatus(BookingStatus.CONFIRMED);
            booking.setPaymentLocked(false);
            booking.setHoldExpiresAt(null);
            bookingRepository.save(booking);

            if (!booking.getCheckInDate().isAfter(paidAt.toLocalDate())
                && booking.getCheckOutDate().isAfter(paidAt.toLocalDate())) {
                for (BookingDetail detail : activeDetailsOf(booking)) {
                    Room room = detail.getRoom();
                    if (room.getStatus() == RoomStatus.AVAILABLE
                        && room.getCleaningStatus() == com.hotel.chain.entity.enums.CleaningStatus.CLEAN) {
                        roomRealtime.roomChanged(room, RoomStatus.RESERVED.name(), booking.getCustomer().getFullName());
                    }
                }
            }

            bookingRepository.findDetailedByBookingCode(booking.getBookingCode()).ifPresent(detailed -> {
                try {
                    if (detailed.getCustomer() != null && StringUtils.hasText(detailed.getCustomer().getEmail())) {
                        emailService.sendBookingConfirmationEmail(detailed);
                    }
                } catch (Exception ex) {
                    log.warn("Không thể gửi email xác nhận cho đơn {}: {}", detailed.getBookingCode(), ex.getMessage());
                }

                if (detailed.getBranch() != null) {
                    try {
                        Map<String, Object> alert = new LinkedHashMap<>();
                        alert.put("type", "ONLINE_BOOKING_CONFIRMED");
                        alert.put("bookingCode", detailed.getBookingCode());
                        alert.put("customerName", detailed.getCustomer() != null ? detailed.getCustomer().getFullName() : "Khách hàng");
                        alert.put("depositAmount", detailed.getDepositAmount());
                        alert.put("branchId", detailed.getBranch().getId());
                        alert.put("timestamp", paidAt.toString());
                        roomRealtime.sendAfterCommit(
                            "/topic/branch/" + detailed.getBranch().getId() + "/notifications",
                            alert
                        );
                    } catch (Exception ex) {
                        log.debug("Bỏ qua lỗi gửi STOMP WebSocket cho đơn {}: {}", detailed.getBookingCode(), ex.getMessage());
                    }
                }
                boolean en = com.hotel.chain.service.I18nTextService.isCurrentLocaleEn();
                userNotificationService.notifyBookingEvent(
                    detailed,
                    "BOOKING_CONFIRMED",
                    en ? "Booking Confirmed" : "Đặt phòng đã xác nhận",
                    en
                        ? "Booking " + detailed.getBookingCode() + " advance payment succeeded and is ready for your stay."
                        : "Đơn " + detailed.getBookingCode() + " đã thanh toán trước thành công và sẵn sàng đón tiếp."
                );
            });
        }
    }

    private void verifyAndAssignAvailableRoomsForPayment(List<Booking> pendingTargets) {
        Set<Long> claimedInBatch = new HashSet<>();

        for (Booking booking : pendingTargets) {
            List<BookingDetail> details = activeDetailsOf(booking);
            for (BookingDetail detail : details) {
                Room assigned = detail.getRoom();
                RoomType roomType = assigned.getRoomType();

                Set<Long> lockedRoomIds = new HashSet<>(
                    roomRepository.findBookedRoomIdsByRoomType(
                        roomType.getId(),
                        booking.getCheckInDate(),
                        booking.getCheckOutDate(),
                        ACTIVE_LOCK_STATUSES
                    )
                );

                boolean needsSwap = assigned.getStatus() == RoomStatus.MAINTENANCE
                    || lockedRoomIds.contains(assigned.getId())
                    || claimedInBatch.contains(assigned.getId());

                if (!needsSwap) {
                    claimedInBatch.add(assigned.getId());
                    continue;
                }

                List<Room> candidates = roomRepository.findOperationalRoomsByRoomTypeId(roomType.getId()).stream()
                    .filter(r -> !lockedRoomIds.contains(r.getId()))
                    .filter(r -> !claimedInBatch.contains(r.getId()))
                    .sorted(Comparator.comparing(Room::getFloorNum).thenComparing(Room::getRoomNumber))
                    .toList();

                if (candidates.isEmpty()) {
                    throw new RoomUnavailableException(
                        "Rất tiếc, hạng phòng " + roomType.getTypeName()
                            + " vừa được đặt hết trong khoảng ngày quý khách chọn. Quý khách vui lòng chọn lại hạng phòng hoặc ngày lưu trú phù hợp."
                    );
                }

                Room replacement = candidates.get(0);
                detail.setRoom(replacement);
                bookingDetailRepository.save(detail);
                claimedInBatch.add(replacement.getId());
            }
        }
    }

    private boolean hasUnifiedActivePaymentLock(List<Booking> pendingTargets, LocalDateTime now) {
        Long sharedOrderCode = pendingTargets.get(0).getPayosOrderCode();
        if (sharedOrderCode == null) {
            return false;
        }
        return pendingTargets.stream().allMatch(b ->
            Boolean.TRUE.equals(b.getPaymentLocked())
                && b.getHoldExpiresAt() != null
                && b.getHoldExpiresAt().isAfter(now)
                && sharedOrderCode.equals(b.getPayosOrderCode())
                && StringUtils.hasText(b.getPayosQrCode())
        );
    }

    private void clearPartialOldLocks(List<Booking> pendingTargets) {
        Set<Long> cancelledCodes = new HashSet<>();
        for (Booking b : pendingTargets) {
            if (b.getPayosOrderCode() != null && cancelledCodes.add(b.getPayosOrderCode())) {
                payosGatewayService.cancelPaymentLink(b.getPayosOrderCode(), "Khoi tao phien thanh toan moi");
                markPendingPaymentsFailed(b.getPayosOrderCode());
            }
            if (Boolean.TRUE.equals(b.getPaymentLocked()) || b.getPayosOrderCode() != null) {
                b.setPaymentLocked(false);
                b.setHoldExpiresAt(null);
                b.setPayosOrderCode(null);
                b.setPayosPaymentLinkId(null);
                b.setPayosCheckoutUrl(null);
                b.setPayosQrCode(null);
                bookingRepository.save(b);
            }
        }
    }

    private void markPendingPaymentsFailed(Long orderCode) {
        if (orderCode == null) {
            return;
        }
        List<Payment> payments = paymentRepository.findByTransactionCodeOrderByIdAsc(String.valueOf(orderCode));
        for (Payment p : payments) {
            if (p.getPaymentStatus() == PaymentStatus.PENDING) {
                p.setPaymentStatus(PaymentStatus.FAILED);
                paymentRepository.save(p);
            }
        }
    }

    private List<Booking> resolveBookingsForPayment(CreatePayosUrlRequest request) {
        LinkedHashSet<String> codes = new LinkedHashSet<>();
        if (request != null) {
            if (StringUtils.hasText(request.getBookingCode())) {
                codes.add(request.getBookingCode().trim());
            }
            if (request.getBookingCodes() != null) {
                request.getBookingCodes().stream().filter(StringUtils::hasText).map(String::trim).forEach(codes::add);
            }
            if (codes.isEmpty() && request.getBookingId() != null) {
                bookingRepository.findById(request.getBookingId())
                    .map(Booking::getBookingCode)
                    .ifPresent(codes::add);
            }
        }
        if (codes.isEmpty()) {
            return Collections.emptyList();
        }
        List<Booking> fetched = bookingRepository.findDetailedByBookingCodeIn(codes);
        Map<String, Booking> byCode = new LinkedHashMap<>();
        for (Booking b : fetched) {
            byCode.put(b.getBookingCode(), b);
        }
        List<Booking> ordered = new ArrayList<>();
        for (String c : codes) {
            if (byCode.containsKey(c)) {
                ordered.add(byCode.get(c));
            }
        }
        return ordered;
    }

    private List<Booking> loadTargetsByCodesOrOrder(String bookingCode, Long orderCode, List<String> bookingCodes) {
        LinkedHashSet<String> codes = new LinkedHashSet<>();
        if (StringUtils.hasText(bookingCode)) {
            codes.add(bookingCode.trim());
        }
        if (bookingCodes != null) {
            bookingCodes.stream().filter(StringUtils::hasText).map(String::trim).forEach(codes::add);
        }
        if (!codes.isEmpty()) {
            return bookingRepository.findDetailedByBookingCodeIn(codes);
        }
        if (orderCode != null) {
            return bookingRepository.findByPayosOrderCode(orderCode).stream()
                .map(b -> bookingRepository.findDetailedByBookingCode(b.getBookingCode()).orElse(b))
                .toList();
        }
        return Collections.emptyList();
    }

    private PayosPaymentResponseDTO buildPayosResponseFromLockedBookings(List<Booking> pendingTargets, LocalDateTime now) {
        Booking primary = pendingTargets.get(0);
        boolean liveConfigured = payosGatewayService.isLiveConfigured();
        PaymentMapper.GatewayDetails gatewayDetails = new PaymentMapper.GatewayDetails(
            primary.getPayosOrderCode(),
            primary.getPayosPaymentLinkId(),
            primary.getPayosCheckoutUrl(),
            primary.getPayosQrCode(),
            !liveConfigured,
            "970407",
            liveConfigured ? "" : "190368689999",
            "UTEHOTEL COLLECTION",
            "TT " + primary.getBookingCode().replace("-", "")
        );
        return paymentMapper.toPendingPayosResponse(
            pendingTargets,
            toBookedRoomItems(pendingTargets),
            gatewayDetails,
            primary.getHoldExpiresAt(),
            payosHoldMinutes,
            now
        );
    }

    private PayosPaymentResponseDTO buildAlreadyPaidResponse(List<Booking> targets) {
        return paymentMapper.toAlreadyPaidPayosResponse(
            targets,
            toBookedRoomItems(targets),
            !payosGatewayService.isLiveConfigured()
        );
    }

    private PayosPaymentResponseDTO buildExpiredOrUnavailableResponse(List<Booking> targets) {
        return paymentMapper.toExpiredPayosResponse(targets, !payosGatewayService.isLiveConfigured());
    }

    private BookingStatusResponseDTO buildStatusResponse(List<Booking> targets, Booking primary) {
        return paymentMapper.toBookingStatusResponse(targets, primary, LocalDateTime.now());
    }

    private void validateBookingOwnership(
        Booking booking,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    ) {
        Account ownerAccount = booking.getCustomer() != null ? booking.getCustomer().getAccount() : null;
        if (ownerAccount != null && authenticatedAccountId != null
            && !ownerAccount.getId().equals(authenticatedAccountId)) {
            throw new IllegalStateException("Bạn không có quyền truy cập phiên thanh toán của tài khoản khác.");
        }
        if (ownerAccount != null && authenticatedAccountId == null) {
            throw new IllegalStateException("Vui lòng đăng nhập tài khoản thành viên sở hữu đơn để thực hiện thanh toán.");
        }
        if (ownerAccount == null
            && (allowedGuestBookingCodes == null || !allowedGuestBookingCodes.contains(booking.getBookingCode()))) {
            throw new IllegalStateException("Phiên trình duyệt hiện tại không có quyền thao tác trên đơn đặt phòng này.");
        }
    }

    private String resolveSafeCallbackUrl(String requestedUrl, String defaultFallbackUrl) {
        if (!StringUtils.hasText(requestedUrl)) {
            return defaultFallbackUrl;
        }
        String candidate = requestedUrl.trim();
        try {
            URI parsed = URI.create(candidate);
            if (parsed.getHost() == null) {
                if (candidate.startsWith("/booking/")) {
                    return extractOrigin(defaultFallbackUrl) + candidate;
                }
                return defaultFallbackUrl;
            }
            String scheme = parsed.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                return defaultFallbackUrl;
            }
            String path = parsed.getPath();
            if (path == null || !path.startsWith("/booking/")) {
                return defaultFallbackUrl;
            }
            if (isTrustedHost(parsed.getHost(), defaultFallbackUrl)) {
                return candidate;
            }
        } catch (IllegalArgumentException ignored) {
        }
        return defaultFallbackUrl;
    }

    private boolean isTrustedHost(String candidateHost, String defaultFallbackUrl) {
        if (!StringUtils.hasText(candidateHost)) {
            return false;
        }
        String lowerHost = candidateHost.toLowerCase(Locale.ROOT);
        try {
            URI baseUri = URI.create(defaultBaseUrl);
            if (baseUri.getHost() != null && lowerHost.equalsIgnoreCase(baseUri.getHost())) {
                return true;
            }
        } catch (IllegalArgumentException ignored) {
        }
        try {
            URI fallbackUri = URI.create(defaultFallbackUrl);
            if (fallbackUri.getHost() != null && lowerHost.equalsIgnoreCase(fallbackUri.getHost())) {
                return true;
            }
        } catch (IllegalArgumentException ignored) {
        }
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            String serverName = attrs.getRequest().getServerName();
            if (StringUtils.hasText(serverName) && lowerHost.equalsIgnoreCase(serverName)) {
                return true;
            }
        }
        return false;
    }

    private String extractOrigin(String url) {
        try {
            URI uri = URI.create(url);
            if (uri.getScheme() != null && uri.getHost() != null) {
                return uri.getScheme() + "://" + uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
            }
        } catch (IllegalArgumentException ignored) {
        }
        return defaultBaseUrl;
    }

    private boolean isWebhookSuccess(PayosWebhookPayload payload) {
        String topCode = payload.getCode();
        Object dataCodeObj = payload.getData().get("code");
        String dataCode = dataCodeObj != null ? String.valueOf(dataCodeObj) : null;
        boolean codeOk = "00".equals(topCode) || (topCode == null && "00".equals(dataCode))
            || Boolean.TRUE.equals(payload.getSuccess());
        if (!codeOk) {
            return false;
        }
        return dataCode == null || "00".equals(dataCode);
    }

    private Invoice findOrCreateInvoice(Booking booking) {
        return invoiceRepository.findByBookingId(booking.getId()).orElseGet(() -> {
            BigDecimal discount = safeAmount(booking.getTierDiscountAmount()).add(safeAmount(booking.getPointsDiscountAmount()));
            BigDecimal serviceCharge = serviceUsageRepository.findDetailedByBookingId(booking.getId()).stream()
                .map(u -> safeAmount(u.getTotalPrice()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal serviceCreditApplied = serviceCharge.min(safeAmount(booking.getServiceCreditGranted()));
            BigDecimal total = safeAmount(booking.getTotalAmount());
            BigDecimal grossRoomCharge = total
                .add(discount)
                .add(serviceCreditApplied)
                .subtract(serviceCharge)
                .max(BigDecimal.ZERO);
            return invoiceRepository.save(Invoice.builder()
                .invoiceNumber("INV-" + booking.getBookingCode())
                .booking(booking)
                .roomCharge(grossRoomCharge)
                .serviceCharge(serviceCharge)
                .discountAmount(discount)
                .serviceCreditApplied(serviceCreditApplied)
                .depositDeducted(BigDecimal.ZERO)
                .totalAmount(total)
                .remainingAmount(total)
                .status(InvoiceStatus.UNPAID)
                .build());
        });
    }

    private List<BookingDetail> activeDetailsOf(Booking booking) {
        if (booking.getBookingDetails() != null && !booking.getBookingDetails().isEmpty()) {
            return booking.getBookingDetails().stream()
                .filter(d -> !"CANCELLED".equalsIgnoreCase(d.getStatus()))
                .toList();
        }
        return bookingDetailRepository.findByBookingId(booking.getId()).stream()
            .filter(d -> !"CANCELLED".equalsIgnoreCase(d.getStatus()))
            .toList();
    }

    private List<BookedRoomItemDTO> toBookedRoomItems(List<Booking> bookings) {
        if (bookings == null || bookings.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, List<BookingDetail>> detailsByBookingId = new LinkedHashMap<>();
        Set<Long> rtIdSet = new LinkedHashSet<>();
        for (Booking booking : bookings) {
            List<BookingDetail> active = activeDetailsOf(booking);
            detailsByBookingId.put(booking.getId(), active);
            for (BookingDetail detail : active) {
                rtIdSet.add(detail.getRoom().getRoomType().getId());
            }
        }
        Map<Long, String> primaryImageByRoomType = new HashMap<>();
        if (!rtIdSet.isEmpty()) {
            roomImageRepository.findByRoomTypeIdInOrderByDisplayOrderAscIdAsc(new ArrayList<>(rtIdSet))
                .forEach(img -> primaryImageByRoomType.putIfAbsent(img.getRoomType().getId(), img.getImageUrl()));
        }
        return bookingMapper.toBookedRoomItems(bookings, detailsByBookingId, primaryImageByRoomType);
    }

    private long generateUniqueOrderCode() {
        long base = (System.currentTimeMillis() / 1000L) * 1000L;
        long candidate = base + ThreadLocalRandom.current().nextInt(100, 999);
        while (!bookingRepository.findByPayosOrderCode(candidate).isEmpty()) {
            candidate++;
        }
        return candidate;
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
