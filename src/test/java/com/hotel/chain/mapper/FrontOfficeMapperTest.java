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
import com.hotel.chain.entity.RoomType;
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
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class FrontOfficeMapperTest {
    private static final LocalDate CHECK_IN = LocalDate.of(2026, 12, 7);
    private static final LocalDate CHECK_OUT = CHECK_IN.plusDays(1);
    private static final BigDecimal RATE = BigDecimal.valueOf(600_000);
    private static final BigDecimal DEPOSIT = BigDecimal.valueOf(100_000);

    private final FrontOfficeMapper mapper = new FrontOfficeMapper();

    @Test
    void mapsReceptionBookingFallbacksAndPrefersAppliedVipRank() {
        Booking booking = booking();
        booking.getCustomer().setVipRank(null);
        booking.setServiceCreditGranted(null);
        booking.setFlexibleHoursGranted(null);
        booking.setRequestedPerks(" ");

        assertEquals(new ReceptionBookingDTO(5L, "WI-123", "Khách A", "0901234567",
            "Chưa gán", "Chưa xác định", CHECK_IN, CHECK_OUT, DEPOSIT,
            BookingStatus.CONFIRMED, "Đã xác nhận", "status-confirmed",
            "STANDARD", BigDecimal.ZERO, 0, "Tiêu chuẩn"), mapper.toReceptionBookingDto(booking));

        booking.getCustomer().setVipRank(VipRank.SILVER);
        assertEquals("SILVER", mapper.toReceptionBookingDto(booking).vipRankLabel());

        booking.setAppliedVipRank(VipRank.GOLD);
        booking.getBookingDetails().add(detail(booking, room()));
        booking.setServiceCreditGranted(DEPOSIT);
        booking.setFlexibleHoursGranted(2);
        booking.setRequestedPerks("Trả phòng muộn");
        assertEquals(new ReceptionBookingDTO(5L, "WI-123", "Khách A", "0901234567",
            "201", "Deluxe", CHECK_IN, CHECK_OUT, DEPOSIT,
            BookingStatus.CONFIRMED, "Đã xác nhận", "status-confirmed",
            "GOLD", DEPOSIT, 2, "Trả phòng muộn"), mapper.toReceptionBookingDto(booking));
    }

    @Test
    void mapsWalkInCustomerBookingAndDeposit() {
        WalkInBookingRequest request = new WalkInBookingRequest();
        request.setFullName(" Khách A ");
        request.setPhone(" 0901234567 ");
        request.setCheckInDate(CHECK_IN);
        request.setCheckOutDate(CHECK_OUT);
        Customer customer = Customer.builder().vipRank(VipRank.GOLD).build();
        mapper.updateWalkInCustomer(customer, request, "AB123", "guest@example.com");
        assertEquals("Khách A", customer.getFullName());
        assertEquals("0901234567", customer.getPhone());
        assertEquals("AB123", customer.getIdentityCard());
        assertEquals("guest@example.com", customer.getEmail());
        assertEquals(VipRank.GOLD, customer.getVipRank());

        HotelBranch branch = new HotelBranch();
        Account staff = new Account();
        Booking booking = mapper.toWalkInBooking(request, "WI-123", branch, customer, staff, RATE, DEPOSIT, "Ghi chú");
        assertSame(branch, booking.getBranch());
        assertSame(customer, booking.getCustomer());
        assertSame(staff, booking.getCreatedByStaff());
        assertEquals("WI-123", booking.getBookingCode());
        assertEquals("DIRECT", booking.getBookingChannel());
        assertEquals("Ghi chú", booking.getNotes());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(CHECK_IN, booking.getCheckInDate());
        assertEquals(CHECK_OUT, booking.getCheckOutDate());
        assertEquals(RATE, booking.getTotalAmount());
        assertEquals(DEPOSIT, booking.getDepositAmount());

        Room room = room();
        BookingDetail detail = mapper.toWalkInBookingDetail(booking, room);
        assertSame(booking, detail.getBooking());
        assertSame(room, detail.getRoom());
        assertEquals(RATE, detail.getPricePerNight());
        assertEquals(1, detail.getNumGuests());
        assertEquals("BOOKED", detail.getStatus());

        BigDecimal remaining = RATE.subtract(DEPOSIT);
        Invoice invoice = mapper.toWalkInInvoice(booking, RATE, DEPOSIT, remaining, InvoiceStatus.PARTIALLY_PAID);
        assertSame(booking, invoice.getBooking());
        assertEquals("INV-WI-123", invoice.getInvoiceNumber());
        assertEquals(RATE, invoice.getRoomCharge());
        assertEquals(RATE, invoice.getTotalAmount());
        assertEquals(DEPOSIT, invoice.getDepositDeducted());
        assertEquals(remaining, invoice.getRemainingAmount());
        assertEquals(InvoiceStatus.PARTIALLY_PAID, invoice.getStatus());

        Payment payment = mapper.toWalkInDeposit(invoice, DEPOSIT, PaymentMethod.CASH, staff);
        assertSame(invoice, payment.getInvoice());
        assertSame(staff, payment.getReceivedByStaff());
        assertEquals(DEPOSIT, payment.getAmount());
        assertEquals(PaymentMethod.CASH, payment.getPaymentMethod());
        assertEquals(TransactionType.DEPOSIT, payment.getTransactionType());
        assertEquals(PaymentStatus.SUCCESS, payment.getPaymentStatus());
    }

    @Test
    void mapsRoomCardsAndPreservesTheDisplayedStatusOverride() {
        Room room = room();
        BookingDetail detail = detail(booking(), room);

        assertEquals(new AvailableRoomDTO(12L, "201", 2, "Deluxe", 3, RATE), mapper.toAvailableRoomDto(room));
        assertEquals(new ReceptionDashboardDTO(CHECK_IN, 1, 2, 3, 4, 5),
            mapper.toReceptionDashboardDto(CHECK_IN, 1, 2, 3, 4, 5));
        assertEquals(new RoomCard(12L, "201", 2, "Deluxe", "RESERVED", "CLEAN", "Đã đặt", "Khách A", 5L, 21L),
            mapper.toRoomCard(room, detail));
        assertEquals(new RoomStatusMessage(12L, "201", "RESERVED", "CLEAN", "Khách A"),
            mapper.toRoomStatusMessage(room, "RESERVED", "Khách A"));
        assertEquals(RoomStatus.AVAILABLE, room.getStatus());

        room.setCleaningStatus(CleaningStatus.DIRTY);
        assertEquals(new RoomCard(12L, "201", 2, "Deluxe", "AVAILABLE", "DIRTY", "Cần dọn", null, 5L, 21L),
            mapper.toRoomCard(room, detail));
        assertEquals(new RoomCard(12L, "201", 2, "Deluxe", "AVAILABLE", "DIRTY", "Cần dọn", null, null, null),
            mapper.toRoomCard(room, null));
        assertEquals(new CleaningRoom(12L, "201", 2, "Deluxe", "DIRTY"), mapper.toCleaningRoom(room));
    }

    @Test
    void mapsCheckInAndServiceRecordViews() {
        Booking booking = booking();
        booking.setDepositAmount(null);
        Room room = room();
        BookingDetail detail = detail(booking, room);

        RoomChoice choice = mapper.toRoomChoice(room);
        assertEquals(new RoomChoice(12L, "201", 2), choice);
        CheckInLine line = mapper.toCheckInLine(detail, List.of(choice));
        assertEquals(new CheckInLine(21L, "Deluxe", "201", 12L, List.of(choice)), line);
        assertEquals(new CheckInView(5L, "WI-123", "Khách A", "0901234567", "AB123",
            CHECK_IN, CHECK_OUT, BigDecimal.ZERO, List.of(line)), mapper.toCheckInView(booking, List.of(line)));

        HotelService service = HotelService.builder().serviceName("Giặt ủi").unit("kg").unitPrice(DEPOSIT).build();
        service.setId(8L);
        LocalDateTime usedAt = CHECK_IN.atTime(15, 30);
        BigDecimal usageTotal = DEPOSIT.multiply(BigDecimal.valueOf(2));
        ServiceUsage usage = ServiceUsage.builder().bookingDetail(detail).service(service)
            .quantity(2).unitPrice(DEPOSIT).totalPrice(usageTotal).usedAt(usedAt).build();
        UsageLine usageLine = mapper.toUsageLine(usage);
        assertEquals(new UsageLine("201", "Giặt ủi", "kg", 2, DEPOSIT, usageTotal, usedAt), usageLine);

        OccupiedRoom occupied = mapper.toOccupiedRoom(booking, detail);
        assertEquals(new OccupiedRoom(21L, 5L, "WI-123", "201", "Khách A"), occupied);
        ServiceChoice serviceChoice = mapper.toServiceChoice(service);
        assertEquals(new ServiceChoice(8L, "Giặt ủi", "kg", DEPOSIT), serviceChoice);
        assertEquals(new ServiceRecordView(List.of(occupied), 21L, List.of(serviceChoice), List.of(usageLine)),
            mapper.toServiceRecordView(List.of(occupied), 21L, List.of(serviceChoice), List.of(usageLine)));
    }

    @Test
    void mapsSettlementAndPrintViewsWithCalculatedAmounts() {
        Booking booking = booking();
        ChargeLine roomCharge = mapper.toChargeLine(detail(booking, room()), 1, RATE, RATE);
        assertEquals(new ChargeLine(21L, "201", "Deluxe", 1, RATE, RATE), roomCharge);

        BigDecimal due = RATE.subtract(DEPOSIT);
        SettlementView settlement = mapper.toSettlementView(booking, List.of(roomCharge), List.of(), RATE,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, RATE, DEPOSIT, due);
        assertEquals(new SettlementView(5L, "WI-123", "Khách A", "0901234567", "AB123",
            "Chi nhánh 1", "Địa chỉ 1", CHECK_IN, CHECK_OUT, List.of(roomCharge), List.of(),
            RATE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, RATE, DEPOSIT, due), settlement);

        LocalDateTime closedAt = CHECK_OUT.atTime(10, 0);
        Invoice invoice = Invoice.builder().invoiceNumber("INV-WI-123").closedAt(closedAt).vatPercent(null).build();
        assertEquals(new PrintView(settlement, "INV-WI-123", closedAt, BigDecimal.ZERO, RATE, BigDecimal.ZERO, "CASH"),
            mapper.toPrintView(settlement, invoice, RATE, BigDecimal.ZERO, "CASH"));
    }

    private Booking booking() {
        Customer customer = Customer.builder().fullName("Khách A").phone("0901234567").identityCard("AB123").build();
        HotelBranch branch = new HotelBranch();
        branch.setBranchName("Chi nhánh 1");
        branch.setAddress("Địa chỉ 1");
        Booking booking = Booking.builder().bookingCode("WI-123").customer(customer).branch(branch)
            .status(BookingStatus.CONFIRMED).checkInDate(CHECK_IN).checkOutDate(CHECK_OUT).depositAmount(DEPOSIT).build();
        booking.setId(5L);
        return booking;
    }

    private Room room() {
        RoomType type = RoomType.builder().typeName("Deluxe").maxCapacity(3).basePrice(RATE).build();
        Room room = Room.builder().roomNumber("201").floorNum(2).roomType(type)
            .status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build();
        room.setId(12L);
        return room;
    }

    private BookingDetail detail(Booking booking, Room room) {
        BookingDetail detail = BookingDetail.builder().booking(booking).room(room).build();
        detail.setId(21L);
        return detail;
    }
}
