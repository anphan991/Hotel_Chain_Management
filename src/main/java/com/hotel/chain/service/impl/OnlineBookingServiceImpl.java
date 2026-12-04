package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.BookingHoldRequest;
import com.hotel.chain.dto.request.MembershipQuoteRequest;
import com.hotel.chain.dto.request.OnlineBookingCreateRequest;
import com.hotel.chain.dto.request.OnlineServiceSelectionRequest;
import com.hotel.chain.dto.response.*;
import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.exception.RoomUnavailableException;
import com.hotel.chain.repository.*;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.OnlineBookingService;
import com.hotel.chain.service.RoomSearchService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OnlineBookingServiceImpl implements OnlineBookingService {

    private static final long HOLD_DURATION_MINUTES = 15L;
    private static final BigDecimal ONLINE_DEPOSIT_RATE = new BigDecimal("0.50");
    private static final EnumSet<BookingStatus> ACTIVE_BOOKING_STATUSES = EnumSet.of(
        BookingStatus.PENDING,
        BookingStatus.CONFIRMED,
        BookingStatus.CHECKED_IN
    );
    private static final String DEFAULT_ROOM_IMAGE =
        "https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=400&q=80";

    private final Map<String, HoldSessionRecord> activeHolds = new ConcurrentHashMap<>();
    private final Object holdLock = new Object();

    private final RoomSearchService roomSearchService;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final RoomImageRepository roomImageRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final BookingRepository bookingRepository;
    private final BookingDetailRepository bookingDetailRepository;
    private final InvoiceRepository invoiceRepository;
    private final HotelServiceRepository hotelServiceRepository;
    private final ServiceUsageRepository serviceUsageRepository;
    private final ReviewRepository reviewRepository;
    private final MembershipService membershipService;

    public OnlineBookingServiceImpl(
        RoomSearchService roomSearchService,
        RoomTypeRepository roomTypeRepository,
        RoomRepository roomRepository,
        RoomImageRepository roomImageRepository,
        CustomerRepository customerRepository,
        AccountRepository accountRepository,
        BookingRepository bookingRepository,
        BookingDetailRepository bookingDetailRepository,
        InvoiceRepository invoiceRepository,
        HotelServiceRepository hotelServiceRepository,
        ServiceUsageRepository serviceUsageRepository,
        ReviewRepository reviewRepository,
        MembershipService membershipService
    ) {
        this.roomSearchService = roomSearchService;
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.roomImageRepository = roomImageRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.bookingRepository = bookingRepository;
        this.bookingDetailRepository = bookingDetailRepository;
        this.invoiceRepository = invoiceRepository;
        this.hotelServiceRepository = hotelServiceRepository;
        this.serviceUsageRepository = serviceUsageRepository;
        this.reviewRepository = reviewRepository;
        this.membershipService = membershipService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OnlineServiceOptionDTO> getAvailableOnlineServices(Long branchId) {
        if (branchId == null) {
            return Collections.emptyList();
        }
        List<HotelService> activeServices = hotelServiceRepository.findActiveWithCategoryByBranchId(branchId);
        boolean hasDetailedLaundry = activeServices.stream()
            .anyMatch(s -> s.getServiceCode() != null && s.getServiceCode().toUpperCase(Locale.ROOT).startsWith("LAUNDRY-"));
        return activeServices.stream()
            .filter(s -> isOnlineAddOnEligible(s, hasDetailedLaundry))
            .sorted(Comparator.comparingInt(this::onlineServiceDisplayOrder)
                .thenComparing(s -> s.getServiceName() == null ? "" : s.getServiceName()))
            .map(s -> OnlineServiceOptionDTO.builder()
                .id(s.getId())
                .serviceCode(s.getServiceCode())
                .serviceName(s.getServiceName())
                .categoryName(s.getCategory() != null ? s.getCategory().getCategoryName() : "Dịch vụ chi nhánh")
                .unit(s.getUnit())
                .unitPrice(s.getUnitPrice())
                .build())
            .toList();
    }

    private boolean isOnlineAddOnEligible(HotelService service, boolean hasDetailedLaundry) {
        if (service == null) {
            return false;
        }
        String code = service.getServiceCode() != null ? service.getServiceCode().trim().toUpperCase(Locale.ROOT) : "";
        if (code.equals("COCA") || code.equals("WATER")
            || code.startsWith("WATER-") || code.startsWith("COCA-")
            || code.startsWith("BF-") || code.startsWith("AIRPORT-")) {
            return false;
        }
        if (hasDetailedLaundry && code.equals("LAUNDRY")) {
            return false;
        }
        String cat = service.getCategory() != null && service.getCategory().getCategoryName() != null
            ? service.getCategory().getCategoryName().toLowerCase(Locale.ROOT)
            : "";
        return !cat.contains("minibar") && !cat.contains("đồ uống");
    }

    private int onlineServiceDisplayOrder(HotelService service) {
        String code = service.getServiceCode() != null ? service.getServiceCode().trim().toUpperCase(Locale.ROOT) : "";
        return switch (code) {
            case "BUFFET_BK" -> 1;
            case "AIRPORT_PICKUP" -> 2;
            default -> {
                if (code.startsWith("LAUNDRY-")) yield 3;
                if (code.startsWith("SPA60-")) yield 4;
                if (code.startsWith("EXTRABED-")) yield 5;
                if (code.startsWith("DECOR-")) yield 6;
                if (code.startsWith("LATECO-")) yield 7;
                yield 10;
            }
        };
    }

    @Override
    @Transactional(readOnly = true)
    public BookingPricingQuoteDTO calculateBookingQuote(MembershipQuoteRequest request, Long authenticatedAccountId) {
        RoomType roomType = roomTypeRepository.findActiveByIdWithBranchAndAmenities(request.getRoomTypeId())
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hạng phòng được chọn."));
        if (request.getBranchId() != null && !request.getBranchId().equals(roomType.getBranch().getId())) {
            throw new ResourceNotFoundException("Hạng phòng không thuộc chi nhánh đã chọn.");
        }
        int requestedQuantity = request.getQuantity() != null && request.getQuantity() > 0 ? request.getQuantity() : 1;
        int requestedGuests = request.getNumGuests() != null && request.getNumGuests() > 0 ? request.getNumGuests() : 2;
        BookingPricingQuoteDTO quote = membershipService.calculateQuote(
            roomType.getId(),
            request.getCheckInDate(),
            request.getCheckOutDate(),
            requestedQuantity,
            requestedGuests,
            request.getPointsToRedeem(),
            authenticatedAccountId
        );
        List<ResolvedServiceSelection> resolvedServices = resolveSelectedServices(
            roomType.getBranch().getId(), request.getSelectedServices()
        );
        applySelectedServicesToQuote(quote, resolvedServices);
        return quote;
    }

    @Override
    @Transactional(readOnly = true)
    public BookingHoldResponseDTO holdRooms(BookingHoldRequest request, Long authenticatedAccountId) {
        roomSearchService.validateDateRange(request.getCheckInDate(), request.getCheckOutDate());

        int requestedQuantity = request.getQuantity() != null && request.getQuantity() > 0 ? request.getQuantity() : 1;
        int requestedGuests = request.getNumGuests() != null && request.getNumGuests() > 0 ? request.getNumGuests() : 2;

        RoomType roomType = roomTypeRepository.findActiveByIdWithBranchAndAmenities(request.getRoomTypeId())
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hạng phòng được chọn hoặc hạng phòng đã ngừng hoạt động."));

        if (request.getBranchId() != null && !request.getBranchId().equals(roomType.getBranch().getId())) {
            throw new ResourceNotFoundException("Hạng phòng không thuộc chi nhánh đã chọn.");
        }

        BookingPricingQuoteDTO quote = membershipService.calculateQuote(
            roomType.getId(),
            request.getCheckInDate(),
            request.getCheckOutDate(),
            requestedQuantity,
            requestedGuests,
            request.getPointsToRedeem(),
            authenticatedAccountId
        );
        List<ResolvedServiceSelection> resolvedServices = resolveSelectedServices(
            roomType.getBranch().getId(), request.getSelectedServices()
        );
        applySelectedServicesToQuote(quote, resolvedServices);

        long nights = quote.getTotalNights();
        boolean useMemberRate = quote.isAuthenticatedMember();
        BigDecimal nightlyPrice = quote.getEffectiveNightlyPrice();
        BigDecimal totalAmount = quote.getFinalTotalAmount();
        BigDecimal requiredDeposit = quote.getRequiredDeposit();

        synchronized (holdLock) {
            purgeExpiredHolds();

            List<Room> availableRooms = findAvailablePhysicalRoomsLocked(
                roomType.getId(),
                request.getCheckInDate(),
                request.getCheckOutDate()
            );

            if (availableRooms.size() < requestedQuantity) {
                throw new RoomUnavailableException(
                    "Hạng phòng " + roomType.getTypeName() + " hiện chỉ còn "
                        + availableRooms.size() + " phòng trống trong khoảng ngày này."
                );
            }

            List<Room> selectedRooms = availableRooms.subList(0, requestedQuantity);
            List<Long> lockedRoomIds = selectedRooms.stream().map(Room::getId).toList();
            List<String> lockedRoomNumbers = selectedRooms.stream().map(Room::getRoomNumber).toList();

            String holdSessionId = generateHoldSessionId();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime expiresAt = now.plusMinutes(HOLD_DURATION_MINUTES);

            HoldSessionRecord record = new HoldSessionRecord(
                holdSessionId,
                roomType.getBranch().getId(),
                roomType.getBranch().getBranchName(),
                roomType.getId(),
                roomType.getTypeName(),
                requestedQuantity,
                requestedGuests,
                lockedRoomIds,
                lockedRoomNumbers,
                request.getCheckInDate(),
                request.getCheckOutDate(),
                nights,
                useMemberRate,
                nightlyPrice,
                totalAmount,
                requiredDeposit,
                quote,
                expiresAt
            );
            activeHolds.put(holdSessionId, record);

            return toHoldResponseDTO(record, now);
        }
    }

    @Override
    public BookingHoldResponseDTO getActiveHold(String holdSessionId) {
        if (!StringUtils.hasText(holdSessionId)) {
            throw new ResourceNotFoundException("Không tìm thấy mã phiên giữ phòng.");
        }
        synchronized (holdLock) {
            purgeExpiredHolds();
            HoldSessionRecord record = activeHolds.get(holdSessionId.trim());
            if (record == null) {
                throw new ResourceNotFoundException("Phiên giữ phòng đã hết hạn sau 15 phút hoặc không tồn tại.");
            }
            return toHoldResponseDTO(record, LocalDateTime.now());
        }
    }

    @Override
    @Transactional
    public OnlineBookingResponseDTO createOnlineBooking(OnlineBookingCreateRequest request, Long authenticatedAccountId) {
        roomSearchService.validateDateRange(request.getCheckInDate(), request.getCheckOutDate());

        int requestedQuantity = request.getQuantity() != null && request.getQuantity() > 0 ? request.getQuantity() : 1;
        int requestedGuests = request.getNumGuests() != null && request.getNumGuests() > 0 ? request.getNumGuests() : 2;

        RoomType roomType = roomTypeRepository.findActiveByIdWithBranchAndAmenities(request.getRoomTypeId())
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hạng phòng được chọn."));

        if (request.getBranchId() != null && !request.getBranchId().equals(roomType.getBranch().getId())) {
            throw new ResourceNotFoundException("Hạng phòng không thuộc chi nhánh đã chọn.");
        }

        BookingPricingQuoteDTO quote = membershipService.calculateQuote(
            roomType.getId(),
            request.getCheckInDate(),
            request.getCheckOutDate(),
            requestedQuantity,
            requestedGuests,
            request.getPointsToRedeem(),
            authenticatedAccountId
        );
        List<ResolvedServiceSelection> resolvedServices = resolveSelectedServices(
            roomType.getBranch().getId(), request.getSelectedServices()
        );
        applySelectedServicesToQuote(quote, resolvedServices);

        List<Room> lockedPhysicalRooms;
        BigDecimal nightlyPrice = quote.getEffectiveNightlyPrice();
        long totalNights = quote.getTotalNights();
        LocalDateTime holdExpiresAt = LocalDateTime.now().plusMinutes(HOLD_DURATION_MINUTES);
        boolean useMemberRate = quote.isAuthenticatedMember();

        synchronized (holdLock) {
            purgeExpiredHolds();
            HoldSessionRecord existingHold = StringUtils.hasText(request.getHoldSessionId())
                ? activeHolds.get(request.getHoldSessionId().trim())
                : null;

            boolean holdMatchesRequest = existingHold != null
                && existingHold.memberApplied() == useMemberRate
                && existingHold.roomTypeId().equals(roomType.getId())
                && existingHold.quantity().equals(requestedQuantity)
                && existingHold.checkInDate().equals(request.getCheckInDate())
                && existingHold.checkOutDate().equals(request.getCheckOutDate());

            if (holdMatchesRequest) {
                List<Room> roomsFromHold = roomRepository.findAllById(existingHold.lockedRoomIds());
                if (roomsFromHold.size() < requestedQuantity || hasDbBookingOverlap(
                    existingHold.lockedRoomIds(), roomType.getId(), request.getCheckInDate(), request.getCheckOutDate())) {
                    activeHolds.remove(existingHold.holdSessionId());
                    throw new RoomUnavailableException("Phòng trong phiên giữ chỗ vừa được đặt hết. Vui lòng kiểm tra lại phòng trống.");
                }
                lockedPhysicalRooms = roomsFromHold;
                holdExpiresAt = existingHold.expiresAt();
                activeHolds.remove(existingHold.holdSessionId());
            } else {
                List<Room> availableRooms = findAvailablePhysicalRoomsLocked(
                    roomType.getId(),
                    request.getCheckInDate(),
                    request.getCheckOutDate()
                );
                if (availableRooms.size() < requestedQuantity) {
                    throw new RoomUnavailableException(
                        "Hạng phòng " + roomType.getTypeName() + " hiện không còn đủ " + requestedQuantity + " phòng trống."
                    );
                }
                lockedPhysicalRooms = availableRooms.subList(0, requestedQuantity);
            }
        }

        Customer customer = resolveOrUpdateCustomer(request, authenticatedAccountId);
        HotelBranch branch = roomType.getBranch();
        String normalizedNotes = StringUtils.hasText(request.getNotes()) ? request.getNotes().trim() : null;
        String requestedPerksText = buildRequestedPerksText(request, quote);

        // Kiểm tra xem có đơn PENDING hiện tại cùng chi nhánh và cùng ngày để gộp chung phòng hay không
        Booking mergeTarget = findMergeablePendingBooking(request, branch.getId(), authenticatedAccountId);
        Booking savedBooking;

        if (mergeTarget != null) {
            mergeTarget.setCustomer(customer);
            mergeTarget.setPaymentLocked(false);
            mergeTarget.setHoldExpiresAt(null);
            if (StringUtils.hasText(normalizedNotes)) {
                String oldNotes = mergeTarget.getNotes();
                if (!StringUtils.hasText(oldNotes)) {
                    mergeTarget.setNotes(normalizedNotes);
                } else if (!oldNotes.contains(normalizedNotes)) {
                    mergeTarget.setNotes(oldNotes + "; " + normalizedNotes);
                }
            }
            BookingDetail firstMergedDetail = null;
            for (Room room : lockedPhysicalRooms) {
                BookingDetail savedDetail = bookingDetailRepository.save(BookingDetail.builder()
                    .booking(mergeTarget)
                    .room(room)
                    .pricePerNight(nightlyPrice)
                    .numGuests(requestedGuests)
                    .status("BOOKED")
                    .build());
                if (firstMergedDetail == null) {
                    firstMergedDetail = savedDetail;
                }
            }
            persistSelectedServices(firstMergedDetail, resolvedServices);
            mergeMembershipSnapshot(mergeTarget, quote, requestedPerksText);
            if (quote.getPointsUsed() > 0 && customer.getSafeLoyaltyPoints() >= quote.getPointsUsed()) {
                int alreadyUsed = mergeTarget.getPointsUsed() != null ? mergeTarget.getPointsUsed() : 0;
                BigDecimal alreadyDiscount = mergeTarget.getPointsDiscountAmount() != null
                    ? mergeTarget.getPointsDiscountAmount() : BigDecimal.ZERO;
                membershipService.reserveRedeemedPoints(customer, mergeTarget, quote.getPointsUsed(), quote.getPointsDiscountAmount());
                mergeTarget.setPointsUsed(alreadyUsed + quote.getPointsUsed());
                mergeTarget.setPointsDiscountAmount(alreadyDiscount.add(quote.getPointsDiscountAmount()));
                bookingRepository.save(mergeTarget);
            }
            savedBooking = recalculatePendingBookingTotals(mergeTarget);
        } else {
            BigDecimal newTotalAmount = quote.getFinalTotalAmount();
            BigDecimal newDepositAmount = quote.getRequiredDeposit();

            savedBooking = bookingRepository.save(Booking.builder()
                .bookingCode(generateBookingCode())
                .branch(branch)
                .customer(customer)
                .bookingChannel("WEBSITE")
                .checkInDate(request.getCheckInDate())
                .checkOutDate(request.getCheckOutDate())
                .totalAmount(newTotalAmount)
                .depositAmount(newDepositAmount)
                .appliedVipRank(quote.getAppliedVipRank())
                .tierDiscountPercent(quote.getTierDiscountPercent())
                .tierDiscountAmount(quote.getTierDiscountAmount())
                .pointsUsed(0)
                .pointsDiscountAmount(BigDecimal.ZERO)
                .seasonalDiscountBlocked(quote.isSeasonalDiscountBlocked())
                .seasonalBonusPoints(quote.getSeasonalBonusPoints())
                .serviceCreditGranted(quote.getServiceCreditGranted())
                .flexibleHoursGranted(quote.getFlexibleHoursGranted())
                .upgradeEligible(quote.isUpgradeEligible())
                .requestedPerks(requestedPerksText)
                .status(BookingStatus.PENDING)
                .notes(normalizedNotes)
                .build());

            if (quote.getPointsUsed() > 0) {
                membershipService.reserveRedeemedPoints(
                    customer, savedBooking, quote.getPointsUsed(), quote.getPointsDiscountAmount()
                );
                savedBooking = bookingRepository.save(savedBooking);
            }

            BookingDetail firstSavedDetail = null;
            for (Room room : lockedPhysicalRooms) {
                BookingDetail savedDetail = bookingDetailRepository.save(BookingDetail.builder()
                    .booking(savedBooking)
                    .room(room)
                    .pricePerNight(nightlyPrice)
                    .numGuests(requestedGuests)
                    .status("BOOKED")
                    .build());
                if (firstSavedDetail == null) {
                    firstSavedDetail = savedDetail;
                }
            }
            persistSelectedServices(firstSavedDetail, resolvedServices);

            BigDecimal totalDiscount = safeAmount(savedBooking.getTierDiscountAmount())
                .add(safeAmount(savedBooking.getPointsDiscountAmount()));
            BigDecimal serviceChargeTotal = safeAmount(quote.getServiceChargeTotal());
            BigDecimal serviceCreditApplied = safeAmount(quote.getServiceCreditApplied());
            BigDecimal grossRoomCharge = newTotalAmount
                .add(totalDiscount)
                .add(serviceCreditApplied)
                .subtract(serviceChargeTotal)
                .max(BigDecimal.ZERO);

            invoiceRepository.save(Invoice.builder()
                .invoiceNumber(generateInvoiceNumber())
                .booking(savedBooking)
                .roomCharge(grossRoomCharge)
                .serviceCharge(serviceChargeTotal)
                .discountAmount(totalDiscount)
                .serviceCreditApplied(serviceCreditApplied)
                .depositDeducted(BigDecimal.ZERO)
                .totalAmount(newTotalAmount)
                .remainingAmount(newTotalAmount)
                .status(InvoiceStatus.UNPAID)
                .build());
        }

        List<String> sessionCodes = collectSessionCodes(request, savedBooking.getBookingCode());
        SessionBookingsSummaryDTO sessionSummary = getSessionBookingsSummary(sessionCodes, authenticatedAccountId);

        List<BookingDetail> savedDetails = bookingDetailRepository.findByBookingId(savedBooking.getId()).stream()
            .filter(d -> !"CANCELLED".equalsIgnoreCase(d.getStatus()))
            .toList();
        List<BookedRoomItemDTO> bookedItems = mapDetailsToItems(savedBooking, savedDetails);
        List<String> allRoomNumbers = bookedItems.stream().map(BookedRoomItemDTO::getRoomNumber).toList();
        List<ServiceUsage> bookingUsages = serviceUsageRepository.findDetailedByBookingId(savedBooking.getId());
        BigDecimal totalServiceCharge = sumServiceUsages(bookingUsages);
        BigDecimal appliedServiceCredit = totalServiceCharge.min(safeAmount(savedBooking.getServiceCreditGranted()));

        return OnlineBookingResponseDTO.builder()
            .bookingId(savedBooking.getId())
            .bookingCode(savedBooking.getBookingCode())
            .holdSessionId(request.getHoldSessionId())
            .branchId(branch.getId())
            .branchName(branch.getBranchName())
            .branchAddress(branch.getAddress() + ", " + branch.getCity())
            .branchPhone(branch.getPhone())
            .roomTypeId(roomType.getId())
            .roomTypeName(roomType.getTypeName())
            .quantity(Math.max(1, savedDetails.size()))
            .numGuests(requestedGuests)
            .roomNumbers(allRoomNumbers)
            .customerName(customer.getFullName())
            .customerPhone(customer.getPhone())
            .customerEmail(customer.getEmail())
            .customerIdentityCard(customer.getIdentityCard())
            .checkInDate(savedBooking.getCheckInDate())
            .checkOutDate(savedBooking.getCheckOutDate())
            .totalNights(totalNights)
            .nightlyPrice(nightlyPrice)
            .totalAmount(savedBooking.getTotalAmount())
            .depositAmount(savedBooking.getDepositAmount())
            .status(savedBooking.getStatus())
            .statusLabel("Chờ xác nhận dịch vụ")
            .notes(savedBooking.getNotes())
            .createdAt(savedBooking.getCreatedAt())
            .expiresAt(holdExpiresAt)
            .bookedItems(bookedItems)
            .allSessionItems(sessionSummary.getItems())
            .allSessionBookingCodes(sessionSummary.getBookingCodes())
            .combinedTotalAmount(sessionSummary.getTotalAmount())
            .combinedDepositAmount(sessionSummary.getTotalDeposit())
            .appliedVipRank(savedBooking.getAppliedVipRank())
            .tierName(savedBooking.getAppliedVipRank() != null ? savedBooking.getAppliedVipRank().getDisplayName() : "Khách vãng lai")
            .tierDiscountPercent(savedBooking.getTierDiscountPercent())
            .tierDiscountAmount(savedBooking.getTierDiscountAmount())
            .pointsUsed(savedBooking.getPointsUsed())
            .pointsDiscountAmount(savedBooking.getPointsDiscountAmount())
            .seasonalDiscountBlocked(savedBooking.getSeasonalDiscountBlocked())
            .seasonalBonusPoints(savedBooking.getSeasonalBonusPoints())
            .serviceCreditGranted(savedBooking.getServiceCreditGranted())
            .flexibleHoursGranted(savedBooking.getFlexibleHoursGranted())
            .upgradeEligible(savedBooking.getUpgradeEligible())
            .requestedPerks(savedBooking.getRequestedPerks())
            .serviceChargeTotal(totalServiceCharge)
            .serviceCreditApplied(appliedServiceCredit)
            .selectedServices(mapServiceUsagesToItems(bookingUsages))
            .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerPrefillDTO getCustomerPrefill(Long authenticatedAccountId) {
        if (authenticatedAccountId == null) {
            return null;
        }
        Optional<Customer> customerOpt = customerRepository.findByAccountId(authenticatedAccountId);
        if (customerOpt.isPresent()) {
            Customer c = customerOpt.get();
            VipRank rank = c.getVipRank() != null ? c.getVipRank() : VipRank.STANDARD;
            MembershipTierPolicyDTO chainPolicy = membershipService.resolveEffectivePolicy(null, rank);
            return CustomerPrefillDTO.builder()
                .customerId(c.getId())
                .fullName(c.getFullName())
                .phone(c.getPhone())
                .email(c.getEmail())
                .identityCard(c.getIdentityCard())
                .vipRankLabel(rank.name())
                .vipRankDisplayName(chainPolicy.getTierName())
                .discountPercent(chainPolicy.getDiscountPercent().doubleValue())
                .loyaltyPoints(c.getSafeLoyaltyPoints())
                .totalSpent(c.getSafeTotalSpent())
                .build();
        }
        return accountRepository.findById(authenticatedAccountId)
            .map(acc -> {
                MembershipTierPolicyDTO stdPolicy = membershipService.resolveEffectivePolicy(null, VipRank.STANDARD);
                return CustomerPrefillDTO.builder()
                    .fullName(acc.getFullName())
                    .phone(acc.getPhone())
                    .email(acc.getEmail())
                    .vipRankLabel(VipRank.STANDARD.name())
                    .vipRankDisplayName(stdPolicy.getTierName())
                    .discountPercent(stdPolicy.getDiscountPercent().doubleValue())
                    .loyaltyPoints(0)
                    .totalSpent(BigDecimal.ZERO)
                    .build();
            })
            .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public OnlineBookingResponseDTO getBookingByCode(String bookingCode) {
        Booking booking = bookingRepository.findDetailedByBookingCode(bookingCode)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt phòng với mã: " + bookingCode));

        List<BookingDetail> allDetails = booking.getBookingDetails() != null
            ? booking.getBookingDetails()
            : bookingDetailRepository.findByBookingId(booking.getId());
        return mapBookingToResponseDto(
            booking, allDetails, serviceUsageRepository.findDetailedByBookingId(booking.getId())
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<OnlineBookingResponseDTO> getCustomerBookings(Long authenticatedAccountId) {
        if (authenticatedAccountId == null) {
            return Collections.emptyList();
        }
        Optional<Customer> customerOpt = customerRepository.findByAccountId(authenticatedAccountId);
        if (customerOpt.isEmpty()) {
            return Collections.emptyList();
        }
        List<Booking> bookings = bookingRepository.findDetailedByCustomerIdOrderByCreatedAtDesc(customerOpt.get().getId());
        if (bookings.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> bookingIds = bookings.stream().map(Booking::getId).toList();
        Map<Long, Review> reviewByBookingId = new HashMap<>();
        for (Review review : reviewRepository.findByBookingIdIn(bookingIds)) {
            if (review.getBooking() != null) {
                reviewByBookingId.put(review.getBooking().getId(), review);
            }
        }
        Map<Long, List<ServiceUsage>> usagesByBookingId = new HashMap<>();
        for (ServiceUsage su : serviceUsageRepository.findDetailedByBookingIdIn(bookingIds)) {
            if (su.getBookingDetail() != null && su.getBookingDetail().getBooking() != null) {
                usagesByBookingId
                    .computeIfAbsent(su.getBookingDetail().getBooking().getId(), k -> new ArrayList<>())
                    .add(su);
            }
        }
        List<OnlineBookingResponseDTO> results = new ArrayList<>(bookings.size());
        for (Booking booking : bookings) {
            List<BookingDetail> details = booking.getBookingDetails() != null
                ? booking.getBookingDetails()
                : Collections.emptyList();
            OnlineBookingResponseDTO dto = mapBookingToResponseDto(
                booking, details, usagesByBookingId.getOrDefault(booking.getId(), Collections.emptyList())
            );
            applyReviewMetadata(dto, booking.getStatus(), reviewByBookingId.get(booking.getId()));
            results.add(dto);
        }
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public OnlineBookingResponseDTO getCustomerBookingDetail(Long bookingId, Long authenticatedAccountId) {
        if (authenticatedAccountId == null) {
            throw new AccessDeniedException("Vui lòng đăng nhập để xem chi tiết đơn đặt phòng.");
        }
        Booking booking = bookingRepository.findDetailedById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt phòng #" + bookingId));
        Account ownerAccount = booking.getCustomer() != null ? booking.getCustomer().getAccount() : null;
        if (ownerAccount == null || !authenticatedAccountId.equals(ownerAccount.getId())) {
            throw new AccessDeniedException("Bạn không có quyền xem đơn đặt phòng này.");
        }
        List<BookingDetail> details = booking.getBookingDetails() != null
            ? booking.getBookingDetails()
            : Collections.emptyList();
        OnlineBookingResponseDTO dto = mapBookingToResponseDto(
            booking, details, serviceUsageRepository.findDetailedByBookingId(booking.getId())
        );
        applyReviewMetadata(dto, booking.getStatus(), reviewRepository.findByBookingId(booking.getId()).orElse(null));
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public OnlineBookingResponseDTO lookupBookingByCodeAndPhone(String bookingCode, String phone) {
        boolean en = com.hotel.chain.service.I18nTextService.isCurrentLocaleEn();
        if (!StringUtils.hasText(bookingCode) || !StringUtils.hasText(phone)) {
            throw new IllegalArgumentException(
                en ? "Please enter both booking code and contact phone number."
                    : "Vui lòng nhập đầy đủ mã đơn và số điện thoại liên hệ."
            );
        }
        String normalizedCode = bookingCode.trim();
        String normalizedPhone = phone.trim();
        Booking booking = bookingRepository.findDetailedByBookingCodeIgnoreCaseAndCustomerPhone(normalizedCode, normalizedPhone)
            .orElseThrow(() -> new ResourceNotFoundException(
                en
                    ? ("No matching booking found for code " + normalizedCode + " and the provided phone number.")
                    : ("Không tìm thấy đơn đặt phòng khớp với mã " + normalizedCode + " và số điện thoại đã nhập.")
            ));
        List<BookingDetail> details = booking.getBookingDetails() != null
            ? booking.getBookingDetails()
            : bookingDetailRepository.findByBookingId(booking.getId());
        OnlineBookingResponseDTO dto = mapBookingToResponseDto(
            booking, details, serviceUsageRepository.findDetailedByBookingId(booking.getId())
        );
        applyReviewMetadata(dto, booking.getStatus(), reviewRepository.findByBookingId(booking.getId()).orElse(null));
        return dto;
    }

    private void applyReviewMetadata(OnlineBookingResponseDTO dto, BookingStatus status, Review review) {
        if (review != null) {
            dto.setHasReview(true);
            dto.setCanWriteReview(false);
            dto.setReviewStars(review.getRatingStars());
            dto.setReviewStatus(review.getStatus());
        } else {
            dto.setHasReview(false);
            dto.setCanWriteReview(status == BookingStatus.CHECKED_OUT);
        }
    }

    private OnlineBookingResponseDTO mapBookingToResponseDto(
        Booking booking,
        List<BookingDetail> rawDetails,
        List<ServiceUsage> serviceUsages
    ) {
        List<BookingDetail> safeRaw = rawDetails != null ? rawDetails : Collections.emptyList();
        List<BookingDetail> activeDetails = safeRaw.stream()
            .filter(d -> !"CANCELLED".equalsIgnoreCase(d.getStatus()))
            .toList();
        List<BookingDetail> displayDetails = (!activeDetails.isEmpty() || booking.getStatus() != BookingStatus.CANCELLED)
            ? activeDetails
            : safeRaw;

        RoomType firstRoomType = displayDetails.isEmpty() ? null : displayDetails.get(0).getRoom().getRoomType();
        List<BookedRoomItemDTO> bookedItems = mapDetailsToItems(booking, displayDetails);
        List<String> roomNumbers = bookedItems.stream().map(BookedRoomItemDTO::getRoomNumber).toList();
        BigDecimal nightlyPrice = displayDetails.isEmpty() ? BigDecimal.ZERO : displayDetails.get(0).getPricePerNight();
        int numGuests = displayDetails.isEmpty() || displayDetails.get(0).getNumGuests() == null ? 2 : displayDetails.get(0).getNumGuests();
        long nights = Math.max(1L, ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate()));
        boolean canCancelOnline = booking.getStatus() == BookingStatus.PENDING
            || booking.getStatus() == BookingStatus.CONFIRMED;
        LocalDateTime freeDeadline = booking.getCheckInDate() != null
            ? booking.getCheckInDate().atTime(14, 0).minusHours(48)
            : null;
        boolean refundEligibleIfCancelledNow = booking.getStatus() == BookingStatus.CONFIRMED
            && freeDeadline != null
            && !LocalDateTime.now().isAfter(freeDeadline);

        return OnlineBookingResponseDTO.builder()
            .bookingId(booking.getId())
            .bookingCode(booking.getBookingCode())
            .branchId(booking.getBranch().getId())
            .branchName(booking.getBranch().getBranchName())
            .branchAddress(booking.getBranch().getAddress() + ", " + booking.getBranch().getCity())
            .branchPhone(booking.getBranch().getPhone())
            .roomTypeId(firstRoomType != null ? firstRoomType.getId() : null)
            .roomTypeName(firstRoomType != null ? firstRoomType.getTypeName() : "Hạng phòng tiêu chuẩn")
            .quantity(Math.max(1, displayDetails.size()))
            .numGuests(numGuests)
            .roomNumbers(roomNumbers)
            .customerName(booking.getCustomer().getFullName())
            .customerPhone(booking.getCustomer().getPhone())
            .customerEmail(booking.getCustomer().getEmail())
            .customerIdentityCard(booking.getCustomer().getIdentityCard())
            .checkInDate(booking.getCheckInDate())
            .checkOutDate(booking.getCheckOutDate())
            .totalNights(nights)
            .nightlyPrice(nightlyPrice)
            .totalAmount(booking.getTotalAmount())
            .depositAmount(booking.getDepositAmount())
            .status(booking.getStatus())
            .statusLabel(resolveBookingStatusLabel(booking.getStatus()))
            .notes(booking.getNotes())
            .createdAt(booking.getCreatedAt())
            .bookedItems(bookedItems)
            .allSessionItems(bookedItems)
            .allSessionBookingCodes(List.of(booking.getBookingCode()))
            .combinedTotalAmount(booking.getTotalAmount())
            .combinedDepositAmount(booking.getDepositAmount())
            .appliedVipRank(booking.getAppliedVipRank())
            .tierName(booking.getAppliedVipRank() != null ? booking.getAppliedVipRank().getDisplayName() : "Khách vãng lai")
            .tierDiscountPercent(booking.getTierDiscountPercent())
            .tierDiscountAmount(booking.getTierDiscountAmount())
            .pointsUsed(booking.getPointsUsed())
            .pointsDiscountAmount(booking.getPointsDiscountAmount())
            .seasonalDiscountBlocked(booking.getSeasonalDiscountBlocked())
            .seasonalBonusPoints(booking.getSeasonalBonusPoints())
            .serviceCreditGranted(booking.getServiceCreditGranted())
            .flexibleHoursGranted(booking.getFlexibleHoursGranted())
            .upgradeEligible(booking.getUpgradeEligible())
            .requestedPerks(booking.getRequestedPerks())
            .canCancelOnline(canCancelOnline)
            .refundEligibleIfCancelledNow(refundEligibleIfCancelledNow)
            .freeCancellationDeadline(freeDeadline)
            .serviceChargeTotal(sumServiceUsages(serviceUsages))
            .serviceCreditApplied(sumServiceUsages(serviceUsages).min(safeAmount(booking.getServiceCreditGranted())))
            .selectedServices(mapServiceUsagesToItems(serviceUsages))
            .build();
    }

    @Override
    @Transactional(readOnly = true)
    public SessionBookingsSummaryDTO getSessionBookingsSummary(List<String> bookingCodes, Long authenticatedAccountId) {
        Map<String, Booking> pendingMap = new LinkedHashMap<>();

        if (bookingCodes != null) {
            for (String rawCode : bookingCodes) {
                if (!StringUtils.hasText(rawCode)) continue;
                String code = rawCode.trim();
                bookingRepository.findByBookingCode(code)
                    .filter(b -> canAccessPendingBooking(b, authenticatedAccountId))
                    .ifPresent(b -> pendingMap.putIfAbsent(b.getBookingCode(), b));
            }
        }

        if (authenticatedAccountId != null) {
            customerRepository.findByAccountId(authenticatedAccountId).ifPresent(customer -> {
                List<Booking> customerBookings = bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
                for (Booking b : customerBookings) {
                    if (b.getStatus() == BookingStatus.PENDING) {
                        pendingMap.putIfAbsent(b.getBookingCode(), b);
                    }
                }
            });
        }

        List<BookedRoomItemDTO> allItems = new ArrayList<>();
        List<String> validCodes = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalDeposit = BigDecimal.ZERO;

        for (Booking b : pendingMap.values()) {
            List<BookingDetail> activeDetails = bookingDetailRepository.findByBookingId(b.getId()).stream()
                .filter(d -> !"CANCELLED".equalsIgnoreCase(d.getStatus()))
                .toList();
            if (activeDetails.isEmpty()) continue;

            validCodes.add(b.getBookingCode());
            allItems.addAll(mapDetailsToItems(b, activeDetails));
            totalAmount = totalAmount.add(b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO);
            totalDeposit = totalDeposit.add(b.getDepositAmount() != null ? b.getDepositAmount() : BigDecimal.ZERO);
        }

        return SessionBookingsSummaryDTO.builder()
            .items(allItems)
            .bookingCodes(validCodes)
            .roomCount(allItems.size())
            .totalAmount(totalAmount.setScale(0, RoundingMode.HALF_UP))
            .totalDeposit(totalDeposit.setScale(0, RoundingMode.HALF_UP))
            .build();
    }

    @Override
    @Transactional
    public SessionBookingsSummaryDTO removePendingBookingItem(
        String bookingCode,
        Long detailId,
        List<String> sessionBookingCodes,
        Long authenticatedAccountId
    ) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt phòng " + bookingCode));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException("Chỉ có thể chỉnh sửa đơn đặt phòng đang ở trạng thái chờ thanh toán.");
        }
        if (!canAccessPendingBooking(booking, authenticatedAccountId)) {
            throw new IllegalStateException("Bạn không có quyền chỉnh sửa đơn đặt phòng của tài khoản khác.");
        }

        List<BookingDetail> activeDetails = bookingDetailRepository.findByBookingId(booking.getId()).stream()
            .filter(d -> !"CANCELLED".equalsIgnoreCase(d.getStatus()))
            .toList();

        BookingDetail target = activeDetails.stream()
            .filter(d -> d.getId().equals(detailId))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng trong đơn đặt phòng."));

        serviceUsageRepository.deleteByBookingDetailId(target.getId());
        target.setStatus("CANCELLED");
        bookingDetailRepository.save(target);

        long remainingActiveCount = activeDetails.stream()
            .filter(d -> !d.getId().equals(detailId))
            .count();

        if (remainingActiveCount == 0) {
            membershipService.refundReservedPoints(booking, "Hoàn điểm do hủy toàn bộ phòng trong đơn " + booking.getBookingCode());
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setTotalAmount(BigDecimal.ZERO);
            booking.setDepositAmount(BigDecimal.ZERO);
            booking.setTierDiscountAmount(BigDecimal.ZERO);
            bookingRepository.save(booking);
            invoiceRepository.findByBookingId(booking.getId()).ifPresent(inv -> {
                inv.setStatus(InvoiceStatus.CANCELLED);
                invoiceRepository.save(inv);
            });
        } else {
            recalculatePendingBookingTotals(booking);
        }

        return getSessionBookingsSummary(sessionBookingCodes, authenticatedAccountId);
    }

    private boolean canAccessPendingBooking(Booking booking, Long authenticatedAccountId) {
        if (booking == null || booking.getStatus() != BookingStatus.PENDING) {
            return false;
        }
        Account ownerAccount = booking.getCustomer() != null ? booking.getCustomer().getAccount() : null;
        if (authenticatedAccountId != null) {
            return ownerAccount != null && authenticatedAccountId.equals(ownerAccount.getId());
        }
        return ownerAccount == null;
    }

    private Booking findMergeablePendingBooking(
        OnlineBookingCreateRequest request,
        Long branchId,
        Long authenticatedAccountId
    ) {
        List<String> candidateCodes = new ArrayList<>();
        if (StringUtils.hasText(request.getExistingBookingCode())) {
            candidateCodes.add(request.getExistingBookingCode().trim());
        }
        if (request.getActiveBookingCodes() != null) {
            for (String c : request.getActiveBookingCodes()) {
                if (StringUtils.hasText(c) && !candidateCodes.contains(c.trim())) {
                    candidateCodes.add(c.trim());
                }
            }
        }

        for (String code : candidateCodes) {
            Optional<Booking> opt = bookingRepository.findByBookingCode(code);
            if (opt.isEmpty()) continue;
            Booking candidate = opt.get();
            Account ownerAccount = candidate.getCustomer() != null ? candidate.getCustomer().getAccount() : null;
            boolean sameOwner = authenticatedAccountId == null
                ? ownerAccount == null
                : (ownerAccount != null && ownerAccount.getId().equals(authenticatedAccountId));

            if (candidate.getStatus() == BookingStatus.PENDING
                && sameOwner
                && candidate.getBranch().getId().equals(branchId)
                && candidate.getCheckInDate().equals(request.getCheckInDate())
                && candidate.getCheckOutDate().equals(request.getCheckOutDate())) {
                return candidate;
            }
        }
        return null;
    }

    private Booking recalculatePendingBookingTotals(Booking booking) {
        long nights = Math.max(1L, ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate()));
        List<BookingDetail> activeDetails = bookingDetailRepository.findByBookingId(booking.getId()).stream()
            .filter(d -> !"CANCELLED".equalsIgnoreCase(d.getStatus()))
            .toList();

        BigDecimal roomSubtotalAfterTier = BigDecimal.ZERO;
        for (BookingDetail detail : activeDetails) {
            BigDecimal line = detail.getPricePerNight()
                .multiply(BigDecimal.valueOf(nights))
                .setScale(0, RoundingMode.HALF_UP);
            roomSubtotalAfterTier = roomSubtotalAfterTier.add(line);
        }

        List<ServiceUsage> bookingUsages = serviceUsageRepository.findDetailedByBookingId(booking.getId());
        BigDecimal serviceChargeTotal = sumServiceUsages(bookingUsages);
        BigDecimal serviceCreditApplied = serviceChargeTotal.min(safeAmount(booking.getServiceCreditGranted()));
        BigDecimal netServiceCharge = serviceChargeTotal.subtract(serviceCreditApplied).max(BigDecimal.ZERO);

        BigDecimal pointsDiscount = safeAmount(booking.getPointsDiscountAmount());
        if (pointsDiscount.compareTo(roomSubtotalAfterTier) > 0) {
            membershipService.refundReservedPoints(
                booking,
                "Hoàn điểm do tổng tiền phòng thay đổi dưới mức điểm đã quy đổi trên đơn " + booking.getBookingCode()
            );
            pointsDiscount = BigDecimal.ZERO;
        }

        final BigDecimal roomTotalAfterDiscounts = roomSubtotalAfterTier.subtract(pointsDiscount).max(BigDecimal.ZERO);
        final BigDecimal recalculatedTotal = roomTotalAfterDiscounts.add(netServiceCharge);
        BigDecimal depositAmount = recalculatedTotal.multiply(ONLINE_DEPOSIT_RATE).setScale(0, RoundingMode.HALF_UP);
        BigDecimal totalDiscount = safeAmount(booking.getTierDiscountAmount()).add(pointsDiscount);
        BigDecimal grossRoomCharge = roomSubtotalAfterTier.add(safeAmount(booking.getTierDiscountAmount()));

        booking.setTotalAmount(recalculatedTotal);
        booking.setDepositAmount(depositAmount);
        Booking updated = bookingRepository.save(booking);

        invoiceRepository.findByBookingId(updated.getId()).ifPresent(inv -> {
            inv.setRoomCharge(grossRoomCharge);
            inv.setServiceCharge(serviceChargeTotal);
            inv.setDiscountAmount(totalDiscount);
            inv.setServiceCreditApplied(serviceCreditApplied);
            inv.setTotalAmount(recalculatedTotal);
            inv.setRemainingAmount(recalculatedTotal);
            invoiceRepository.save(inv);
        });
        return updated;
    }

    private List<ResolvedServiceSelection> resolveSelectedServices(
        Long branchId,
        List<OnlineServiceSelectionRequest> selections
    ) {
        if (branchId == null || selections == null || selections.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Integer> mergedQtyById = new LinkedHashMap<>();
        for (OnlineServiceSelectionRequest sel : selections) {
            if (sel == null || sel.getServiceId() == null) {
                continue;
            }
            int qty = sel.getQuantity() != null ? sel.getQuantity() : 0;
            if (qty <= 0) {
                continue;
            }
            mergedQtyById.merge(sel.getServiceId(), Math.min(99, qty), (a, b) -> Math.min(99, a + b));
        }
        if (mergedQtyById.isEmpty()) {
            return Collections.emptyList();
        }
        List<ResolvedServiceSelection> resolved = new ArrayList<>(mergedQtyById.size());
        for (Map.Entry<Long, Integer> entry : mergedQtyById.entrySet()) {
            HotelService svc = hotelServiceRepository.findByIdAndBranchIdAndIsActiveTrue(entry.getKey(), branchId)
                .orElseThrow(() -> new IllegalArgumentException(
                    "Dịch vụ bổ sung không tồn tại hoặc không phục vụ tại chi nhánh này."
                ));
            BigDecimal unitPrice = safeAmount(svc.getUnitPrice());
            BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(entry.getValue())).setScale(0, RoundingMode.HALF_UP);
            resolved.add(new ResolvedServiceSelection(svc, entry.getValue(), totalPrice));
        }
        return resolved;
    }

    private void applySelectedServicesToQuote(
        BookingPricingQuoteDTO quote,
        List<ResolvedServiceSelection> resolvedServices
    ) {
        if (quote == null) {
            return;
        }
        BigDecimal serviceTotal = resolvedServices.stream()
            .map(ResolvedServiceSelection::totalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal creditApplied = serviceTotal.min(safeAmount(quote.getServiceCreditGranted()));
        BigDecimal netServiceCharge = serviceTotal.subtract(creditApplied).max(BigDecimal.ZERO);

        BigDecimal combinedTotal = safeAmount(quote.getFinalTotalAmount()).add(netServiceCharge);
        BigDecimal combinedDeposit = combinedTotal.multiply(ONLINE_DEPOSIT_RATE).setScale(0, RoundingMode.HALF_UP);
        BigDecimal remaining = combinedTotal.subtract(combinedDeposit).max(BigDecimal.ZERO);

        quote.setServiceChargeTotal(serviceTotal);
        quote.setServiceCreditApplied(creditApplied);
        quote.setNetServiceCharge(netServiceCharge);
        quote.setFinalTotalAmount(combinedTotal);
        quote.setRequiredDeposit(combinedDeposit);
        quote.setRemainingAtCheckOut(remaining);
    }

    private void persistSelectedServices(BookingDetail targetDetail, List<ResolvedServiceSelection> resolvedServices) {
        if (targetDetail == null || resolvedServices == null || resolvedServices.isEmpty()) {
            return;
        }
        for (ResolvedServiceSelection item : resolvedServices) {
            serviceUsageRepository.save(ServiceUsage.builder()
                .bookingDetail(targetDetail)
                .service(item.service())
                .recordedByStaff(null)
                .quantity(item.quantity())
                .unitPrice(safeAmount(item.service().getUnitPrice()))
                .totalPrice(item.totalPrice())
                .build());
        }
    }

    private BigDecimal sumServiceUsages(List<ServiceUsage> usages) {
        if (usages == null || usages.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return usages.stream()
            .map(u -> safeAmount(u.getTotalPrice()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<BookingServiceItemDTO> mapServiceUsagesToItems(List<ServiceUsage> usages) {
        if (usages == null || usages.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, BookingServiceItemDTO> grouped = new LinkedHashMap<>();
        for (ServiceUsage u : usages) {
            if (u.getService() == null) {
                continue;
            }
            Long svcId = u.getService().getId();
            int qty = u.getQuantity() != null ? u.getQuantity() : 1;
            BigDecimal lineTotal = safeAmount(u.getTotalPrice());
            grouped.compute(svcId, (k, existing) -> {
                if (existing == null) {
                    return BookingServiceItemDTO.builder()
                        .serviceId(svcId)
                        .serviceName(u.getService().getServiceName())
                        .unit(u.getService().getUnit())
                        .quantity(qty)
                        .unitPrice(safeAmount(u.getUnitPrice()))
                        .totalPrice(lineTotal)
                        .build();
                }
                existing.setQuantity(existing.getQuantity() + qty);
                existing.setTotalPrice(safeAmount(existing.getTotalPrice()).add(lineTotal));
                return existing;
            });
        }
        return new ArrayList<>(grouped.values());
    }

    private record ResolvedServiceSelection(HotelService service, int quantity, BigDecimal totalPrice) {
    }

    private void mergeMembershipSnapshot(
        Booking target,
        BookingPricingQuoteDTO quote,
        String requestedPerksText
    ) {
        if (quote.getAppliedVipRank() != null) {
            target.setAppliedVipRank(quote.getAppliedVipRank());
        }
        target.setTierDiscountPercent(
            safeAmount(quote.getTierDiscountPercent()).max(safeAmount(target.getTierDiscountPercent()))
        );
        target.setTierDiscountAmount(
            safeAmount(target.getTierDiscountAmount()).add(safeAmount(quote.getTierDiscountAmount()))
        );
        target.setSeasonalDiscountBlocked(
            Boolean.TRUE.equals(target.getSeasonalDiscountBlocked()) || quote.isSeasonalDiscountBlocked()
        );
        target.setSeasonalBonusPoints(
            Math.max(target.getSeasonalBonusPoints() != null ? target.getSeasonalBonusPoints() : 0, quote.getSeasonalBonusPoints())
        );
        target.setServiceCreditGranted(
            safeAmount(target.getServiceCreditGranted()).max(safeAmount(quote.getServiceCreditGranted()))
        );
        target.setFlexibleHoursGranted(
            Math.max(target.getFlexibleHoursGranted() != null ? target.getFlexibleHoursGranted() : 0, quote.getFlexibleHoursGranted())
        );
        target.setUpgradeEligible(
            Boolean.TRUE.equals(target.getUpgradeEligible()) || quote.isUpgradeEligible()
        );
        if (StringUtils.hasText(requestedPerksText)) {
            if (!StringUtils.hasText(target.getRequestedPerks())) {
                target.setRequestedPerks(requestedPerksText);
            } else if (!target.getRequestedPerks().contains(requestedPerksText)) {
                target.setRequestedPerks(target.getRequestedPerks() + "; " + requestedPerksText);
            }
        }
    }

    private String buildRequestedPerksText(OnlineBookingCreateRequest request, BookingPricingQuoteDTO quote) {
        List<String> perks = new ArrayList<>();
        if (Boolean.TRUE.equals(request.getRequestFlexibleHours()) && quote.getFlexibleHoursGranted() > 0) {
            perks.add("Nhận/trả phòng linh hoạt (+" + quote.getFlexibleHoursGranted() + " giờ)");
        }
        if (Boolean.TRUE.equals(request.getRequestFreeUpgrade()) && quote.isUpgradeEligible()) {
            perks.add("Ưu tiên nâng hạng phòng miễn phí khi check-in (nếu còn trống)");
        }
        if (safeAmount(quote.getServiceCreditGranted()).compareTo(BigDecimal.ZERO) > 0) {
            perks.add("Áp dụng " + quote.getServiceCreditGranted().longValue() + " đ Credit dịch vụ");
        }
        return perks.isEmpty() ? null : String.join("; ", perks);
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private List<BookedRoomItemDTO> mapDetailsToItems(Booking booking, List<BookingDetail> details) {
        if (details.isEmpty()) {
            return Collections.emptyList();
        }
        long nights = Math.max(1L, ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate()));
        List<Long> rtIds = details.stream()
            .map(d -> d.getRoom().getRoomType().getId())
            .distinct()
            .toList();
        Map<Long, String> imageByRoomType = new HashMap<>();
        roomImageRepository.findByRoomTypeIdInOrderByDisplayOrderAscIdAsc(rtIds).forEach(img ->
            imageByRoomType.putIfAbsent(img.getRoomType().getId(), img.getImageUrl())
        );

        List<BookedRoomItemDTO> items = new ArrayList<>();
        for (BookingDetail d : details) {
            Room room = d.getRoom();
            RoomType rt = room.getRoomType();
            BigDecimal lineTotal = d.getPricePerNight()
                .multiply(BigDecimal.valueOf(nights))
                .setScale(0, RoundingMode.HALF_UP);
            BigDecimal lineDeposit = lineTotal
                .multiply(ONLINE_DEPOSIT_RATE)
                .setScale(0, RoundingMode.HALF_UP);

            items.add(BookedRoomItemDTO.builder()
                .detailId(d.getId())
                .bookingCode(booking.getBookingCode())
                .branchId(booking.getBranch().getId())
                .branchName(booking.getBranch().getBranchName())
                .roomId(room.getId())
                .roomNumber(room.getRoomNumber())
                .roomTypeId(rt.getId())
                .roomTypeName(rt.getTypeName())
                .imageUrl(imageByRoomType.getOrDefault(rt.getId(), DEFAULT_ROOM_IMAGE))
                .checkInDate(booking.getCheckInDate())
                .checkOutDate(booking.getCheckOutDate())
                .totalNights(nights)
                .numGuests(d.getNumGuests() != null ? d.getNumGuests() : 2)
                .pricePerNight(d.getPricePerNight())
                .lineTotal(lineTotal)
                .lineDeposit(lineDeposit)
                .build());
        }
        return items;
    }

    private List<String> collectSessionCodes(OnlineBookingCreateRequest request, String currentCode) {
        LinkedHashSet<String> codes = new LinkedHashSet<>();
        if (request.getActiveBookingCodes() != null) {
            request.getActiveBookingCodes().stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .forEach(codes::add);
        }
        if (StringUtils.hasText(request.getExistingBookingCode())) {
            codes.add(request.getExistingBookingCode().trim());
        }
        if (StringUtils.hasText(currentCode)) {
            codes.add(currentCode.trim());
        }
        return new ArrayList<>(codes);
    }

    private List<Room> findAvailablePhysicalRoomsLocked(Long roomTypeId, LocalDate checkIn, LocalDate checkOut) {
        List<Room> operationalRooms = roomRepository.findOperationalRoomsByRoomTypeId(roomTypeId);
        Set<Long> dbBookedIds = new HashSet<>(
            roomRepository.findBookedRoomIdsByRoomType(roomTypeId, checkIn, checkOut, ACTIVE_BOOKING_STATUSES)
        );
        Set<Long> tempHeldIds = getHeldRoomIdsOverlapping(roomTypeId, checkIn, checkOut);

        return operationalRooms.stream()
            .filter(r -> !dbBookedIds.contains(r.getId()))
            .filter(r -> !tempHeldIds.contains(r.getId()))
            .sorted(Comparator.comparing(Room::getFloorNum).thenComparing(Room::getRoomNumber))
            .toList();
    }

    private boolean hasDbBookingOverlap(List<Long> roomIds, Long roomTypeId, LocalDate checkIn, LocalDate checkOut) {
        Set<Long> dbBookedIds = new HashSet<>(
            roomRepository.findBookedRoomIdsByRoomType(roomTypeId, checkIn, checkOut, ACTIVE_BOOKING_STATUSES)
        );
        return roomIds.stream().anyMatch(dbBookedIds::contains);
    }

    private Set<Long> getHeldRoomIdsOverlapping(Long roomTypeId, LocalDate checkIn, LocalDate checkOut) {
        Set<Long> held = new HashSet<>();
        for (HoldSessionRecord record : activeHolds.values()) {
            if (!record.roomTypeId().equals(roomTypeId)) {
                continue;
            }
            boolean overlaps = !(record.checkOutDate().compareTo(checkIn) <= 0
                || record.checkInDate().compareTo(checkOut) >= 0);
            if (overlaps) {
                held.addAll(record.lockedRoomIds());
            }
        }
        return held;
    }

    private void purgeExpiredHolds() {
        LocalDateTime now = LocalDateTime.now();
        activeHolds.entrySet().removeIf(entry -> !entry.getValue().expiresAt().isAfter(now));
    }

    private Customer resolveOrUpdateCustomer(OnlineBookingCreateRequest request, Long authenticatedAccountId) {
        String fullName = request.getCustomerName().trim();
        String email = request.getCustomerEmail().trim().toLowerCase(Locale.ROOT);
        String phone = request.getCustomerPhone().trim();
        String identityCard = request.getCustomerIdentityCard().trim().toUpperCase(Locale.ROOT);

        Optional<Customer> byIdentity = customerRepository.findByIdentityCard(identityCard);

        if (authenticatedAccountId != null) {
            Optional<Customer> accountCustomerOpt = customerRepository.findByAccountId(authenticatedAccountId);
            if (accountCustomerOpt.isPresent()) {
                Customer customer = accountCustomerOpt.get();
                if (byIdentity.isPresent() && !byIdentity.get().getId().equals(customer.getId())) {
                    throw new DuplicateResourceException("customerIdentityCard", "Số CCCD hoặc Hộ chiếu này đã gắn với một hồ sơ khách hàng khác.");
                }
                customer.setFullName(fullName);
                customer.setPhone(phone);
                customer.setEmail(email);
                customer.setIdentityCard(identityCard);
                return customerRepository.save(customer);
            }

            if (byIdentity.isPresent()) {
                Customer existing = byIdentity.get();
                if (existing.getAccount() != null && !existing.getAccount().getId().equals(authenticatedAccountId)) {
                    throw new DuplicateResourceException("customerIdentityCard", "Số CCCD hoặc Hộ chiếu này đã gắn với một tài khoản thành viên khác.");
                }
                accountRepository.findById(authenticatedAccountId).ifPresent(existing::setAccount);
                existing.setFullName(fullName);
                existing.setPhone(phone);
                existing.setEmail(email);
                existing.setIdentityCard(identityCard);
                return customerRepository.save(existing);
            }

            Customer memberCustomer = Customer.builder().vipRank(VipRank.STANDARD).build();
            accountRepository.findById(authenticatedAccountId).ifPresent(memberCustomer::setAccount);
            memberCustomer.setFullName(fullName);
            memberCustomer.setPhone(phone);
            memberCustomer.setEmail(email);
            memberCustomer.setIdentityCard(identityCard);
            return customerRepository.save(memberCustomer);
        }

        Customer customer;
        if (byIdentity.isPresent()) {
            Customer matched = byIdentity.get();
            if (matched.getAccount() != null) {
                throw new DuplicateResourceException(
                    "customerIdentityCard",
                    "Số CCCD hoặc Hộ chiếu này đã gắn với một tài khoản thành viên UTEHotel. Quý khách vui lòng đăng nhập để đặt phòng bằng hồ sơ thành viên này, hoặc nhập thông tin CCCD của người trực tiếp nhận phòng."
                );
            }
            customer = matched;
        } else {
            Optional<Customer> byGuestPhone = customerRepository.findFirstByPhoneAndAccountIsNullOrderByIdDesc(phone);
            if (byGuestPhone.isPresent() && (!StringUtils.hasText(byGuestPhone.get().getIdentityCard())
                || identityCard.equalsIgnoreCase(byGuestPhone.get().getIdentityCard()))) {
                customer = byGuestPhone.get();
            } else {
                customer = Customer.builder().vipRank(VipRank.STANDARD).build();
            }
        }

        customer.setFullName(fullName);
        customer.setPhone(phone);
        customer.setEmail(email);
        customer.setIdentityCard(identityCard);
        if (customer.getVipRank() == null) {
            customer.setVipRank(VipRank.STANDARD);
        }
        return customerRepository.save(customer);
    }

    private BookingHoldResponseDTO toHoldResponseDTO(HoldSessionRecord r, LocalDateTime now) {
        long secondsRemaining = Math.max(0L, Duration.between(now, r.expiresAt()).getSeconds());
        return BookingHoldResponseDTO.builder()
            .holdSessionId(r.holdSessionId())
            .branchId(r.branchId())
            .branchName(r.branchName())
            .roomTypeId(r.roomTypeId())
            .roomTypeName(r.roomTypeName())
            .quantity(r.quantity())
            .numGuests(r.numGuests())
            .lockedRoomIds(r.lockedRoomIds())
            .lockedRoomNumbers(r.lockedRoomNumbers())
            .checkInDate(r.checkInDate())
            .checkOutDate(r.checkOutDate())
            .totalNights(r.totalNights())
            .nightlyPrice(r.nightlyPrice())
            .totalAmount(r.totalAmount())
            .requiredDeposit(r.requiredDeposit())
            .pricingQuote(r.pricingQuote())
            .expiresAt(r.expiresAt())
            .expiresInSeconds(secondsRemaining)
            .build();
    }

    private String generateHoldSessionId() {
        String datePart = LocalDate.now().toString().replace("-", "");
        String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        return "HOLD-" + randomPart + "-" + datePart;
    }

    private String generateBookingCode() {
        String code;
        do {
            String datePart = LocalDate.now().toString().replace("-", "");
            String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
            code = "BK-" + datePart + "-" + randomPart;
        } while (bookingRepository.existsByBookingCode(code));
        return code;
    }

    private String generateInvoiceNumber() {
        String number;
        do {
            String datePart = LocalDate.now().toString().replace("-", "");
            String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
            number = "INV-" + datePart + "-" + randomPart;
        } while (invoiceRepository.existsByInvoiceNumber(number));
        return number;
    }

    private String resolveBookingStatusLabel(BookingStatus status) {
        return switch (status) {
            case PENDING -> "Chờ xác nhận dịch vụ";
            case CONFIRMED -> "Đã xác nhận đặt phòng";
            case CHECKED_IN -> "Đang lưu trú";
            case CHECKED_OUT -> "Đã trả phòng";
            case CANCELLED -> "Đã hủy";
        };
    }

    private record HoldSessionRecord(
        String holdSessionId,
        Long branchId,
        String branchName,
        Long roomTypeId,
        String roomTypeName,
        Integer quantity,
        Integer numGuests,
        List<Long> lockedRoomIds,
        List<String> lockedRoomNumbers,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        long totalNights,
        boolean memberApplied,
        BigDecimal nightlyPrice,
        BigDecimal totalAmount,
        BigDecimal requiredDeposit,
        BookingPricingQuoteDTO pricingQuote,
        LocalDateTime expiresAt
    ) {
    }
}
