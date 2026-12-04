package com.hotel.chain.config;

import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.*;
import com.hotel.chain.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DatabaseSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private static final List<String> DEMO_USERNAMES = List.of(
        "admin", "manager_hn", "reception_hn", "housekeeper_hn", "manager_dn", "reception_dn", "customer1"
    );

    private final HotelBranchRepository branchRepository;
    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final AmenityRepository amenityRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final RoomImageRepository roomImageRepository;
    private final PriceListRepository priceListRepository;
    private final BookingRepository bookingRepository;
    private final BookingDetailRepository bookingDetailRepository;
    private final ReviewRepository reviewRepository;
    private final MembershipTierPolicyRepository membershipTierPolicyRepository;
    private final LoyaltyTransactionRepository loyaltyTransactionRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final HotelServiceRepository hotelServiceRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseSeeder(
        HotelBranchRepository branchRepository,
        AccountRepository accountRepository,
        CustomerRepository customerRepository,
        AmenityRepository amenityRepository,
        RoomTypeRepository roomTypeRepository,
        RoomRepository roomRepository,
        RoomImageRepository roomImageRepository,
        PriceListRepository priceListRepository,
        BookingRepository bookingRepository,
        BookingDetailRepository bookingDetailRepository,
        ReviewRepository reviewRepository,
        MembershipTierPolicyRepository membershipTierPolicyRepository,
        LoyaltyTransactionRepository loyaltyTransactionRepository,
        InvoiceRepository invoiceRepository,
        PaymentRepository paymentRepository,
        ServiceCategoryRepository serviceCategoryRepository,
        HotelServiceRepository hotelServiceRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.branchRepository = branchRepository;
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.amenityRepository = amenityRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.roomImageRepository = roomImageRepository;
        this.priceListRepository = priceListRepository;
        this.bookingRepository = bookingRepository;
        this.bookingDetailRepository = bookingDetailRepository;
        this.reviewRepository = reviewRepository;
        this.membershipTierPolicyRepository = membershipTierPolicyRepository;
        this.loyaltyTransactionRepository = loyaltyTransactionRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.serviceCategoryRepository = serviceCategoryRepository;
        this.hotelServiceRepository = hotelServiceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (branchRepository.count() > 0) {
            normalizeExistingDemoData();
            return;
        }

        log.info("Initializing UTEHotel Collection sample database records...");
        String demoPasswordHash = passwordEncoder.encode("123456");

        // 1. Hotel Branches
        HotelBranch hanoi = branchRepository.save(HotelBranch.builder()
            .branchCode("CN-HANOI")
            .branchName("UTEHotel Heritage Hà Nội")
            .address("12 Ngô Quyền, Quận Hoàn Kiếm")
            .city("Hà Nội")
            .phone("024-38221133")
            .email("hanoi@utehotel.vn")
            .starRating(5)
            .imageUrl("https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1200&q=80")
            .description("Khách sạn mang dấu ấn kiến trúc di sản Á Đông giữa trung tâm Hoàn Kiếm, giao hòa cùng nhịp sống tĩnh tại bên Hồ Gươm.")
            .isActive(true)
            .build());

        HotelBranch danang = branchRepository.save(HotelBranch.builder()
            .branchCode("CN-DANANG")
            .branchName("UTEHotel Sanctuary Đà Nẵng")
            .address("88 Võ Nguyên Giáp, Quận Sơn Trà")
            .city("Đà Nẵng")
            .phone("0236-3988776")
            .email("danang@utehotel.vn")
            .starRating(5)
            .imageUrl("https://images.unsplash.com/photo-1571896349842-33c89424de2d?auto=format&fit=crop&w=1200&q=80")
            .description("Khu nghỉ dưỡng sinh thái ẩn mình bên bờ biển Mỹ Khê, kết hợp Pool Villa gỗ đá bản địa, Infinity Pool cùng không gian Wellness Spa biệt lập.")
            .isActive(true)
            .build());

        HotelBranch saigon = branchRepository.save(HotelBranch.builder()
            .branchCode("CN-SAIGON")
            .branchName("UTEHotel Riverside Sài Gòn")
            .address("45 Lê Duẩn, Phường Bến Nghé, Quận 1")
            .city("TP. Hồ Chí Minh")
            .phone("028-38299888")
            .email("saigon@utehotel.vn")
            .starRating(5)
            .imageUrl("https://images.unsplash.com/photo-1551882547-ff40c63fe5fa?auto=format&fit=crop&w=1200&q=80")
            .description("City Residence chuẩn mực tại trung tâm Quận 1 với Executive Lounge trên cao cùng tầm nhìn toàn cảnh sông Sài Gòn.")
            .isActive(true)
            .build());

        // 2. Accounts
        accountRepository.save(Account.builder()
            .username("admin")
            .passwordHash(demoPasswordHash)
            .fullName("Quản Trị Toàn Chuỗi")
            .email("admin@hotelchain.vn")
            .phone("0901111111")
            .role(Role.ROLE_ADMIN)
            .isActive(true)
            .build());

        accountRepository.save(Account.builder()
            .username("manager_hn")
            .passwordHash(demoPasswordHash)
            .fullName("Trần Văn Quản Lý (HN)")
            .email("manager.hn@hotelchain.vn")
            .phone("0902222221")
            .role(Role.ROLE_MANAGER)
            .branch(hanoi)
            .isActive(true)
            .build());

        Account receptionHn = accountRepository.save(Account.builder()
            .username("reception_hn")
            .passwordHash(demoPasswordHash)
            .fullName("Lê Thị Lễ Tân (HN)")
            .email("reception.hn@hotelchain.vn")
            .phone("0903333331")
            .role(Role.ROLE_RECEPTIONIST)
            .branch(hanoi)
            .isActive(true)
            .build());

        accountRepository.save(Account.builder()
            .username("housekeeper_hn")
            .passwordHash(demoPasswordHash)
            .fullName("Nguyễn Thị Buồng Phòng (HN)")
            .email("hk.hn@hotelchain.vn")
            .phone("0904444441")
            .role(Role.ROLE_HOUSEKEEPER)
            .branch(hanoi)
            .isActive(true)
            .build());

        accountRepository.save(Account.builder()
            .username("manager_dn")
            .passwordHash(demoPasswordHash)
            .fullName("Phạm Minh Quản Lý (ĐN)")
            .email("manager.dn@hotelchain.vn")
            .phone("0902222222")
            .role(Role.ROLE_MANAGER)
            .branch(danang)
            .isActive(true)
            .build());

        accountRepository.save(Account.builder()
            .username("reception_dn")
            .passwordHash(demoPasswordHash)
            .fullName("Võ Thị Lễ Tân (ĐN)")
            .email("reception.dn@hotelchain.vn")
            .phone("0903333332")
            .role(Role.ROLE_RECEPTIONIST)
            .branch(danang)
            .isActive(true)
            .build());

        Account customerAcc = accountRepository.save(Account.builder()
            .username("customer1")
            .passwordHash(demoPasswordHash)
            .fullName("Hoàng Văn Khách")
            .email("khach1@gmail.com")
            .phone("0912345678")
            .role(Role.ROLE_CUSTOMER)
            .isActive(true)
            .build());

        // 3. Customers
        Customer cust1 = customerRepository.save(Customer.builder()
            .account(customerAcc)
            .fullName("Hoàng Văn Khách")
            .identityCard("001200000123")
            .phone("0912345678")
            .email("khach1@gmail.com")
            .address("Ba Đình, Hà Nội")
            .vipRank(VipRank.GOLD)
            .totalSpent(new BigDecimal("18500000.00"))
            .loyaltyPoints(650)
            .build());

        Customer cust2 = customerRepository.save(Customer.builder()
            .fullName("Nguyễn Minh Ngọc")
            .identityCard("079200000456")
            .phone("0988776655")
            .email("minhngoc@gmail.com")
            .address("Quận 7, TP.HCM")
            .vipRank(VipRank.PLATINUM)
            .totalSpent(new BigDecimal("36000000.00"))
            .loyaltyPoints(1200)
            .build());

        // 4. Amenities (natural hospitality terminology)
        Amenity wifi = amenityRepository.save(Amenity.builder()
            .amenityCode("WIFI")
            .amenityName("High-speed Wi-Fi")
            .iconClass("bi-wifi")
            .description("Internet cáp quang tốc độ cao toàn khu nghỉ dưỡng")
            .isActive(true)
            .build());

        Amenity tv = amenityRepository.save(Amenity.builder()
            .amenityCode("TV")
            .amenityName("Smart TV 55 inch")
            .iconClass("bi-tv")
            .description("Hệ thống giải trí 4K tích hợp truyền hình quốc tế")
            .isActive(true)
            .build());

        Amenity airCon = amenityRepository.save(Amenity.builder()
            .amenityCode("AIR_CON")
            .amenityName("Climate Control")
            .iconClass("bi-snow")
            .description("Điều hòa hai chiều lọc không khí tự nhiên")
            .isActive(true)
            .build());

        Amenity bathtub = amenityRepository.save(Amenity.builder()
            .amenityCode("BATHTUB")
            .amenityName("Stone Bathtub")
            .iconClass("bi-droplet-fill")
            .description("Bồn tắm đá nguyên khối thiết kế không gian mở")
            .isActive(true)
            .build());

        Amenity minibar = amenityRepository.save(Amenity.builder()
            .amenityCode("MINIBAR")
            .amenityName("Minibar / Espresso")
            .iconClass("bi-cup-straw")
            .description("Minibar chọn lọc cùng máy pha Espresso và trà thảo mộc")
            .isActive(true)
            .build());

        Amenity balcony = amenityRepository.save(Amenity.builder()
            .amenityCode("BALCONY")
            .amenityName("Private Terrace")
            .iconClass("bi-binoculars-fill")
            .description("Ban công riêng hướng biển hoặc toàn cảnh thành phố")
            .isActive(true)
            .build());

        // 5. Room Types
        RoomType hnStd = roomTypeRepository.save(RoomType.builder()
            .branch(hanoi)
            .typeCode("HN-STD")
            .typeName("Standard Heritage Room")
            .maxCapacity(2)
            .numBeds(1)
            .basePrice(new BigDecimal("800000.00"))
            .areaM2(28)
            .description("Phòng nghỉ ấm áp với nội thất gỗ sồi thủ công, ánh sáng tự nhiên cùng không gian làm việc yên tĩnh.")
            .amenities(new LinkedHashSet<>(List.of(wifi, tv, airCon, minibar)))
            .isActive(true)
            .build());

        RoomType hnDlx = roomTypeRepository.save(RoomType.builder()
            .branch(hanoi)
            .typeCode("HN-DLX")
            .typeName("Deluxe Old Quarter View")
            .maxCapacity(2)
            .numBeds(1)
            .basePrice(new BigDecimal("1400000.00"))
            .areaM2(38)
            .description("Hạng phòng sở hữu Private Terrace nhìn xuống phố cổ Hà Nội, kết hợp Stone Bathtub thư giãn riêng tư.")
            .amenities(new LinkedHashSet<>(List.of(wifi, tv, airCon, bathtub, minibar, balcony)))
            .isActive(true)
            .build());

        RoomType hnSui = roomTypeRepository.save(RoomType.builder()
            .branch(hanoi)
            .typeCode("HN-SUI")
            .typeName("Executive Heritage Suite")
            .maxCapacity(4)
            .numBeds(2)
            .basePrice(new BigDecimal("2800000.00"))
            .areaM2(65)
            .description("Suite gồm phòng khách biệt lập, giường King cỡ lớn cùng đặc quyền sử dụng Executive Lounge.")
            .amenities(new LinkedHashSet<>(List.of(wifi, tv, airCon, bathtub, minibar, balcony)))
            .isActive(true)
            .build());

        RoomType dnSup = roomTypeRepository.save(RoomType.builder()
            .branch(danang)
            .typeCode("DN-SUP")
            .typeName("Superior Ocean Pavilion")
            .maxCapacity(2)
            .numBeds(1)
            .basePrice(new BigDecimal("1200000.00"))
            .areaM2(34)
            .description("Pavilion hướng vịnh biển Mỹ Khê với mái hiên đón gió đại dương cùng thiết kế mở hòa mình cùng thiên nhiên.")
            .amenities(new LinkedHashSet<>(List.of(wifi, tv, airCon, minibar, balcony)))
            .isActive(true)
            .build());

        RoomType dnVil = roomTypeRepository.save(RoomType.builder()
            .branch(danang)
            .typeCode("DN-VIL")
            .typeName("Oceanfront Pool Villa")
            .maxCapacity(6)
            .numBeds(3)
            .basePrice(new BigDecimal("5500000.00"))
            .areaM2(125)
            .description("Pool Villa biệt lập sát bờ biển có hồ bơi vô cực riêng, vườn hữu cơ cùng dịch vụ Private Butler 24/7.")
            .amenities(new LinkedHashSet<>(List.of(wifi, tv, airCon, bathtub, minibar, balcony)))
            .isActive(true)
            .build());

        RoomType sgDlx = roomTypeRepository.save(RoomType.builder()
            .branch(saigon)
            .typeCode("SG-DLX")
            .typeName("Premier Skyline Room")
            .maxCapacity(2)
            .numBeds(1)
            .basePrice(new BigDecimal("1650000.00"))
            .areaM2(40)
            .description("Phòng tầng cao sở hữu vách kính toàn cảnh sông Sài Gòn cùng không gian làm việc tiêu chuẩn doanh nhân.")
            .amenities(new LinkedHashSet<>(List.of(wifi, tv, airCon, bathtub, minibar)))
            .isActive(true)
            .build());

        RoomType sgSui = roomTypeRepository.save(RoomType.builder()
            .branch(saigon)
            .typeCode("SG-SUI")
            .typeName("Riverside Diplomatic Suite")
            .maxCapacity(4)
            .numBeds(2)
            .basePrice(new BigDecimal("4200000.00"))
            .areaM2(85)
            .description("Suite tổng thống mang kiến trúc đương đại giữa Quận 1 với phòng tiếp khách riêng cùng Executive Lounge.")
            .amenities(new LinkedHashSet<>(List.of(wifi, tv, airCon, bathtub, minibar, balcony)))
            .isActive(true)
            .build());

        // 6. Physical Rooms
        Room room101Hn = roomRepository.save(Room.builder().branch(hanoi).roomType(hnStd).roomNumber("101").floorNum(1).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());
        roomRepository.save(Room.builder().branch(hanoi).roomType(hnStd).roomNumber("102").floorNum(1).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());
        Room room201Hn = roomRepository.save(Room.builder().branch(hanoi).roomType(hnDlx).roomNumber("201").floorNum(2).status(RoomStatus.RESERVED).cleaningStatus(CleaningStatus.CLEAN).build());
        Room room202Hn = roomRepository.save(Room.builder().branch(hanoi).roomType(hnDlx).roomNumber("202").floorNum(2).status(RoomStatus.OCCUPIED).cleaningStatus(CleaningStatus.CLEAN).build());
        roomRepository.save(Room.builder().branch(hanoi).roomType(hnSui).roomNumber("301").floorNum(3).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());

        roomRepository.save(Room.builder().branch(danang).roomType(dnSup).roomNumber("101").floorNum(1).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());
        roomRepository.save(Room.builder().branch(danang).roomType(dnSup).roomNumber("102").floorNum(1).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());
        roomRepository.save(Room.builder().branch(danang).roomType(dnSup).roomNumber("103").floorNum(1).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());
        roomRepository.save(Room.builder().branch(danang).roomType(dnVil).roomNumber("V01").floorNum(1).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());
        roomRepository.save(Room.builder().branch(danang).roomType(dnVil).roomNumber("V02").floorNum(1).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());

        roomRepository.save(Room.builder().branch(saigon).roomType(sgDlx).roomNumber("501").floorNum(5).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());
        roomRepository.save(Room.builder().branch(saigon).roomType(sgDlx).roomNumber("502").floorNum(5).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());
        roomRepository.save(Room.builder().branch(saigon).roomType(sgSui).roomNumber("801").floorNum(8).status(RoomStatus.AVAILABLE).cleaningStatus(CleaningStatus.CLEAN).build());

        // Danh mục mẫu để lễ tân demo ghi nhận minibar và giặt ủi.
        ServiceCategory minibarCategory = serviceCategoryRepository.save(ServiceCategory.builder()
            .categoryName("Đồ uống minibar").build());
        ServiceCategory laundryCategory = serviceCategoryRepository.save(ServiceCategory.builder()
            .categoryName("Giặt ủi").build());
        for (HotelBranch branch : List.of(hanoi, danang, saigon)) {
            hotelServiceRepository.save(HotelService.builder().branch(branch).category(minibarCategory)
                .serviceCode("COCA").serviceName("Coca-cola").unit("lon")
                .unitPrice(new BigDecimal("35000.00")).isActive(true).build());
            hotelServiceRepository.save(HotelService.builder().branch(branch).category(minibarCategory)
                .serviceCode("WATER").serviceName("Nước suối").unit("chai")
                .unitPrice(new BigDecimal("20000.00")).isActive(true).build());
            hotelServiceRepository.save(HotelService.builder().branch(branch).category(laundryCategory)
                .serviceCode("LAUNDRY").serviceName("Giặt ủi").unit("lần")
                .unitPrice(new BigDecimal("80000.00")).isActive(true).build());
        }

        // 7. Room Images
        seedImagesForRoomType(hnStd,
            "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=1000&q=80",
            "https://images.unsplash.com/photo-1595526114035-0d45ed16cfbf?auto=format&fit=crop&w=1000&q=80");
        seedImagesForRoomType(hnDlx,
            "https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1000&q=80",
            "https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?auto=format&fit=crop&w=1000&q=80");
        seedImagesForRoomType(hnSui,
            "https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1000&q=80",
            "https://images.unsplash.com/photo-1578683010236-d716f9a3f461?auto=format&fit=crop&w=1000&q=80");
        seedImagesForRoomType(dnSup,
            "https://images.unsplash.com/photo-1520250497591-112f2f40a3f4?auto=format&fit=crop&w=1000&q=80",
            "https://images.unsplash.com/photo-1566665797739-1674de7a421a?auto=format&fit=crop&w=1000&q=80");
        seedImagesForRoomType(dnVil,
            "https://images.unsplash.com/photo-1580587771525-78b9dba3b914?auto=format&fit=crop&w=1000&q=80",
            "https://images.unsplash.com/photo-1540541338287-41700207dee6?auto=format&fit=crop&w=1000&q=80");
        seedImagesForRoomType(sgDlx,
            "https://images.unsplash.com/photo-1566665797739-1674de7a421a?auto=format&fit=crop&w=1000&q=80",
            "https://images.unsplash.com/photo-1584622650111-993a426fbf0a?auto=format&fit=crop&w=1000&q=80");
        seedImagesForRoomType(sgSui,
            "https://images.unsplash.com/photo-1578683010236-d716f9a3f461?auto=format&fit=crop&w=1000&q=80",
            "https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1000&q=80");

        // 8. Seasonal Price Lists
        priceListRepository.save(PriceList.builder()
            .branch(danang)
            .roomType(dnSup)
            .priceName("Festive Season 2026")
            .startDate(LocalDate.of(2026, 12, 20))
            .endDate(LocalDate.of(2026, 12, 31))
            .price(new BigDecimal("1450000.00"))
            .isActive(true)
            .build());

        priceListRepository.save(PriceList.builder()
            .branch(hanoi)
            .roomType(hnDlx)
            .priceName("Winter Heritage Season 2026")
            .startDate(LocalDate.of(2026, 12, 20))
            .endDate(LocalDate.of(2026, 12, 31))
            .price(new BigDecimal("1650000.00"))
            .isActive(true)
            .build());

        // 9. Sample Booking and Reviews
        Booking bk1 = bookingRepository.save(Booking.builder()
            .bookingCode("BK-202611-001")
            .branch(hanoi)
            .customer(cust1)
            .createdByStaff(receptionHn)
            .bookingChannel("WEBSITE")
            .checkInDate(LocalDate.of(2026, 11, 13))
            .checkOutDate(LocalDate.of(2026, 11, 15))
            .totalAmount(new BigDecimal("2800000.00"))
            .depositAmount(new BigDecimal("1000000.00"))
            .status(BookingStatus.CHECKED_IN)
            .build());

        bookingDetailRepository.save(BookingDetail.builder()
            .booking(bk1)
            .room(room202Hn)
            .actualCheckIn(LocalDateTime.now().minusDays(1))
            .pricePerNight(new BigDecimal("1400000.00"))
            .numGuests(2)
            .status("CHECKED_IN")
            .build());

        // Đơn CONFIRMED có cọc và phòng vật lý để demo FO03 ngay trên DB mới.
        Booking checkInDemo = bookingRepository.save(Booking.builder()
            .bookingCode("BK-DEMO-CHECKIN")
            .branch(hanoi)
            .customer(cust2)
            .createdByStaff(receptionHn)
            .bookingChannel("DIRECT")
            .checkInDate(LocalDate.now())
            .checkOutDate(LocalDate.now().plusDays(2))
            .totalAmount(new BigDecimal("2800000.00"))
            .depositAmount(new BigDecimal("1400000.00"))
            .status(BookingStatus.CONFIRMED)
            .build());
        bookingDetailRepository.save(BookingDetail.builder()
            .booking(checkInDemo)
            .room(room201Hn)
            .pricePerNight(new BigDecimal("1400000.00"))
            .numGuests(1)
            .status("BOOKED")
            .build());
        Invoice checkInInvoice = invoiceRepository.save(Invoice.builder()
            .invoiceNumber("INV-BK-DEMO-CHECKIN")
            .booking(checkInDemo)
            .roomCharge(new BigDecimal("2800000.00"))
            .depositDeducted(new BigDecimal("1400000.00"))
            .totalAmount(new BigDecimal("2800000.00"))
            .remainingAmount(new BigDecimal("1400000.00"))
            .status(InvoiceStatus.PARTIALLY_PAID)
            .build());
        paymentRepository.save(Payment.builder()
            .invoice(checkInInvoice)
            .amount(new BigDecimal("1400000.00"))
            .paymentMethod(PaymentMethod.CASH)
            .transactionType(TransactionType.DEPOSIT)
            .transactionCode("SEED-BK-DEMO-CHECKIN")
            .paymentStatus(PaymentStatus.SUCCESS)
            .receivedByStaff(receptionHn)
            .build());

        reviewRepository.save(Review.builder()
            .customer(cust1)
            .roomType(hnDlx)
            .ratingStars(5)
            .commentText("Không gian phòng tĩnh lặng, tinh tế trong từng chất liệu gỗ đá. Private Terrace hướng phố cổ Hà Nội rất thư thái, lễ tân check-in nhanh chóng.")
            .imageUrls("https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=600&q=80")
            .status("APPROVED")
            .build());

        reviewRepository.save(Review.builder()
            .customer(cust2)
            .roomType(hnDlx)
            .ratingStars(4)
            .commentText("Cách âm tốt, Sleep Program hỗ trợ giấc ngủ sâu sau ngày công tác dài.")
            .status("APPROVED")
            .build());

        reviewRepository.save(Review.builder()
            .customer(cust2)
            .roomType(dnSup)
            .ratingStars(5)
            .commentText("Kiến trúc hòa quyện với vịnh biển Mỹ Khê, Infinity Pool yên bình vào buổi sáng sớm và đồ ăn Farm-to-Table rất tươi ngon.")
            .imageUrls("https://images.unsplash.com/photo-1520250497591-112f2f40a3f4?auto=format&fit=crop&w=600&q=80")
            .status("APPROVED")
            .build());

        reviewRepository.save(Review.builder()
            .customer(cust1)
            .roomType(dnVil)
            .ratingStars(5)
            .commentText("Pool Villa riêng tư tuyệt đối, vườn hữu cơ xanh mát cùng dịch vụ Concierge chăm sóc từng chi tiết.")
            .status("APPROVED")
            .build());

        seedMembershipPoliciesAndSamplePoints(danang, saigon, cust1);
        seedCheckedOutBookingIfMissing(hanoi, cust1, receptionHn, room101Hn);
        seedOnlineAddOnServicesIfMissing(hanoi, danang, saigon);

        log.info("Sample data initialization completed successfully.");
    }

    private void normalizeExistingDemoData() {
        for (String uname : DEMO_USERNAMES) {
            accountRepository.findByUsername(uname).ifPresent(acc -> {
                if (acc.getPasswordHash() == null || !passwordEncoder.matches("123456", acc.getPasswordHash())) {
                    acc.setPasswordHash(passwordEncoder.encode("123456"));
                    acc.setIsActive(true);
                    accountRepository.save(acc);
                    log.info("Updated password hash for seeded account '{}'", uname);
                }
            });
        }

        branchRepository.findByBranchCode("CN-HANOI").ifPresent(b -> {
            if (b.getBranchName() != null && b.getBranchName().toLowerCase().contains("luxury")) {
                b.setBranchName("UTEHotel Heritage Hà Nội");
                b.setEmail("hanoi@utehotel.vn");
                b.setDescription("Khách sạn mang dấu ấn kiến trúc di sản Á Đông giữa trung tâm Hoàn Kiếm, giao hòa cùng nhịp sống tĩnh tại bên Hồ Gươm.");
                branchRepository.save(b);
            }
        });
        branchRepository.findByBranchCode("CN-DANANG").ifPresent(b -> {
            if (b.getBranchName() != null && b.getBranchName().toLowerCase().contains("luxury")) {
                b.setBranchName("UTEHotel Sanctuary Đà Nẵng");
                b.setEmail("danang@utehotel.vn");
                b.setDescription("Khu nghỉ dưỡng sinh thái ẩn mình bên bờ biển Mỹ Khê, kết hợp Pool Villa gỗ đá bản địa, Infinity Pool cùng không gian Wellness Spa biệt lập.");
                branchRepository.save(b);
            }
        });
        branchRepository.findByBranchCode("CN-SAIGON").ifPresent(b -> {
            if (b.getBranchName() != null && b.getBranchName().toLowerCase().contains("luxury")) {
                b.setBranchName("UTEHotel Riverside Sài Gòn");
                b.setEmail("saigon@utehotel.vn");
                b.setDescription("City Residence chuẩn mực tại trung tâm Quận 1 với Executive Lounge trên cao cùng tầm nhìn toàn cảnh sông Sài Gòn.");
                branchRepository.save(b);
            }
        });

        List<Amenity> amenities = amenityRepository.findAll();
        for (Amenity amenity : amenities) {
            boolean changed = false;
            if (amenity.getAmenityName() != null && amenity.getAmenityName().contains("&")) {
                amenity.setAmenityName(amenity.getAmenityName().replace(" & ", " / ").replace("&", "và"));
                changed = true;
            }
            if (amenity.getDescription() != null && amenity.getDescription().contains("&")) {
                amenity.setDescription(amenity.getDescription().replace(" & ", " cùng ").replace("&", "và"));
                changed = true;
            }
            if (changed) {
                amenityRepository.save(amenity);
            }
        }

        List<RoomImage> images = roomImageRepository.findAll();
        for (RoomImage img : images) {
            if (img.getCaption() != null && img.getCaption().contains("&")) {
                img.setCaption(img.getCaption().replace(" & ", " / ").replace("&", "và"));
                roomImageRepository.save(img);
            }
        }

        List<RoomType> roomTypes = roomTypeRepository.findAll();
        if (!amenities.isEmpty() && !roomTypes.isEmpty()) {
            for (RoomType rt : roomTypes) {
                if (rt.getAmenities() == null || rt.getAmenities().isEmpty()) {
                    Set<Amenity> assigned = new LinkedHashSet<>(amenities.subList(0, Math.min(4, amenities.size())));
                    rt.setAmenities(assigned);
                    roomTypeRepository.save(rt);
                }
            }
        }

        HotelBranch hanoi = branchRepository.findByBranchCode("CN-HANOI").orElse(null);
        HotelBranch danang = branchRepository.findByBranchCode("CN-DANANG").orElse(null);
        HotelBranch saigon = branchRepository.findByBranchCode("CN-SAIGON").orElse(null);
        Customer cust1 = accountRepository.findByUsername("customer1")
            .flatMap(acc -> customerRepository.findByAccountId(acc.getId()))
            .orElse(null);
        Account receptionHn = accountRepository.findByUsername("reception_hn").orElse(null);
        Room room101Hn = hanoi != null
            ? roomRepository.findByBranchIdWithRoomType(hanoi.getId()).stream()
                .filter(r -> "101".equals(r.getRoomNumber()))
                .findFirst()
                .orElse(null)
            : null;
        seedMembershipPoliciesAndSamplePoints(danang, saigon, cust1);
        seedCheckedOutBookingIfMissing(hanoi, cust1, receptionHn, room101Hn);
        seedOnlineAddOnServicesIfMissing(hanoi, danang, saigon);
    }

    private void seedOnlineAddOnServicesIfMissing(HotelBranch... branches) {
        if (branches == null || branches.length == 0) {
            return;
        }
        ServiceCategory addonCategory = serviceCategoryRepository.findAll().stream()
            .filter(c -> "Ẩm thực & Đưa đón".equalsIgnoreCase(c.getCategoryName()))
            .findFirst()
            .orElseGet(() -> serviceCategoryRepository.save(ServiceCategory.builder()
                .categoryName("Ẩm thực & Đưa đón")
                .description("Dịch vụ ẩm thực và đưa đón khách hàng đặt trước trực tuyến.")
                .build()));

        for (HotelBranch branch : branches) {
            if (branch == null) {
                continue;
            }
            if (hotelServiceRepository.findByBranchIdAndServiceCodeIgnoreCase(branch.getId(), "BUFFET_BK").isEmpty()) {
                hotelServiceRepository.save(HotelService.builder()
                    .branch(branch)
                    .category(addonCategory)
                    .serviceCode("BUFFET_BK")
                    .serviceName("Ăn sáng Buffet")
                    .unit("suất")
                    .unitPrice(new BigDecimal("250000.00"))
                    .isActive(true)
                    .build());
            }
            if (hotelServiceRepository.findByBranchIdAndServiceCodeIgnoreCase(branch.getId(), "AIRPORT_PICKUP").isEmpty()) {
                hotelServiceRepository.save(HotelService.builder()
                    .branch(branch)
                    .category(addonCategory)
                    .serviceCode("AIRPORT_PICKUP")
                    .serviceName("Xe đưa đón sân bay")
                    .unit("lượt")
                    .unitPrice(new BigDecimal("450000.00"))
                    .isActive(true)
                    .build());
            }
            retireLegacyAddOnDuplicates(branch);
        }
    }

    private void retireLegacyAddOnDuplicates(HotelBranch branch) {
        if (branch == null || branch.getBranchCode() == null) {
            return;
        }
        serviceCategoryRepository.findByCategoryNameIgnoreCase("Spa & Thư giãn")
            .ifPresent(cat -> {
                if (!serviceCategoryRepository.existsByCategoryNameIgnoreCase("Spa và Thư giãn")) {
                    cat.setCategoryName("Spa và Thư giãn");
                    serviceCategoryRepository.save(cat);
                }
            });
        String suffix = branch.getBranchCode().replace("CN-", "");
        for (String legacyCode : List.of("WATER-" + suffix, "COCA-" + suffix, "BF-" + suffix, "AIRPORT-" + suffix)) {
            hotelServiceRepository.findByBranchIdAndServiceCodeIgnoreCase(branch.getId(), legacyCode)
                .ifPresent(svc -> {
                    if (Boolean.TRUE.equals(svc.getIsActive())) {
                        svc.setIsActive(false);
                        hotelServiceRepository.save(svc);
                    }
                });
        }
        hotelServiceRepository.findByBranchIdAndServiceCodeIgnoreCase(branch.getId(), "SPA60-" + suffix)
            .ifPresent(svc -> {
                if ("lượt".equalsIgnoreCase(svc.getUnit())) {
                    svc.setUnit("buổi");
                    hotelServiceRepository.save(svc);
                }
            });
        hotelServiceRepository.findByBranchIdAndServiceCodeIgnoreCase(branch.getId(), "DECOR-" + suffix)
            .ifPresent(svc -> {
                if (svc.getServiceName() != null && svc.getServiceName().contains("&")) {
                    svc.setServiceName("Trang trí phòng kỷ niệm và Hoa tươi");
                    hotelServiceRepository.save(svc);
                }
            });
    }

    private void seedCheckedOutBookingIfMissing(
        HotelBranch branch,
        Customer customer,
        Account receptionStaff,
        Room room
    ) {
        if (branch == null || customer == null || room == null || bookingRepository.existsByBookingCode("BK-202610-DONE")) {
            return;
        }
        LocalDate checkIn = LocalDate.now().minusDays(10);
        LocalDate checkOut = LocalDate.now().minusDays(8);
        BigDecimal nightlyPrice = room.getRoomType() != null && room.getRoomType().getBasePrice() != null
            ? room.getRoomType().getBasePrice()
            : new BigDecimal("1200000.00");
        BigDecimal total = nightlyPrice.multiply(BigDecimal.valueOf(2));
        BigDecimal deposit = nightlyPrice;

        Booking doneBooking = bookingRepository.save(Booking.builder()
            .bookingCode("BK-202610-DONE")
            .branch(branch)
            .customer(customer)
            .createdByStaff(receptionStaff)
            .bookingChannel("WEBSITE")
            .checkInDate(checkIn)
            .checkOutDate(checkOut)
            .totalAmount(total)
            .depositAmount(deposit)
            .appliedVipRank(customer.getVipRank() != null ? customer.getVipRank() : VipRank.GOLD)
            .loyaltyRewarded(true)
            .status(BookingStatus.CHECKED_OUT)
            .notes("Đơn đã hoàn tất trả phòng mẫu phục vụ kiểm thử đánh giá sau lưu trú (CUST04).")
            .build());

        bookingDetailRepository.save(BookingDetail.builder()
            .booking(doneBooking)
            .room(room)
            .actualCheckIn(checkIn.atTime(14, 0))
            .actualCheckOut(checkOut.atTime(11, 30))
            .pricePerNight(nightlyPrice)
            .numGuests(2)
            .status("CHECKED_OUT")
            .build());

        Invoice doneInvoice = invoiceRepository.save(Invoice.builder()
            .invoiceNumber("INV-BK-202610-DONE")
            .booking(doneBooking)
            .roomCharge(total)
            .depositDeducted(deposit)
            .totalAmount(total)
            .remainingAmount(BigDecimal.ZERO)
            .status(InvoiceStatus.PAID)
            .issuedAt(checkOut.atTime(11, 35))
            .build());

        paymentRepository.save(Payment.builder()
            .invoice(doneInvoice)
            .amount(deposit)
            .paymentMethod(PaymentMethod.BANK_TRANSFER)
            .transactionType(TransactionType.DEPOSIT)
            .transactionCode("SEED-DONE-DEP-01")
            .paymentStatus(PaymentStatus.SUCCESS)
            .receivedByStaff(receptionStaff)
            .build());

        paymentRepository.save(Payment.builder()
            .invoice(doneInvoice)
            .amount(total.subtract(deposit))
            .paymentMethod(PaymentMethod.CASH)
            .transactionType(TransactionType.FINAL_PAYMENT)
            .transactionCode("SEED-DONE-FIN-01")
            .paymentStatus(PaymentStatus.SUCCESS)
            .receivedByStaff(receptionStaff)
            .build());
    }

    private void seedMembershipPoliciesAndSamplePoints(HotelBranch danang, HotelBranch saigon, Customer cust1) {
        if (membershipTierPolicyRepository.findByBranchIsNullOrderByMinTotalSpentAsc().isEmpty()) {
            savePolicyIfMissing(null, VipRank.STANDARD, "Standard Member",
                "0", "0.00", "1.00", 1000, 0,
                "0", 0, false, true, 50, "0",
                "Tích điểm cơ bản x1.0 và tặng +50 điểm thưởng khi đặt giai đoạn mùa cao điểm.");

            savePolicyIfMissing(null, VipRank.SILVER, "Silver Member",
                "5000000", "5.00", "1.20", 1000, 20,
                "0", 1, false, true, 150, "100000",
                "Giảm 5% giá phòng thường, tích điểm x1.2, đổi điểm tối đa 20%, nhận/trả phòng linh hoạt +1 giờ; mùa cao điểm tặng +150 điểm và 100.000 đ credit dịch vụ.");

            savePolicyIfMissing(null, VipRank.GOLD, "Gold Member",
                "15000000", "10.00", "1.50", 1000, 25,
                "200000", 2, true, true, 300, "150000",
                "Giảm 10% giá phòng thường, tích điểm x1.5, đổi điểm tối đa 25%, ưu tiên nâng hạng phòng miễn phí, linh hoạt +2 giờ, tặng 200.000 đ credit dịch vụ; mùa cao điểm tặng thêm +300 điểm và 150.000 đ credit.");

            savePolicyIfMissing(null, VipRank.PLATINUM, "Platinum Member",
                "30000000", "15.00", "2.00", 1000, 30,
                "500000", 4, true, true, 600, "300000",
                "Giảm 15% giá phòng thường, tích điểm x2.0, đổi điểm tối đa 30%, nâng hạng phòng miễn phí khi còn trống, linh hoạt +4 giờ, tặng 500.000 đ credit dịch vụ; mùa cao điểm tặng thêm +600 điểm và 300.000 đ credit.");
        }

        if (danang != null) {
            savePolicyIfMissing(danang, VipRank.GOLD, "Gold Member",
                "15000000", "10.00", "1.50", 1000, 25,
                "300000", 2, true, true, 350, "200000",
                "Đặc quyền Sanctuary Đà Nẵng: Tặng 300.000 đ Spa và Ẩm thực Credit, nâng hạng phòng hướng biển (nếu còn trống), linh hoạt +2 giờ.");

            savePolicyIfMissing(danang, VipRank.PLATINUM, "Platinum Member",
                "30000000", "15.00", "2.00", 1000, 30,
                "700000", 4, true, true, 700, "400000",
                "Đặc quyền Sanctuary Đà Nẵng: Tặng 700.000 đ Spa và Villa Credit, nâng hạng phòng miễn phí, linh hoạt +4 giờ.");
        }

        if (saigon != null) {
            savePolicyIfMissing(saigon, VipRank.GOLD, "Gold Member",
                "15000000", "10.00", "1.50", 1000, 25,
                "250000", 3, true, true, 300, "150000",
                "Đặc quyền Riverside Sài Gòn: Tặng 250.000 đ Lounge Credit và trả phòng muộn linh hoạt +3 giờ cho lịch công tác.");
        }

        if (cust1 != null) {
            boolean updated = false;
            if (cust1.getTotalSpent() == null || cust1.getTotalSpent().compareTo(BigDecimal.ZERO) == 0) {
                cust1.setTotalSpent(new BigDecimal("18500000.00"));
                updated = true;
            }
            if (cust1.getLoyaltyPoints() == null || cust1.getLoyaltyPoints() == 0) {
                cust1.setLoyaltyPoints(650);
                updated = true;
            }
            if (updated) {
                cust1 = customerRepository.save(cust1);
                if (loyaltyTransactionRepository.findTop30ByCustomerIdOrderByCreatedAtDescIdDesc(cust1.getId()).isEmpty()) {
                    loyaltyTransactionRepository.save(LoyaltyTransaction.builder()
                        .customer(cust1)
                        .transactionType(LoyaltyTransactionType.EARN)
                        .pointsDelta(650)
                        .balanceAfter(cust1.getSafeLoyaltyPoints())
                        .amountReferenceVnd(cust1.getSafeTotalSpent())
                        .description("Điểm tích lũy hội viên Gold Member từ các kỳ lưu trú trước")
                        .build());
                }
            }
        }
    }

    private void savePolicyIfMissing(
        HotelBranch branch,
        VipRank rank,
        String tierName,
        String minSpent,
        String discountPercent,
        String multiplier,
        int redeemValueVnd,
        int redeemMaxPercent,
        String serviceCredit,
        int flexibleHours,
        boolean allowUpgrade,
        boolean blockSeasonal,
        int seasonalBonusPoints,
        String seasonalBonusCredit,
        String perkSummary
    ) {
        String key = MembershipTierPolicy.buildScopeKey(branch != null ? branch.getId() : null, rank);
        if (membershipTierPolicyRepository.findByPolicyScopeKey(key).isPresent()) {
            return;
        }
        membershipTierPolicyRepository.save(MembershipTierPolicy.builder()
            .policyScopeKey(key)
            .branch(branch)
            .vipRank(rank)
            .tierName(tierName)
            .minTotalSpent(new BigDecimal(minSpent))
            .discountPercent(new BigDecimal(discountPercent))
            .pointsMultiplier(new BigDecimal(multiplier))
            .pointRedeemValueVnd(redeemValueVnd)
            .redeemMaxPercent(redeemMaxPercent)
            .serviceCreditAmount(new BigDecimal(serviceCredit))
            .flexibleHours(flexibleHours)
            .allowFreeUpgrade(allowUpgrade)
            .blockDiscountOnSeasonal(blockSeasonal)
            .seasonalBonusPoints(seasonalBonusPoints)
            .seasonalBonusCredit(new BigDecimal(seasonalBonusCredit))
            .perkSummary(perkSummary)
            .isActive(true)
            .build());
    }

    private void seedImagesForRoomType(RoomType rt, String primaryUrl, String secondaryUrl) {
        roomImageRepository.save(RoomImage.builder()
            .roomType(rt)
            .imageUrl(primaryUrl)
            .caption(rt.getTypeName() + " / Main Living Space")
            .isPrimary(true)
            .displayOrder(1)
            .build());

        roomImageRepository.save(RoomImage.builder()
            .roomType(rt)
            .imageUrl(secondaryUrl)
            .caption(rt.getTypeName() + " / Natural Light and View")
            .isPrimary(false)
            .displayOrder(2)
            .build());

        roomImageRepository.save(RoomImage.builder()
            .roomType(rt)
            .imageUrl("https://images.unsplash.com/photo-1584622650111-993a426fbf0a?auto=format&fit=crop&w=1000&q=80")
            .caption(rt.getTypeName() + " / Stone Bath Sanctuary")
            .isPrimary(false)
            .displayOrder(3)
            .build());
    }
}
