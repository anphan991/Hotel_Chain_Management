package com.hotel.chain.service;

import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.*;
import com.hotel.chain.exception.FrontOfficeOperationException;
import com.hotel.chain.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class FrontOfficeWorkflowService {
    private static final EnumSet<BookingStatus> ACTIVE_STATUSES = EnumSet.of(
        BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN);

    private final BookingRepository bookings;
    private final BookingDetailRepository details;
    private final RoomRepository rooms;
    private final CustomerRepository customers;
    private final AccountRepository accounts;
    private final HotelServiceRepository services;
    private final ServiceUsageRepository usages;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final MembershipService membership;
    private final UserNotificationService userNotificationService;
    private final RoomRealtimeService realtime;
    private final BigDecimal vatPercent;

    public FrontOfficeWorkflowService(
        BookingRepository bookings, BookingDetailRepository details, RoomRepository rooms,
        CustomerRepository customers, AccountRepository accounts, HotelServiceRepository services,
        ServiceUsageRepository usages, InvoiceRepository invoices, PaymentRepository payments,
        MembershipService membership, UserNotificationService userNotificationService,
        RoomRealtimeService realtime,
        @Value("${app.invoice.vat-percent:8}") BigDecimal vatPercent
    ) {
        this.bookings = bookings;
        this.details = details;
        this.rooms = rooms;
        this.customers = customers;
        this.accounts = accounts;
        this.services = services;
        this.usages = usages;
        this.invoices = invoices;
        this.payments = payments;
        this.membership = membership;
        this.userNotificationService = userNotificationService;
        this.realtime = realtime;
        this.vatPercent = vatPercent;
    }

    public record RoomChoice(Long id, String number, Integer floor) { }
    public record CheckInLine(Long detailId, String roomType, String assignedRoom,
                              Long assignedRoomId, List<RoomChoice> choices) { }
    public record CheckInView(Long bookingId, String bookingCode, String customerName,
                              String customerPhone, String identityCard, LocalDate checkInDate,
                              LocalDate checkOutDate, BigDecimal deposit, List<CheckInLine> lines) { }
    public record OccupiedRoom(Long detailId, Long bookingId, String bookingCode,
                               String roomNumber, String customerName) { }
    public record ServiceChoice(Long id, String name, String unit, BigDecimal price) { }
    public record UsageLine(String roomNumber, String serviceName, String unit,
                            Integer quantity, BigDecimal unitPrice, BigDecimal total,
                            LocalDateTime usedAt) { }
    public record ServiceRecordView(List<OccupiedRoom> occupiedRooms, Long selectedDetailId,
                                    List<ServiceChoice> services, List<UsageLine> usages) { }
    public record ChargeLine(Long detailId, String roomNumber, String roomType, long nights,
                             BigDecimal rate, BigDecimal total) { }
    public record SettlementView(Long bookingId, String bookingCode, String customerName,
                                 String customerPhone, String identityCard, String branchName,
                                 String branchAddress, LocalDate checkInDate, LocalDate checkOutDate,
                                 List<ChargeLine> rooms, List<UsageLine> usages,
                                 BigDecimal roomCharge, BigDecimal serviceCharge,
                                 BigDecimal roomDiscount, BigDecimal serviceCredit,
                                 BigDecimal total, BigDecimal deposit, BigDecimal due) { }
    public record PrintView(SettlementView settlement, String invoiceNumber,
                            LocalDateTime closedAt, BigDecimal vatPercent,
                            BigDecimal netBeforeVat, BigDecimal vatAmount,
                            String paymentMethod) { }

    @Transactional(readOnly = true)
    public CheckInView checkInView(Long branchId, Long bookingId) {
        Booking booking = branchBooking(branchId, bookingId);
        requireStatus(booking, BookingStatus.CONFIRMED, "Đơn chưa được xác nhận hoặc đã nhận phòng.");
        List<BookingDetail> bookingDetails = activeDetails(booking);
        Set<Long> ownRoomIds = bookingDetails.stream().map(d -> d.getRoom().getId()).collect(Collectors.toSet());
        Set<Long> otherBooked = new HashSet<>(rooms.findBookedRoomIdsExcludingBooking(
            branchId, bookingId, booking.getCheckInDate(), booking.getCheckOutDate(), ACTIVE_STATUSES));
        List<Room> branchRooms = rooms.findByBranchIdWithRoomType(branchId);
        List<CheckInLine> lines = bookingDetails.stream().map(detail -> {
            List<RoomChoice> choices = branchRooms.stream()
                .filter(r -> r.getRoomType().getId().equals(detail.getRoom().getRoomType().getId()))
                .filter(r -> r.getCleaningStatus() == CleaningStatus.CLEAN)
                .filter(r -> !otherBooked.contains(r.getId()))
                .filter(r -> r.getStatus() == RoomStatus.AVAILABLE
                    || (r.getStatus() == RoomStatus.RESERVED && ownRoomIds.contains(r.getId())))
                .map(r -> new RoomChoice(r.getId(), r.getRoomNumber(), r.getFloorNum())).toList();
            return new CheckInLine(detail.getId(), detail.getRoom().getRoomType().getTypeName(),
                detail.getRoom().getRoomNumber(), detail.getRoom().getId(), choices);
        }).toList();
        return new CheckInView(booking.getId(), booking.getBookingCode(),
            booking.getCustomer().getFullName(), booking.getCustomer().getPhone(),
            booking.getCustomer().getIdentityCard(), booking.getCheckInDate(), booking.getCheckOutDate(),
            safe(booking.getDepositAmount()), lines);
    }

    @Transactional
    public void checkIn(Long branchId, Long bookingId, Long staffId, String identityCard,
                        Map<Long, Long> roomAssignments) {
        Booking booking = lockedBranchBooking(branchId, bookingId);
        requireStatus(booking, BookingStatus.CONFIRMED, "Đơn chưa được xác nhận hoặc đã nhận phòng.");
        String verified = StringUtils.hasText(identityCard) ? identityCard.trim().toUpperCase(Locale.ROOT) : "";
        if (verified.isEmpty() || verified.length() > 25) {
            throw new FrontOfficeOperationException("Vui lòng nhập CCCD/Hộ chiếu hợp lệ (tối đa 25 ký tự).");
        }
        branchStaff(branchId, staffId);
        Customer customer = booking.getCustomer();
        if (StringUtils.hasText(customer.getIdentityCard())
            && !verified.equalsIgnoreCase(customer.getIdentityCard().trim())) {
            throw new FrontOfficeOperationException("CCCD/Hộ chiếu không khớp hồ sơ khách. Vui lòng đối chiếu lại.");
        }
        if (!StringUtils.hasText(customer.getIdentityCard())) {
            customers.findByIdentityCard(verified).ifPresent(existing -> {
                if (!existing.getId().equals(customer.getId())) {
                    throw new FrontOfficeOperationException("CCCD/Hộ chiếu đã thuộc hồ sơ khách khác.");
                }
            });
            customer.setIdentityCard(verified);
            customers.save(customer);
        }

        List<BookingDetail> bookingDetails = activeDetails(booking);
        if (roomAssignments == null || roomAssignments.containsKey(null) || roomAssignments.containsValue(null)
            || roomAssignments.size() != bookingDetails.size()
            || new HashSet<>(roomAssignments.values()).size() != bookingDetails.size()) {
            throw new FrontOfficeOperationException("Mỗi hạng phòng phải được gán một phòng vật lý riêng.");
        }
        Set<Long> ownRoomIds = bookingDetails.stream().map(d -> d.getRoom().getId()).collect(Collectors.toSet());
        Set<Long> allIds = new HashSet<>(ownRoomIds);
        allIds.addAll(roomAssignments.values());
        Map<Long, Room> lockedRooms = new HashMap<>();
        allIds.stream().sorted().forEach(id -> lockedRooms.put(id, rooms.findByIdAndBranchIdForUpdate(id, branchId)
            .orElseThrow(() -> new FrontOfficeOperationException("Phòng được chọn không thuộc chi nhánh hiện tại."))));
        Set<Long> otherBooked = new HashSet<>(rooms.findBookedRoomIdsExcludingBooking(
            branchId, bookingId, booking.getCheckInDate(), booking.getCheckOutDate(), ACTIVE_STATUSES));

        for (BookingDetail detail : bookingDetails) {
            Room chosen = lockedRooms.get(roomAssignments.get(detail.getId()));
            if (chosen == null || !chosen.getRoomType().getId().equals(detail.getRoom().getRoomType().getId())
                || chosen.getCleaningStatus() != CleaningStatus.CLEAN || otherBooked.contains(chosen.getId())
                || !(chosen.getStatus() == RoomStatus.AVAILABLE
                     || (chosen.getStatus() == RoomStatus.RESERVED && ownRoomIds.contains(chosen.getId())))) {
                throw new FrontOfficeOperationException("Phòng vừa chọn không còn sạch, khả dụng hoặc không đúng hạng.");
            }
        }
        LocalDateTime now = LocalDateTime.now();
        for (BookingDetail detail : bookingDetails) {
            Room chosen = lockedRooms.get(roomAssignments.get(detail.getId()));
            detail.setRoom(chosen);
            detail.setActualCheckIn(now);
            detail.setStatus("CHECKED_IN");
            details.save(detail);
            chosen.setStatus(RoomStatus.OCCUPIED);
            rooms.save(chosen);
            realtime.roomChanged(chosen, booking.getCustomer().getFullName());
        }
        Set<Long> futureBooked = new HashSet<>(rooms.findFutureBookedRoomIdsExcludingBooking(
            branchId, bookingId, ACTIVE_STATUSES));
        for (Long oldRoomId : ownRoomIds) {
            if (!roomAssignments.containsValue(oldRoomId)) {
                Room old = lockedRooms.get(oldRoomId);
                old.setStatus(futureBooked.contains(oldRoomId) ? RoomStatus.RESERVED : RoomStatus.AVAILABLE);
                rooms.save(old);
                realtime.roomChanged(old, null);
            }
        }
        booking.setStatus(BookingStatus.CHECKED_IN);
        bookings.save(booking);
        boolean enCheckIn = I18nTextService.isCurrentLocaleEn();
        userNotificationService.notifyBookingEvent(
            booking,
            "BOOKING_CHECKED_IN",
            enCheckIn ? "Checked In" : "Nhận phòng thành công",
            enCheckIn
                ? "You are checked in for booking " + booking.getBookingCode() + ". Enjoy a wonderful stay!"
                : "Quý khách đã nhận phòng cho đơn " + booking.getBookingCode() + ". Chúc quý khách kỳ nghỉ trọn vẹn!"
        );
    }

    @Transactional(readOnly = true)
    public ServiceRecordView serviceRecordView(Long branchId, Long selectedDetailId) {
        requireBranch(branchId);
        List<OccupiedRoom> occupied = bookings.findByBranchIdAndStatus(branchId, BookingStatus.CHECKED_IN)
            .stream().flatMap(b -> activeDetails(b).stream()
                .filter(d -> "CHECKED_IN".equals(d.getStatus()))
                .map(d -> new OccupiedRoom(d.getId(), b.getId(), b.getBookingCode(),
                    d.getRoom().getRoomNumber(), b.getCustomer().getFullName())))
            .sorted(Comparator.comparing(OccupiedRoom::roomNumber)).toList();
        Long selected = selectedDetailId == null && !occupied.isEmpty() ? occupied.get(0).detailId() : selectedDetailId;
        if (selected != null && occupied.stream().noneMatch(r -> r.detailId().equals(selected))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        List<ServiceChoice> choices = services.findByBranchIdAndIsActiveTrueOrderByServiceNameAsc(branchId)
            .stream().map(s -> new ServiceChoice(s.getId(), s.getServiceName(), s.getUnit(), s.getUnitPrice())).toList();
        List<UsageLine> history = selected == null ? List.of() : usages.findByBookingDetailBookingIdOrderByUsedAtAscIdAsc(
            occupied.stream().filter(r -> r.detailId().equals(selected)).findFirst().orElseThrow().bookingId())
            .stream().filter(u -> u.getBookingDetail().getId().equals(selected)).map(this::usageLine).toList();
        return new ServiceRecordView(occupied, selected, choices, history);
    }

    @Transactional
    public String recordService(Long branchId, Long detailId, Long staffId, Long serviceId, Integer quantity) {
        BookingDetail detail = details.findById(detailId)
            .orElseThrow(() -> new FrontOfficeOperationException("Không tìm thấy phòng đang lưu trú."));
        Booking booking = lockedBranchBooking(branchId, detail.getBooking().getId());
        requireStatus(booking, BookingStatus.CHECKED_IN, "Đơn chưa nhận phòng hoặc đã trả phòng.");
        if (!"CHECKED_IN".equals(detail.getStatus()) || detail.getRoom().getStatus() != RoomStatus.OCCUPIED) {
            throw new FrontOfficeOperationException("Phòng này không có khách đang lưu trú.");
        }
        if (quantity == null || quantity < 1 || quantity > 999) {
            throw new FrontOfficeOperationException("Số lượng dịch vụ phải từ 1 đến 999.");
        }
        Account staff = branchStaff(branchId, staffId);
        HotelService hotelService = services.findByIdAndBranchIdAndIsActiveTrue(serviceId, branchId)
            .orElseThrow(() -> new FrontOfficeOperationException("Dịch vụ không còn được phục vụ tại chi nhánh."));
        BigDecimal price = safe(hotelService.getUnitPrice());
        if (price.signum() < 0) throw new FrontOfficeOperationException("Đơn giá dịch vụ không hợp lệ.");
        usages.save(ServiceUsage.builder().bookingDetail(detail).service(hotelService)
            .recordedByStaff(staff).quantity(quantity).unitPrice(price)
            .totalPrice(price.multiply(BigDecimal.valueOf(quantity))).build());
        invoices.findByBookingId(booking.getId()).ifPresent(invoice -> {
            BigDecimal serviceTotal = usages.findByBookingDetailBookingIdOrderByUsedAtAscIdAsc(booking.getId())
                .stream().map(u -> safe(u.getTotalPrice())).reduce(BigDecimal.ZERO, BigDecimal::add);
            invoice.setServiceCharge(serviceTotal);
            BigDecimal credit = serviceTotal.min(safe(booking.getServiceCreditGranted()));
            invoice.setServiceCreditApplied(credit);
            invoice.setTotalAmount(safe(invoice.getRoomCharge()).add(serviceTotal)
                .subtract(safe(invoice.getDiscountAmount())).subtract(credit).max(BigDecimal.ZERO));
            invoice.setRemainingAmount(invoice.getTotalAmount().subtract(safe(invoice.getDepositDeducted())).max(BigDecimal.ZERO));
            invoices.save(invoice);
        });
        return "Đã ghi nhận " + quantity + " " + hotelService.getUnit() + " "
            + hotelService.getServiceName() + " cho phòng " + detail.getRoom().getRoomNumber() + ".";
    }

    @Transactional(readOnly = true)
    public SettlementView checkOutView(Long branchId, Long bookingId) {
        Booking booking = branchBooking(branchId, bookingId);
        requireStatus(booking, BookingStatus.CHECKED_IN, "Đơn chưa nhận phòng hoặc đã trả phòng.");
        return settlement(booking);
    }

    @Transactional
    public void checkOut(Long branchId, Long bookingId, Long staffId, PaymentMethod method) {
        Booking booking = lockedBranchBooking(branchId, bookingId);
        requireStatus(booking, BookingStatus.CHECKED_IN, "Đơn chưa nhận phòng hoặc đã trả phòng.");
        if (method != PaymentMethod.CASH && method != PaymentMethod.CREDIT_CARD
            && method != PaymentMethod.BANK_TRANSFER) {
            throw new FrontOfficeOperationException("Vui lòng chọn phương thức thu tiền tại quầy.");
        }
        Account staff = branchStaff(branchId, staffId);
        SettlementView bill = settlement(booking);
        if (bill.deposit().compareTo(bill.total()) > 0) {
            throw new FrontOfficeOperationException("Tiền cọc lớn hơn hóa đơn. Vui lòng xử lý hoàn cọc trước khi trả phòng.");
        }
        Invoice invoice = invoices.findByBookingId(bookingId).orElseGet(() -> Invoice.builder()
            .invoiceNumber("INV-" + booking.getBookingCode()).booking(booking).build());
        invoice.setRoomCharge(bill.roomCharge());
        invoice.setServiceCharge(bill.serviceCharge());
        invoice.setDiscountAmount(bill.roomDiscount());
        invoice.setServiceCreditApplied(bill.serviceCredit());
        invoice.setDepositDeducted(bill.deposit());
        invoice.setTotalAmount(bill.total());
        BigDecimal divisor = BigDecimal.ONE.add(vatPercent.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
        BigDecimal netBeforeVat = bill.total().divide(divisor, 2, RoundingMode.HALF_UP);
        invoice.setVatPercent(vatPercent);
        invoice.setVatAmount(bill.total().subtract(netBeforeVat));
        invoice.setRemainingAmount(BigDecimal.ZERO);
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setClosedAt(LocalDateTime.now());
        invoice.setCreatedByStaff(staff);
        invoice = invoices.save(invoice);
        if (bill.due().signum() > 0) {
            payments.save(Payment.builder().invoice(invoice).amount(bill.due())
                .paymentMethod(method).transactionType(TransactionType.FINAL_PAYMENT)
                .paymentStatus(PaymentStatus.SUCCESS).receivedByStaff(staff).build());
        }
        LocalDateTime now = LocalDateTime.now();
        for (BookingDetail detail : activeDetails(booking)) {
            detail.setActualCheckOut(now);
            detail.setStatus("CHECKED_OUT");
            details.save(detail);
            Room room = rooms.findByIdAndBranchIdForUpdate(detail.getRoom().getId(), branchId)
                .orElseThrow(() -> new FrontOfficeOperationException("Không tìm thấy phòng của đơn."));
            room.setStatus(RoomStatus.AVAILABLE);
            room.setCleaningStatus(CleaningStatus.CLEANING);
            rooms.save(room);
            realtime.roomChanged(room, null);
        }
        booking.setStatus(BookingStatus.CHECKED_OUT);
        bookings.save(booking);
        membership.awardLoyaltyAndUpgradeTier(booking, bill.total());
        boolean enCheckOut = I18nTextService.isCurrentLocaleEn();
        userNotificationService.notifyBookingEvent(
            booking,
            "BOOKING_CHECKED_OUT",
            enCheckOut ? "Check-out Completed" : "Hoàn tất trả phòng",
            enCheckOut
                ? "Booking " + booking.getBookingCode() + " has been settled. We invite you to share a review of your stay!"
                : "Đơn " + booking.getBookingCode() + " đã hoàn tất thanh toán. Kính mời quý khách gửi đánh giá trải nghiệm!"
        );
    }

    @Transactional(readOnly = true)
    public PrintView printView(Long branchId, Long bookingId) {
        Booking booking = branchBooking(branchId, bookingId);
        requireStatus(booking, BookingStatus.CHECKED_OUT, "Hóa đơn chỉ in được sau khi hoàn tất trả phòng.");
        Invoice invoice = invoices.findByBookingId(bookingId)
            .orElseThrow(() -> new FrontOfficeOperationException("Không tìm thấy hóa đơn đã thanh toán."));
        if (invoice.getStatus() != InvoiceStatus.PAID) {
            throw new FrontOfficeOperationException("Hóa đơn chưa được thanh toán.");
        }
        SettlementView bill = settlement(booking);
        BigDecimal total = invoice.getTotalAmount();
        BigDecimal savedVat = safe(invoice.getVatAmount());
        BigDecimal net = total.subtract(savedVat);
        String paymentMethod = payments.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId()).stream()
            .filter(p -> p.getTransactionType() == TransactionType.FINAL_PAYMENT && p.getPaymentStatus() == PaymentStatus.SUCCESS)
            .map(p -> p.getPaymentMethod().name()).findFirst().orElse("Đã cọc đủ");
        return new PrintView(bill, invoice.getInvoiceNumber(), invoice.getClosedAt(),
            safe(invoice.getVatPercent()), net, savedVat, paymentMethod);
    }

    private SettlementView settlement(Booking booking) {
        List<BookingDetail> bookingDetails = activeDetails(booking);
        LocalDate today = LocalDate.now();
        List<ChargeLine> roomLines = bookingDetails.stream().map(d -> {
            LocalDate start = d.getActualCheckIn() == null ? booking.getCheckInDate() : d.getActualCheckIn().toLocalDate();
            LocalDate end = d.getActualCheckOut() == null ? today : d.getActualCheckOut().toLocalDate();
            long nights = Math.max(1, ChronoUnit.DAYS.between(start, end));
            BigDecimal rate = safe(d.getPricePerNight());
            return new ChargeLine(d.getId(), d.getRoom().getRoomNumber(), d.getRoom().getRoomType().getTypeName(),
                nights, rate, rate.multiply(BigDecimal.valueOf(nights)));
        }).toList();
        BigDecimal roomCharge = roomLines.stream().map(ChargeLine::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<UsageLine> usageLines = usages.findByBookingDetailBookingIdOrderByUsedAtAscIdAsc(booking.getId())
            .stream().map(this::usageLine).toList();
        BigDecimal serviceCharge = usageLines.stream().map(UsageLine::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal roomDiscount = safe(booking.getTierDiscountAmount()).add(safe(booking.getPointsDiscountAmount()))
            .min(roomCharge);
        BigDecimal serviceCredit = safe(booking.getServiceCreditGranted()).min(serviceCharge);
        BigDecimal total = roomCharge.add(serviceCharge).subtract(roomDiscount).subtract(serviceCredit);
        BigDecimal deposit = invoices.findByBookingId(booking.getId())
            .map(i -> safe(i.getDepositDeducted())).filter(v -> v.signum() > 0)
            .orElseGet(() -> safe(booking.getDepositAmount()));
        return new SettlementView(booking.getId(), booking.getBookingCode(), booking.getCustomer().getFullName(),
            booking.getCustomer().getPhone(), booking.getCustomer().getIdentityCard(),
            booking.getBranch().getBranchName(), booking.getBranch().getAddress(),
            booking.getCheckInDate(), booking.getCheckOutDate(), roomLines, usageLines,
            roomCharge, serviceCharge, roomDiscount, serviceCredit, total, deposit,
            total.subtract(deposit).max(BigDecimal.ZERO));
    }

    private UsageLine usageLine(ServiceUsage usage) {
        return new UsageLine(usage.getBookingDetail().getRoom().getRoomNumber(),
            usage.getService().getServiceName(), usage.getService().getUnit(), usage.getQuantity(),
            usage.getUnitPrice(), usage.getTotalPrice(), usage.getUsedAt());
    }

    private List<BookingDetail> activeDetails(Booking booking) {
        List<BookingDetail> result = details.findByBookingId(booking.getId()).stream()
            .filter(d -> !"CANCELLED".equals(d.getStatus())).toList();
        if (result.isEmpty()) throw new FrontOfficeOperationException("Đơn không có phòng hợp lệ.");
        return result;
    }

    private Booking branchBooking(Long branchId, Long bookingId) {
        requireBranch(branchId);
        Booking booking = bookings.findById(bookingId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!branchId.equals(booking.getBranch().getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return booking;
    }

    private Booking lockedBranchBooking(Long branchId, Long bookingId) {
        requireBranch(branchId);
        Booking booking = bookings.findByIdForUpdate(bookingId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!branchId.equals(booking.getBranch().getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return booking;
    }

    private Account branchStaff(Long branchId, Long staffId) {
        Account staff = accounts.findById(staffId)
            .orElseThrow(() -> new FrontOfficeOperationException("Không tìm thấy nhân viên đang đăng nhập."));
        if (staff.getBranch() == null || !branchId.equals(staff.getBranch().getId())) {
            throw new FrontOfficeOperationException("Nhân viên không thuộc chi nhánh hiện tại.");
        }
        return staff;
    }

    private void requireBranch(Long branchId) {
        if (branchId == null) throw new FrontOfficeOperationException("Tài khoản chưa được gán chi nhánh.");
    }

    private void requireStatus(Booking booking, BookingStatus expected, String message) {
        if (booking.getStatus() != expected) throw new FrontOfficeOperationException(message);
    }

    private BigDecimal safe(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }
}
