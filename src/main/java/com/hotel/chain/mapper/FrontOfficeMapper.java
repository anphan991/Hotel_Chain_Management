package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.WalkInBookingRequest;
import com.hotel.chain.dto.response.AvailableRoomDTO;
import com.hotel.chain.dto.response.ReceptionBookingDTO;
import com.hotel.chain.dto.response.ReceptionDashboardDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.HotelService;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.ServiceUsage;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.entity.enums.TransactionType;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.service.FrontOfficeWorkflowService.ChargeLine;
import com.hotel.chain.service.FrontOfficeWorkflowService.CheckInLine;
import com.hotel.chain.service.FrontOfficeWorkflowService.CheckInView;
import com.hotel.chain.service.FrontOfficeWorkflowService.OccupiedRoom;
import com.hotel.chain.service.FrontOfficeWorkflowService.PrintView;
import com.hotel.chain.service.FrontOfficeWorkflowService.RoomChoice;
import com.hotel.chain.service.FrontOfficeWorkflowService.ServiceChoice;
import com.hotel.chain.service.FrontOfficeWorkflowService.ServiceRecordView;
import com.hotel.chain.service.FrontOfficeWorkflowService.SettlementView;
import com.hotel.chain.service.FrontOfficeWorkflowService.UsageLine;
import com.hotel.chain.service.RoomGridService.CleaningRoom;
import com.hotel.chain.service.RoomGridService.RoomCard;
import com.hotel.chain.service.RoomRealtimeService.RoomStatusMessage;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class FrontOfficeMapper {

    public ReceptionBookingDTO toReceptionBookingDto(Booking booking) {
        BookingDetail detail = booking.getBookingDetails().stream().findFirst().orElse(null);
        String roomNumber = detail != null ? detail.getRoom().getRoomNumber() : "Chưa gán";
        String roomTypeName = detail != null ? detail.getRoom().getRoomType().getTypeName() : "Chưa xác định";
        VipRank effectiveRank = booking.getAppliedVipRank() != null
            ? booking.getAppliedVipRank()
            : (booking.getCustomer().getVipRank() != null ? booking.getCustomer().getVipRank() : VipRank.STANDARD);
        BigDecimal creditGranted = amountOrZero(booking.getServiceCreditGranted());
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

    public AvailableRoomDTO toAvailableRoomDto(Room room) {
        return new AvailableRoomDTO(room.getId(), room.getRoomNumber(), room.getFloorNum(),
            room.getRoomType().getTypeName(), room.getRoomType().getMaxCapacity(), room.getRoomType().getBasePrice());
    }

    public ReceptionDashboardDTO toReceptionDashboardDto(
        LocalDate businessDate, long arrivals, long departures, long guestsInHouse, long available, long reserved
    ) {
        return new ReceptionDashboardDTO(businessDate, arrivals, departures, guestsInHouse, available, reserved);
    }

    public void updateWalkInCustomer(Customer customer, WalkInBookingRequest request, String identityCard, String email) {
        customer.setFullName(request.getFullName().trim());
        customer.setIdentityCard(identityCard);
        customer.setPhone(request.getPhone().trim());
        customer.setEmail(email);
    }

    public Booking toWalkInBooking(
        WalkInBookingRequest request, String bookingCode, HotelBranch branch, Customer customer, Account staff,
        BigDecimal totalAmount, BigDecimal depositAmount, String notes
    ) {
        return Booking.builder()
            .bookingCode(bookingCode)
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
            .build();
    }

    public BookingDetail toWalkInBookingDetail(Booking booking, Room room) {
        return BookingDetail.builder()
            .booking(booking)
            .room(room)
            .pricePerNight(room.getRoomType().getBasePrice())
            .numGuests(1)
            .status("BOOKED")
            .build();
    }

    public Invoice toWalkInInvoice(
        Booking booking, BigDecimal totalAmount, BigDecimal depositAmount, BigDecimal remainingAmount, InvoiceStatus status
    ) {
        return Invoice.builder()
            .invoiceNumber("INV-" + booking.getBookingCode())
            .booking(booking)
            .roomCharge(totalAmount)
            .depositDeducted(depositAmount)
            .totalAmount(totalAmount)
            .remainingAmount(remainingAmount)
            .status(status)
            .build();
    }

    public Payment toWalkInDeposit(Invoice invoice, BigDecimal amount, PaymentMethod method, Account staff) {
        return Payment.builder()
            .invoice(invoice)
            .amount(amount)
            .paymentMethod(method)
            .transactionType(TransactionType.DEPOSIT)
            .paymentStatus(PaymentStatus.SUCCESS)
            .receivedByStaff(staff)
            .build();
    }

    public RoomCard toRoomCard(Room room, BookingDetail detail) {
        boolean occupied = room.getStatus() == RoomStatus.OCCUPIED;
        boolean reserved = room.getStatus() == RoomStatus.RESERVED;
        boolean confirmed = detail != null && detail.getBooking().getStatus() == BookingStatus.CONFIRMED;
        String displayedStatus = room.getStatus() == RoomStatus.AVAILABLE
            && room.getCleaningStatus() == CleaningStatus.CLEAN && confirmed
            ? RoomStatus.RESERVED.name() : room.getStatus().name();
        String guest = detail != null && (occupied || reserved || displayedStatus.equals(RoomStatus.RESERVED.name()))
            ? detail.getBooking().getCustomer().getFullName() : null;
        String label = displayedStatus.equals(RoomStatus.RESERVED.name()) ? "Đã đặt" : label(room);
        return new RoomCard(room.getId(), room.getRoomNumber(), room.getFloorNum(),
            room.getRoomType().getTypeName(), displayedStatus, room.getCleaningStatus().name(),
            label, guest, detail != null ? detail.getBooking().getId() : null,
            detail != null ? detail.getId() : null);
    }

    public CleaningRoom toCleaningRoom(Room room) {
        return new CleaningRoom(room.getId(), room.getRoomNumber(), room.getFloorNum(),
            room.getRoomType().getTypeName(), room.getCleaningStatus().name());
    }

    public RoomChoice toRoomChoice(Room room) {
        return new RoomChoice(room.getId(), room.getRoomNumber(), room.getFloorNum());
    }

    public CheckInLine toCheckInLine(BookingDetail detail, List<RoomChoice> choices) {
        Room room = detail.getRoom();
        return new CheckInLine(detail.getId(), room.getRoomType().getTypeName(),
            room.getRoomNumber(), room.getId(), choices);
    }

    public CheckInView toCheckInView(Booking booking, List<CheckInLine> lines) {
        Customer customer = booking.getCustomer();
        return new CheckInView(booking.getId(), booking.getBookingCode(),
            customer.getFullName(), customer.getPhone(), customer.getIdentityCard(),
            booking.getCheckInDate(), booking.getCheckOutDate(), amountOrZero(booking.getDepositAmount()), lines);
    }

    public OccupiedRoom toOccupiedRoom(Booking booking, BookingDetail detail) {
        return new OccupiedRoom(detail.getId(), booking.getId(), booking.getBookingCode(),
            detail.getRoom().getRoomNumber(), booking.getCustomer().getFullName());
    }

    public ServiceChoice toServiceChoice(HotelService service) {
        return new ServiceChoice(service.getId(), service.getServiceName(), service.getUnit(), service.getUnitPrice());
    }

    public UsageLine toUsageLine(ServiceUsage usage) {
        return new UsageLine(usage.getBookingDetail().getRoom().getRoomNumber(),
            usage.getService().getServiceName(), usage.getService().getUnit(), usage.getQuantity(),
            usage.getUnitPrice(), usage.getTotalPrice(), usage.getUsedAt());
    }

    public ServiceRecordView toServiceRecordView(
        List<OccupiedRoom> occupiedRooms, Long selectedDetailId, List<ServiceChoice> services, List<UsageLine> usages
    ) {
        return new ServiceRecordView(occupiedRooms, selectedDetailId, services, usages);
    }

    public ChargeLine toChargeLine(BookingDetail detail, long nights, BigDecimal rate, BigDecimal total) {
        Room room = detail.getRoom();
        return new ChargeLine(detail.getId(), room.getRoomNumber(), room.getRoomType().getTypeName(), nights, rate, total);
    }

    public SettlementView toSettlementView(
        Booking booking, List<ChargeLine> rooms, List<UsageLine> usages, BigDecimal roomCharge,
        BigDecimal serviceCharge, BigDecimal roomDiscount, BigDecimal serviceCredit,
        BigDecimal total, BigDecimal deposit, BigDecimal due
    ) {
        Customer customer = booking.getCustomer();
        HotelBranch branch = booking.getBranch();
        return new SettlementView(booking.getId(), booking.getBookingCode(), customer.getFullName(),
            customer.getPhone(), customer.getIdentityCard(), branch.getBranchName(), branch.getAddress(),
            booking.getCheckInDate(), booking.getCheckOutDate(), rooms, usages,
            roomCharge, serviceCharge, roomDiscount, serviceCredit, total, deposit, due);
    }

    public PrintView toPrintView(
        SettlementView settlement, Invoice invoice, BigDecimal netBeforeVat, BigDecimal vatAmount, String paymentMethod
    ) {
        return new PrintView(settlement, invoice.getInvoiceNumber(), invoice.getClosedAt(),
            amountOrZero(invoice.getVatPercent()), netBeforeVat, vatAmount, paymentMethod);
    }

    public RoomStatusMessage toRoomStatusMessage(Room room, String displayedStatus, String guestName) {
        return new RoomStatusMessage(room.getId(), room.getRoomNumber(), displayedStatus,
            room.getCleaningStatus().name(), guestName);
    }

    private static String statusLabel(BookingStatus status) {
        return switch (status) {
            case PENDING -> "Chờ xác nhận";
            case CONFIRMED -> "Đã xác nhận";
            case CHECKED_IN -> "Đã nhận phòng";
            case CHECKED_OUT -> "Đã trả phòng";
            case CANCELLED -> "Đã hủy";
        };
    }

    private static String statusClass(BookingStatus status) {
        return switch (status) {
            case PENDING -> "status-pending";
            case CONFIRMED -> "status-confirmed";
            case CHECKED_IN -> "status-checked-in";
            case CHECKED_OUT -> "status-checked-out";
            case CANCELLED -> "status-cancelled";
        };
    }

    private static String label(Room room) {
        if (room.getStatus() == RoomStatus.MAINTENANCE) return "Bảo trì";
        if (room.getStatus() == RoomStatus.OCCUPIED) return "Đang ở";
        if (room.getCleaningStatus() == CleaningStatus.CLEANING) return "Đang dọn";
        if (room.getCleaningStatus() == CleaningStatus.DIRTY) return "Cần dọn";
        if (room.getStatus() == RoomStatus.RESERVED) return "Đã đặt";
        return "Sẵn sàng";
    }

    private static BigDecimal amountOrZero(BigDecimal amount) {
        return amount != null ? amount : BigDecimal.ZERO;
    }
}
