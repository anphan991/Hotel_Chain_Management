package com.hotel.chain.repository;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.repository.projection.BookingStayProjection;
import com.hotel.chain.repository.projection.InvoiceRevenueProjection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kiểm thử truy vấn nền của báo cáo doanh thu trên H2.
 * Mỗi test chạy trong transaction riêng và rollback, không phụ thuộc dữ liệu seed.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class BranchReportRepositoryTest {

    private static final EnumSet<BookingStatus> OCCUPANCY_STATUSES = EnumSet.of(
        BookingStatus.CONFIRMED,
        BookingStatus.CHECKED_IN,
        BookingStatus.CHECKED_OUT
    );

    @Autowired
    private HotelBranchRepository branchRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private RoomTypeRepository roomTypeRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingDetailRepository bookingDetailRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    private HotelBranch branchA;
    private HotelBranch branchB;
    private Customer customer;
    private Room roomA;
    private Room roomB;

    @BeforeEach
    void setUp() {
        Account staff = accountRepository.save(Account.builder()
            .username("rpt_repo_staff")
            .passwordHash("$2a$10$abcdefghijklmnopqrstuv")
            .fullName("Repo Report Staff")
            .email("rpt.repo.staff@example.com")
            .role(Role.ROLE_MANAGER)
            .isActive(true)
            .build());

        branchA = branchRepository.save(HotelBranch.builder()
            .branchCode("RPT-REPO-A")
            .branchName("Repo Branch A")
            .address("1 Test Street")
            .city("Test City")
            .phone("0900000001")
            .isActive(true)
            .build());

        branchB = branchRepository.save(HotelBranch.builder()
            .branchCode("RPT-REPO-B")
            .branchName("Repo Branch B")
            .address("2 Test Street")
            .city("Test City")
            .phone("0900000002")
            .isActive(true)
            .build());

        customer = customerRepository.save(Customer.builder()
            .fullName("Repo Report Customer")
            .phone("0900000099")
            .email("rpt.repo.customer@example.com")
            .build());

        RoomType typeA = roomTypeRepository.save(RoomType.builder()
            .branch(branchA)
            .typeCode("RPT-REPO-TYPE-A")
            .typeName("Repo Deluxe")
            .basePrice(new BigDecimal("1000000"))
            .build());

        RoomType typeB = roomTypeRepository.save(RoomType.builder()
            .branch(branchB)
            .typeCode("RPT-REPO-TYPE-B")
            .typeName("Repo Suite")
            .basePrice(new BigDecimal("2000000"))
            .build());

        roomA = roomRepository.save(Room.builder()
            .branch(branchA)
            .roomType(typeA)
            .roomNumber("RA-1")
            .build());

        roomB = roomRepository.save(Room.builder()
            .branch(branchB)
            .roomType(typeB)
            .roomNumber("RB-1")
            .build());

        // Giữ tham chiếu để tránh cảnh báo biến không dùng trong một số IDE.
        assertThat(staff.getId()).isNotNull();
    }

    @Test
    void paidRevenueQueryIncludesOnlyPaidInvoicesOfTheBranchWithinPeriod() {
        // 1. PAID, ghi nhận theo closedAt.
        invoice("INV-RPT-REV-01",
            booking("RPT-REV-01", branchA, LocalDate.of(2026, 4, 4), LocalDate.of(2026, 4, 6),
                BookingStatus.CHECKED_OUT),
            InvoiceStatus.PAID, "1000000", "200000",
            LocalDateTime.of(2026, 4, 5, 9, 0), LocalDateTime.of(2026, 4, 5, 10, 0));

        // 2. PAID, chỉ có issuedAt -> fallback.
        invoice("INV-RPT-REV-02",
            booking("RPT-REV-02", branchA, LocalDate.of(2026, 4, 9), LocalDate.of(2026, 4, 11),
                BookingStatus.CHECKED_OUT),
            InvoiceStatus.PAID, "500000", "0",
            LocalDateTime.of(2026, 4, 10, 12, 0), null);

        // 3-5. Các trạng thái không phải PAID -> loại.
        invoice("INV-RPT-REV-03",
            booking("RPT-REV-03", branchA, LocalDate.of(2026, 4, 10), LocalDate.of(2026, 4, 12),
                BookingStatus.CHECKED_OUT),
            InvoiceStatus.UNPAID, "9000000", "0",
            LocalDateTime.of(2026, 4, 11, 9, 0), LocalDateTime.of(2026, 4, 11, 9, 30));
        invoice("INV-RPT-REV-04",
            booking("RPT-REV-04", branchA, LocalDate.of(2026, 4, 11), LocalDate.of(2026, 4, 13),
                BookingStatus.CHECKED_IN),
            InvoiceStatus.PARTIALLY_PAID, "9000000", "0",
            LocalDateTime.of(2026, 4, 12, 9, 0), LocalDateTime.of(2026, 4, 12, 9, 30));
        invoice("INV-RPT-REV-05",
            booking("RPT-REV-05", branchA, LocalDate.of(2026, 4, 12), LocalDate.of(2026, 4, 14),
                BookingStatus.CANCELLED),
            InvoiceStatus.CANCELLED, "9000000", "0",
            LocalDateTime.of(2026, 4, 13, 9, 0), LocalDateTime.of(2026, 4, 13, 9, 30));

        // 6. PAID nhưng nằm ngoài kỳ (tháng trước).
        invoice("INV-RPT-REV-06",
            booking("RPT-REV-06", branchA, LocalDate.of(2026, 3, 30), LocalDate.of(2026, 3, 31),
                BookingStatus.CHECKED_OUT),
            InvoiceStatus.PAID, "9000000", "0",
            LocalDateTime.of(2026, 3, 31, 23, 59), LocalDateTime.of(2026, 3, 31, 23, 59));

        // 7. PAID nhưng đúng mốc đầu tháng sau -> không thuộc kỳ.
        invoice("INV-RPT-REV-07",
            booking("RPT-REV-07", branchA, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 2),
                BookingStatus.CHECKED_OUT),
            InvoiceStatus.PAID, "9000000", "0",
            LocalDateTime.of(2026, 5, 1, 0, 0), LocalDateTime.of(2026, 5, 1, 0, 0));

        // 8. PAID nhưng thuộc chi nhánh khác.
        invoice("INV-RPT-REV-08",
            booking("RPT-REV-08", branchB, LocalDate.of(2026, 4, 14), LocalDate.of(2026, 4, 16),
                BookingStatus.CHECKED_OUT),
            InvoiceStatus.PAID, "9000000", "0",
            LocalDateTime.of(2026, 4, 15, 9, 0), LocalDateTime.of(2026, 4, 15, 9, 30));

        // 9. PAID đúng mốc 00:00 ngày đầu kỳ -> phải được tính (biên dưới inclusive).
        invoice("INV-RPT-REV-09",
            booking("RPT-REV-09", branchA, LocalDate.of(2026, 3, 31), LocalDate.of(2026, 4, 1),
                BookingStatus.CHECKED_OUT),
            InvoiceStatus.PAID, "100000", "0",
            LocalDateTime.of(2026, 4, 1, 0, 0), LocalDateTime.of(2026, 4, 1, 0, 0));

        // 10. PAID ngay trước mốc đầu tháng sau -> phải được tính (biên trên exclusive).
        invoice("INV-RPT-REV-10",
            booking("RPT-REV-10", branchA, LocalDate.of(2026, 4, 29), LocalDate.of(2026, 4, 30),
                BookingStatus.CHECKED_OUT),
            InvoiceStatus.PAID, "50000", "25000",
            LocalDateTime.of(2026, 4, 30, 23, 59, 59), LocalDateTime.of(2026, 4, 30, 23, 59, 59));

        List<InvoiceRevenueProjection> rows = invoiceRepository.findPaidRevenueByBranchAndPeriod(
            branchA.getId(),
            LocalDateTime.of(2026, 4, 1, 0, 0),
            LocalDateTime.of(2026, 5, 1, 0, 0)
        );

        assertThat(rows).hasSize(4);
        assertThat(rows).extracting(InvoiceRevenueProjection::getRecognizedAt)
            .containsExactlyInAnyOrder(
                LocalDateTime.of(2026, 4, 5, 10, 0),
                LocalDateTime.of(2026, 4, 10, 12, 0),
                LocalDateTime.of(2026, 4, 1, 0, 0),
                LocalDateTime.of(2026, 4, 30, 23, 59, 59)
            );

        BigDecimal roomRevenue = rows.stream()
            .map(InvoiceRevenueProjection::getRoomCharge)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal serviceRevenue = rows.stream()
            .map(InvoiceRevenueProjection::getServiceCharge)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(roomRevenue).isEqualByComparingTo("1650000");
        assertThat(serviceRevenue).isEqualByComparingTo("225000");
    }

    @Test
    void stayQueryFiltersBookingStatusesAndCancelledDetails() {
        bookingWithStay("RPT-STAY-01", branchA, roomA,
            LocalDate.of(2026, 4, 10), LocalDate.of(2026, 4, 12),
            BookingStatus.CONFIRMED, "BOOKED");

        // PENDING và CANCELLED không chiếm phòng.
        bookingWithStay("RPT-STAY-02", branchA, roomA,
            LocalDate.of(2026, 4, 10), LocalDate.of(2026, 4, 12),
            BookingStatus.PENDING, "BOOKED");
        bookingWithStay("RPT-STAY-03", branchA, roomA,
            LocalDate.of(2026, 4, 10), LocalDate.of(2026, 4, 12),
            BookingStatus.CANCELLED, "BOOKED");

        // Giao với đầu tháng -> vẫn phải trả về để service tự cắt phần giao.
        bookingWithStay("RPT-STAY-04", branchA, roomA,
            LocalDate.of(2026, 3, 30), LocalDate.of(2026, 4, 2),
            BookingStatus.CHECKED_IN, "CHECKED_IN");

        // Booking detail bị hủy -> loại khỏi công suất.
        bookingWithStay("RPT-STAY-05", branchA, roomA,
            LocalDate.of(2026, 4, 15), LocalDate.of(2026, 4, 17),
            BookingStatus.CONFIRMED, "CANCELLED");

        // Booking detail không có status -> vẫn tính (bd.status IS NULL).
        bookingWithStay("RPT-STAY-06", branchA, roomA,
            LocalDate.of(2026, 4, 18), LocalDate.of(2026, 4, 20),
            BookingStatus.CONFIRMED, null);

        // Chi nhánh khác -> loại.
        bookingWithStay("RPT-STAY-07", branchB, roomB,
            LocalDate.of(2026, 4, 10), LocalDate.of(2026, 4, 12),
            BookingStatus.CONFIRMED, "BOOKED");

        // CHECKED_OUT vẫn được tính vào công suất lịch sử.
        bookingWithStay("RPT-STAY-08", branchA, roomA,
            LocalDate.of(2026, 4, 22), LocalDate.of(2026, 4, 24),
            BookingStatus.CHECKED_OUT, "CHECKED_OUT");

        List<BookingStayProjection> stays = bookingDetailRepository.findStaysOverlappingPeriod(
            branchA.getId(),
            LocalDate.of(2026, 4, 1),
            LocalDate.of(2026, 5, 1),
            OCCUPANCY_STATUSES
        );

        assertThat(stays).hasSize(4);
        assertThat(stays).extracting(BookingStayProjection::getBookingId)
            .containsExactlyInAnyOrder(
                bookingId("RPT-STAY-01"),
                bookingId("RPT-STAY-04"),
                bookingId("RPT-STAY-06"),
                bookingId("RPT-STAY-08")
            );
        assertThat(stays).allSatisfy(stay -> {
            assertThat(stay.getCheckInDate()).isNotNull();
            assertThat(stay.getCheckOutDate()).isNotNull();
            assertThat(stay.getRoomTypeId()).isNotNull();
            assertThat(stay.getRoomTypeName()).isEqualTo("Repo Deluxe");
        });
    }

    private Booking booking(
        String bookingCode,
        HotelBranch branch,
        LocalDate checkIn,
        LocalDate checkOut,
        BookingStatus status
    ) {
        return bookingRepository.saveAndFlush(Booking.builder()
            .bookingCode(bookingCode)
            .branch(branch)
            .customer(customer)
            .checkInDate(checkIn)
            .checkOutDate(checkOut)
            .totalAmount(BigDecimal.ZERO)
            .depositAmount(BigDecimal.ZERO)
            .status(status)
            .build());
    }

    private Booking bookingWithStay(
        String bookingCode,
        HotelBranch branch,
        Room room,
        LocalDate checkIn,
        LocalDate checkOut,
        BookingStatus bookingStatus,
        String detailStatus
    ) {
        Booking booking = booking(bookingCode, branch, checkIn, checkOut, bookingStatus);
        bookingDetailRepository.saveAndFlush(BookingDetail.builder()
            .booking(booking)
            .room(room)
            .pricePerNight(new BigDecimal("1000000"))
            .numGuests(1)
            .status(detailStatus)
            .build());
        return booking;
    }

    private Invoice invoice(
        String invoiceNumber,
        Booking booking,
        InvoiceStatus status,
        String roomCharge,
        String serviceCharge,
        LocalDateTime issuedAt,
        LocalDateTime closedAt
    ) {
        BigDecimal room = new BigDecimal(roomCharge);
        BigDecimal service = new BigDecimal(serviceCharge);
        BigDecimal total = room.add(service);
        return invoiceRepository.saveAndFlush(Invoice.builder()
            .invoiceNumber(invoiceNumber)
            .booking(booking)
            .roomCharge(room)
            .serviceCharge(service)
            .totalAmount(total)
            .remainingAmount(status == InvoiceStatus.PAID ? BigDecimal.ZERO : total)
            .status(status)
            .issuedAt(issuedAt)
            .closedAt(closedAt)
            .build());
    }

    private Long bookingId(String bookingCode) {
        return bookingRepository.findByBookingCode(bookingCode).orElseThrow().getId();
    }
}
