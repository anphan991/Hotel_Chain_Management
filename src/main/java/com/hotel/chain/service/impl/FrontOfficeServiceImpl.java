package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.WalkInBookingRequest;
import com.hotel.chain.dto.response.AvailableRoomDTO;
import com.hotel.chain.dto.response.ReceptionBookingDTO;
import com.hotel.chain.dto.response.ReceptionDashboardDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.entity.enums.TransactionType;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.exception.FrontOfficeOperationException;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.service.FrontOfficeService;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.RoomRealtimeService;
import com.hotel.chain.service.UserNotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class FrontOfficeServiceImpl implements FrontOfficeService {

    private static final EnumSet<BookingStatus> ACTIVE_BOOKING_STATUSES = EnumSet.of(
        BookingStatus.PENDING,
        BookingStatus.CONFIRMED,
        BookingStatus.CHECKED_IN
    );

    private final BookingRepository bookingRepository;
    private final BookingDetailRepository bookingDetailRepository;
    private final CustomerRepository customerRepository;
    private final RoomRepository roomRepository;
    private final AccountRepository accountRepository;
    private final HotelBranchRepository branchRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final MembershipService membershipService;
    private final UserNotificationService userNotificationService;
    private final RoomRealtimeService realtime;

    public FrontOfficeServiceImpl(
        BookingRepository bookingRepository,
        BookingDetailRepository bookingDetailRepository,
        CustomerRepository customerRepository,
        RoomRepository roomRepository,
        AccountRepository accountRepository,
        HotelBranchRepository branchRepository,
        InvoiceRepository invoiceRepository,
        PaymentRepository paymentRepository,
        MembershipService membershipService,
        UserNotificationService userNotificationService,
        RoomRealtimeService realtime
    ) {
        this.bookingRepository = bookingRepository;
        this.bookingDetailRepository = bookingDetailRepository;
        this.customerRepository = customerRepository;
        this.roomRepository = roomRepository;
        this.accountRepository = accountRepository;
        this.branchRepository = branchRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.membershipService = membershipService;
        this.userNotificationService = userNotificationService;
        this.realtime = realtime;
    }

    @Transactional(readOnly = true)
    @Override
    public String getBranchName(Long branchId) {
        return getBranch(branchId).getBranchName();
    }

    @Transactional(readOnly = true)
    @Override
    public ReceptionDashboardDTO getDashboard(Long branchId) {
        requireBranchId(branchId);
        LocalDate today = LocalDate.now();
        EnumSet<BookingStatus> expectedArrivals = EnumSet.of(
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED
        );
        EnumSet<BookingStatus> expectedDepartures = EnumSet.of(BookingStatus.CHECKED_IN);

        return new ReceptionDashboardDTO(
            today,
            bookingRepository.countByBranchIdAndCheckInDateAndStatusIn(branchId, today, expectedArrivals),
            bookingRepository.countByBranchIdAndCheckOutDateAndStatusIn(branchId, today, expectedDepartures),
            bookingRepository.countByBranchIdAndStatus(branchId, BookingStatus.CHECKED_IN),
            roomRepository.countByBranchIdAndStatus(branchId, RoomStatus.AVAILABLE),
            roomRepository.countByBranchIdAndStatus(branchId, RoomStatus.RESERVED)
        );
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ReceptionBookingDTO> searchBookings(
        Long branchId,
        LocalDate arrivalDate,
        BookingStatus status,
        String keyword,
        int page,
        int size
    ) {
        requireBranchId(branchId);
        // Always bind a String value. PostgreSQL can infer a null parameter in the
        // case-insensitive search expression as bytea, which makes LOWER fail.
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : "";
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 5), 50);

        return bookingRepository.searchReceptionBookings(
            branchId,
            arrivalDate != null,
            arrivalDate,
            status != null,
            status,
            normalizedKeyword,
            PageRequest.of(safePage, safeSize)
        ).map(this::toReceptionBookingDTO);
    }

    @Transactional(readOnly = true)
    @Override
    public List<AvailableRoomDTO> findAvailableRooms(Long branchId, LocalDate checkIn, LocalDate checkOut) {
        validateStayDates(checkIn, checkOut);
        requireBranchId(branchId);

        HashSet<Long> bookedRoomIds = new HashSet<>(roomRepository.findBookedRoomIds(
            branchId,
            checkIn,
            checkOut,
            ACTIVE_BOOKING_STATUSES
        ));

        return roomRepository.findByBranchIdAndStatus(branchId, RoomStatus.AVAILABLE).stream()
            .filter(room -> room.getCleaningStatus() == CleaningStatus.CLEAN)
            .filter(room -> !bookedRoomIds.contains(room.getId()))
            .sorted(Comparator
                .comparing(Room::getFloorNum)
                .thenComparing(Room::getRoomNumber))
            .map(room -> new AvailableRoomDTO(
                room.getId(),
                room.getRoomNumber(),
                room.getFloorNum(),
                room.getRoomType().getTypeName(),
                room.getRoomType().getMaxCapacity(),
                room.getRoomType().getBasePrice()
            ))
            .toList();
    }

    @Transactional
    @Override
    public String createWalkInBooking(Long branchId, Long staffAccountId, WalkInBookingRequest request) {
        validateStayDates(request.getCheckInDate(), request.getCheckOutDate());
        requireBranchId(branchId);

        Account staff = accountRepository.findById(staffAccountId)
            .orElseThrow(() -> new FrontOfficeOperationException("Không tìm thấy tài khoản lễ tân đang đăng nhập."));
        if (staff.getBranch() == null || !branchId.equals(staff.getBranch().getId())) {
            throw new FrontOfficeOperationException("Tài khoản lễ tân chưa được gán đúng chi nhánh.");
        }

        Room room = roomRepository.findByIdAndBranchIdForUpdate(request.getRoomId(), branchId)
            .orElseThrow(() -> new FrontOfficeOperationException("Phòng đã chọn không thuộc chi nhánh hiện tại."));

        if (room.getStatus() != RoomStatus.AVAILABLE || room.getCleaningStatus() != CleaningStatus.CLEAN) {
            throw new FrontOfficeOperationException("Phòng vừa được cập nhật và không còn sẵn sàng. Vui lòng chọn phòng khác.");
        }

        boolean overlaps = roomRepository.findBookedRoomIds(
            branchId,
            request.getCheckInDate(),
            request.getCheckOutDate(),
            ACTIVE_BOOKING_STATUSES
        ).contains(room.getId());
        if (overlaps) {
            throw new FrontOfficeOperationException("Phòng đã có đơn trùng khoảng ngày lưu trú. Vui lòng chọn phòng khác.");
        }

        long nights = ChronoUnit.DAYS.between(request.getCheckInDate(), request.getCheckOutDate());
        BigDecimal totalAmount = room.getRoomType().getBasePrice().multiply(BigDecimal.valueOf(nights));
        BigDecimal depositAmount = Optional.ofNullable(request.getDepositAmount()).orElse(BigDecimal.ZERO);
        if (depositAmount.compareTo(totalAmount) > 0) {
            throw new FrontOfficeOperationException("Tiền cọc không được lớn hơn tổng tiền phòng dự kiến.");
        }

        Customer customer = resolveWalkInCustomer(request);
        HotelBranch branch = getBranch(branchId);

        String paymentNote = "Phương thức thu cọc: " + request.getPaymentMethod().name();
        String notes = StringUtils.hasText(request.getNotes())
            ? paymentNote + System.lineSeparator() + request.getNotes().trim()
            : paymentNote;

        Booking booking = bookingRepository.save(Booking.builder()
            .bookingCode(generateBookingCode())
            .branch(branch)
            .customer(customer)
            .createdByStaff(staff)
            .bookingChannel("DIRECT")
            .checkInDate(request.getCheckInDate())
            .checkOutDate(request.getCheckOutDate())
            .totalAmount(totalAmount)
            .depositAmount(depositAmount)
            .status(BookingStatus.CONFIRMED)
            .notes(notes)
            .build());

        bookingDetailRepository.save(BookingDetail.builder()
            .booking(booking)
            .room(room)
            .pricePerNight(room.getRoomType().getBasePrice())
            .numGuests(1)
            .status("BOOKED")
            .build());

        Invoice invoice = invoiceRepository.save(Invoice.builder()
            .invoiceNumber("INV-" + booking.getBookingCode())
            .booking(booking)
            .roomCharge(totalAmount)
            .depositDeducted(depositAmount)
            .totalAmount(totalAmount)
            .remainingAmount(totalAmount.subtract(depositAmount))
            .status(depositAmount.compareTo(totalAmount) == 0 ? InvoiceStatus.PAID
                : (depositAmount.signum() > 0 ? InvoiceStatus.PARTIALLY_PAID : InvoiceStatus.UNPAID))
            .build());
        if (depositAmount.signum() > 0) {
            paymentRepository.save(Payment.builder()
                .invoice(invoice)
                .amount(depositAmount)
                .paymentMethod(request.getPaymentMethod())
                .transactionType(TransactionType.DEPOSIT)
                .paymentStatus(PaymentStatus.SUCCESS)
                .receivedByStaff(staff)
                .build());
        }

        room.setStatus(RoomStatus.RESERVED);
        roomRepository.save(room);
        realtime.roomChanged(room, customer.getFullName());
        return booking.getBookingCode();
    }

    private Customer resolveWalkInCustomer(WalkInBookingRequest request) {
        String identityCard = request.getIdentityCard().trim().toUpperCase(Locale.ROOT);
        String phone = request.getPhone().trim();
        String suppliedEmail = StringUtils.hasText(request.getEmail())
            ? request.getEmail().trim().toLowerCase(Locale.ROOT)
            : null;

        // Phone numbers are not unique: a guest may share one with another customer.
        // The verified identity document is the safe key for a walk-in profile.
        Customer customer = customerRepository.findByIdentityCard(identityCard).orElseGet(Customer::new);
        customer.setFullName(request.getFullName().trim());
        customer.setIdentityCard(identityCard);
        customer.setPhone(phone);
        if (suppliedEmail != null) {
            customer.setEmail(suppliedEmail);
        } else if (!StringUtils.hasText(customer.getEmail())) {
            customer.setEmail("walkin-" + UUID.randomUUID().toString().substring(0, 12) + "@guest.utehotel.local");
        }
        if (customer.getVipRank() == null) {
            customer.setVipRank(VipRank.STANDARD);
        }
        return customerRepository.save(customer);
    }

    @Transactional
    @Override
    public Booking applyServiceCreditAndCompleteStay(Long bookingId, BigDecimal additionalServiceCharge) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new FrontOfficeOperationException("Không tìm thấy đơn đặt phòng để tất toán."));
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new FrontOfficeOperationException("Không thể tất toán đơn đặt phòng đã hủy.");
        }

        BigDecimal serviceCharge = additionalServiceCharge != null && additionalServiceCharge.compareTo(BigDecimal.ZERO) > 0
            ? additionalServiceCharge
            : BigDecimal.ZERO;
        BigDecimal creditLimit = safeAmount(booking.getServiceCreditGranted());
        BigDecimal appliedCredit = serviceCharge.min(creditLimit);

        Invoice invoice = invoiceRepository.findByBookingId(booking.getId())
            .orElseGet(() -> Invoice.builder()
                .invoiceNumber("INV-" + booking.getBookingCode())
                .booking(booking)
                .roomCharge(safeAmount(booking.getTotalAmount())
                    .add(safeAmount(booking.getTierDiscountAmount()))
                    .add(safeAmount(booking.getPointsDiscountAmount())))
                .depositDeducted(safeAmount(booking.getDepositAmount()))
                .build());

        BigDecimal roomCharge = safeAmount(invoice.getRoomCharge());
        if (roomCharge.compareTo(BigDecimal.ZERO) <= 0) {
            roomCharge = safeAmount(booking.getTotalAmount())
                .add(safeAmount(booking.getTierDiscountAmount()))
                .add(safeAmount(booking.getPointsDiscountAmount()));
            invoice.setRoomCharge(roomCharge);
        }

        BigDecimal roomDiscount = safeAmount(booking.getTierDiscountAmount())
            .add(safeAmount(booking.getPointsDiscountAmount()));
        if (roomDiscount.compareTo(BigDecimal.ZERO) == 0 && safeAmount(invoice.getDiscountAmount()).compareTo(BigDecimal.ZERO) > 0) {
            roomDiscount = safeAmount(invoice.getDiscountAmount())
                .subtract(safeAmount(invoice.getServiceCreditApplied()))
                .max(BigDecimal.ZERO);
        }

        invoice.setServiceCharge(serviceCharge);
        invoice.setServiceCreditApplied(appliedCredit);
        invoice.setDiscountAmount(roomDiscount);

        BigDecimal finalTotal = roomCharge.add(serviceCharge)
            .subtract(roomDiscount)
            .subtract(appliedCredit)
            .max(BigDecimal.ZERO);
        if (safeAmount(invoice.getDepositDeducted()).compareTo(BigDecimal.ZERO) == 0) {
            invoice.setDepositDeducted(safeAmount(booking.getDepositAmount()));
        }
        invoice.setTotalAmount(finalTotal);
        invoice.setRemainingAmount(BigDecimal.ZERO);
        invoice.setStatus(InvoiceStatus.PAID);
        if (invoice.getClosedAt() == null) {
            invoice.setClosedAt(LocalDateTime.now());
        }
        invoiceRepository.save(invoice);

        booking.setStatus(BookingStatus.CHECKED_OUT);
        bookingRepository.save(booking);

        membershipService.awardLoyaltyAndUpgradeTier(booking, finalTotal);
        boolean en = I18nTextService.isCurrentLocaleEn();
        userNotificationService.notifyBookingEvent(
            booking,
            "BOOKING_CHECKED_OUT",
            en ? "Check-out Completed" : "Hoàn tất trả phòng",
            en
                ? "Booking " + booking.getBookingCode() + " has been settled. We invite you to share a review of your stay!"
                : "Đơn " + booking.getBookingCode() + " đã hoàn tất thanh toán. Kính mời quý khách gửi đánh giá trải nghiệm!"
        );
        return booking;
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private ReceptionBookingDTO toReceptionBookingDTO(Booking booking) {
        BookingDetail detail = booking.getBookingDetails().stream().findFirst().orElse(null);
        String roomNumber = detail != null ? detail.getRoom().getRoomNumber() : "Chưa gán";
        String roomTypeName = detail != null ? detail.getRoom().getRoomType().getTypeName() : "Chưa xác định";
        VipRank effectiveRank = booking.getAppliedVipRank() != null
            ? booking.getAppliedVipRank()
            : (booking.getCustomer().getVipRank() != null ? booking.getCustomer().getVipRank() : VipRank.STANDARD);
        BigDecimal creditGranted = safeAmount(booking.getServiceCreditGranted());
        int flexHours = booking.getFlexibleHoursGranted() != null ? booking.getFlexibleHoursGranted() : 0;
        String requestedPerks = StringUtils.hasText(booking.getRequestedPerks())
            ? booking.getRequestedPerks()
            : "Tiêu chuẩn";

        return new ReceptionBookingDTO(
            booking.getId(),
            booking.getBookingCode(),
            booking.getCustomer().getFullName(),
            booking.getCustomer().getPhone(),
            roomNumber,
            roomTypeName,
            booking.getCheckInDate(),
            booking.getCheckOutDate(),
            booking.getDepositAmount(),
            booking.getStatus(),
            statusLabel(booking.getStatus()),
            statusClass(booking.getStatus()),
            effectiveRank.name(),
            creditGranted,
            flexHours,
            requestedPerks
        );
    }

    private String generateBookingCode() {
        String code;
        do {
            code = "WI-" + LocalDate.now().toString().replace("-", "") + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        } while (bookingRepository.existsByBookingCode(code));
        return code;
    }

    private HotelBranch getBranch(Long branchId) {
        requireBranchId(branchId);
        return branchRepository.findById(branchId)
            .orElseThrow(() -> new FrontOfficeOperationException("Không tìm thấy chi nhánh của tài khoản hiện tại."));
    }

    private void requireBranchId(Long branchId) {
        if (branchId == null) {
            throw new FrontOfficeOperationException("Tài khoản chưa được gán vào chi nhánh để sử dụng Bàn lễ tân.");
        }
    }

    private void validateStayDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new FrontOfficeOperationException("Vui lòng chọn đầy đủ ngày nhận và trả phòng.");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new FrontOfficeOperationException("Ngày nhận phòng không được nằm trong quá khứ.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new FrontOfficeOperationException("Ngày trả phòng phải sau ngày nhận phòng.");
        }
    }

    private String statusLabel(BookingStatus status) {
        return switch (status) {
            case PENDING -> "Chờ xác nhận";
            case CONFIRMED -> "Đã xác nhận";
            case CHECKED_IN -> "Đã nhận phòng";
            case CHECKED_OUT -> "Đã trả phòng";
            case CANCELLED -> "Đã hủy";
        };
    }

    private String statusClass(BookingStatus status) {
        return switch (status) {
            case PENDING -> "status-pending";
            case CONFIRMED -> "status-confirmed";
            case CHECKED_IN -> "status-checked-in";
            case CHECKED_OUT -> "status-checked-out";
            case CANCELLED -> "status-cancelled";
        };
    }
}
