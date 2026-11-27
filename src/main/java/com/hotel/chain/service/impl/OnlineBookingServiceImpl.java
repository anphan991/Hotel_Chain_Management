package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.BookingHoldRequest;
import com.hotel.chain.dto.request.OnlineBookingCreateRequest;
import com.hotel.chain.dto.response.*;
import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.exception.RoomUnavailableException;
import com.hotel.chain.repository.*;
import com.hotel.chain.service.OnlineBookingService;
import com.hotel.chain.service.RoomSearchService;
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

    public OnlineBookingServiceImpl(
        RoomSearchService roomSearchService,
        RoomTypeRepository roomTypeRepository,
        RoomRepository roomRepository,
        RoomImageRepository roomImageRepository,
        CustomerRepository customerRepository,
        AccountRepository accountRepository,
        BookingRepository bookingRepository,
        BookingDetailRepository bookingDetailRepository,
        InvoiceRepository invoiceRepository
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

        RoomTypeDetailDTO pricingDetail = roomSearchService.getRoomTypeDetail(
            roomType.getId(),
            request.getCheckInDate(),
            request.getCheckOutDate(),
            requestedGuests
        );

        long nights = Math.max(1L, ChronoUnit.DAYS.between(request.getCheckInDate(), request.getCheckOutDate()));
        boolean useMemberRate = authenticatedAccountId != null;
        BigDecimal nightlyPrice = useMemberRate && pricingDetail.getMemberPrice() != null
            ? pricingDetail.getMemberPrice()
            : pricingDetail.getEffectivePrice();

        BigDecimal totalAmount = nightlyPrice
            .multiply(BigDecimal.valueOf(nights))
            .multiply(BigDecimal.valueOf(requestedQuantity))
            .setScale(0, RoundingMode.HALF_UP);
        BigDecimal requiredDeposit = totalAmount
            .multiply(ONLINE_DEPOSIT_RATE)
            .setScale(0, RoundingMode.HALF_UP);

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

        List<Room> lockedPhysicalRooms;
        BigDecimal nightlyPrice;
        long totalNights;
        LocalDateTime holdExpiresAt = LocalDateTime.now().plusMinutes(HOLD_DURATION_MINUTES);

        synchronized (holdLock) {
            purgeExpiredHolds();
            HoldSessionRecord existingHold = StringUtils.hasText(request.getHoldSessionId())
                ? activeHolds.get(request.getHoldSessionId().trim())
                : null;

            boolean useMemberRate = authenticatedAccountId != null;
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
                nightlyPrice = existingHold.nightlyPrice();
                totalNights = existingHold.totalNights();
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

                RoomTypeDetailDTO pricingDetail = roomSearchService.getRoomTypeDetail(
                    roomType.getId(),
                    request.getCheckInDate(),
                    request.getCheckOutDate(),
                    requestedGuests
                );
                totalNights = Math.max(1L, ChronoUnit.DAYS.between(request.getCheckInDate(), request.getCheckOutDate()));
                nightlyPrice = useMemberRate && pricingDetail.getMemberPrice() != null
                    ? pricingDetail.getMemberPrice()
                    : pricingDetail.getEffectivePrice();
            }
        }

        Customer customer = resolveOrUpdateCustomer(request, authenticatedAccountId);
        HotelBranch branch = roomType.getBranch();
        String normalizedNotes = StringUtils.hasText(request.getNotes()) ? request.getNotes().trim() : null;

        // Kiểm tra xem có đơn PENDING hiện tại cùng chi nhánh và cùng ngày để gộp chung phòng hay không
        Booking mergeTarget = findMergeablePendingBooking(request, branch.getId(), authenticatedAccountId);
        Booking savedBooking;

        if (mergeTarget != null) {
            mergeTarget.setCustomer(customer);
            if (StringUtils.hasText(normalizedNotes)) {
                String oldNotes = mergeTarget.getNotes();
                if (!StringUtils.hasText(oldNotes)) {
                    mergeTarget.setNotes(normalizedNotes);
                } else if (!oldNotes.contains(normalizedNotes)) {
                    mergeTarget.setNotes(oldNotes + "; " + normalizedNotes);
                }
            }
            for (Room room : lockedPhysicalRooms) {
                bookingDetailRepository.save(BookingDetail.builder()
                    .booking(mergeTarget)
                    .room(room)
                    .pricePerNight(nightlyPrice)
                    .numGuests(requestedGuests)
                    .status("BOOKED")
                    .build());
            }
            savedBooking = recalculatePendingBookingTotals(mergeTarget);
        } else {
            BigDecimal newTotalAmount = nightlyPrice
                .multiply(BigDecimal.valueOf(totalNights))
                .multiply(BigDecimal.valueOf(requestedQuantity))
                .setScale(0, RoundingMode.HALF_UP);
            BigDecimal newDepositAmount = newTotalAmount
                .multiply(ONLINE_DEPOSIT_RATE)
                .setScale(0, RoundingMode.HALF_UP);

            savedBooking = bookingRepository.save(Booking.builder()
                .bookingCode(generateBookingCode())
                .branch(branch)
                .customer(customer)
                .bookingChannel("WEBSITE")
                .checkInDate(request.getCheckInDate())
                .checkOutDate(request.getCheckOutDate())
                .totalAmount(newTotalAmount)
                .depositAmount(newDepositAmount)
                .status(BookingStatus.PENDING)
                .notes(normalizedNotes)
                .build());

            for (Room room : lockedPhysicalRooms) {
                bookingDetailRepository.save(BookingDetail.builder()
                    .booking(savedBooking)
                    .room(room)
                    .pricePerNight(nightlyPrice)
                    .numGuests(requestedGuests)
                    .status("BOOKED")
                    .build());
            }

            invoiceRepository.save(Invoice.builder()
                .invoiceNumber(generateInvoiceNumber())
                .booking(savedBooking)
                .roomCharge(newTotalAmount)
                .serviceCharge(BigDecimal.ZERO)
                .discountAmount(BigDecimal.ZERO)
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
            .statusLabel("Chờ thanh toán tiền cọc 50%")
            .notes(savedBooking.getNotes())
            .createdAt(savedBooking.getCreatedAt())
            .expiresAt(holdExpiresAt)
            .bookedItems(bookedItems)
            .allSessionItems(sessionSummary.getItems())
            .allSessionBookingCodes(sessionSummary.getBookingCodes())
            .combinedTotalAmount(sessionSummary.getTotalAmount())
            .combinedDepositAmount(sessionSummary.getTotalDeposit())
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
            return CustomerPrefillDTO.builder()
                .customerId(c.getId())
                .fullName(c.getFullName())
                .phone(c.getPhone())
                .email(c.getEmail())
                .identityCard(c.getIdentityCard())
                .vipRankLabel(rank.name())
                .discountPercent(rank.getDiscountPercent())
                .build();
        }
        return accountRepository.findById(authenticatedAccountId)
            .map(acc -> CustomerPrefillDTO.builder()
                .fullName(acc.getFullName())
                .phone(acc.getPhone())
                .email(acc.getEmail())
                .vipRankLabel(VipRank.STANDARD.name())
                .discountPercent(0.0)
                .build())
            .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public OnlineBookingResponseDTO getBookingByCode(String bookingCode) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt phòng với mã: " + bookingCode));

        List<BookingDetail> details = bookingDetailRepository.findByBookingId(booking.getId()).stream()
            .filter(d -> !"CANCELLED".equalsIgnoreCase(d.getStatus()))
            .toList();
        RoomType firstRoomType = details.isEmpty() ? null : details.get(0).getRoom().getRoomType();
        List<BookedRoomItemDTO> bookedItems = mapDetailsToItems(booking, details);
        List<String> roomNumbers = bookedItems.stream().map(BookedRoomItemDTO::getRoomNumber).toList();
        BigDecimal nightlyPrice = details.isEmpty() ? BigDecimal.ZERO : details.get(0).getPricePerNight();
        int numGuests = details.isEmpty() || details.get(0).getNumGuests() == null ? 2 : details.get(0).getNumGuests();
        long nights = Math.max(1L, ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate()));

        return OnlineBookingResponseDTO.builder()
            .bookingId(booking.getId())
            .bookingCode(booking.getBookingCode())
            .branchId(booking.getBranch().getId())
            .branchName(booking.getBranch().getBranchName())
            .branchAddress(booking.getBranch().getAddress() + ", " + booking.getBranch().getCity())
            .branchPhone(booking.getBranch().getPhone())
            .roomTypeId(firstRoomType != null ? firstRoomType.getId() : null)
            .roomTypeName(firstRoomType != null ? firstRoomType.getTypeName() : "Hạng phòng tiêu chuẩn")
            .quantity(Math.max(1, details.size()))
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

        target.setStatus("CANCELLED");
        bookingDetailRepository.save(target);

        long remainingActiveCount = activeDetails.stream()
            .filter(d -> !d.getId().equals(detailId))
            .count();

        if (remainingActiveCount == 0) {
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setTotalAmount(BigDecimal.ZERO);
            booking.setDepositAmount(BigDecimal.ZERO);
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
            boolean sameOwner = authenticatedAccountId == null
                || candidate.getCustomer().getAccount() == null
                || candidate.getCustomer().getAccount().getId().equals(authenticatedAccountId);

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

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (BookingDetail detail : activeDetails) {
            BigDecimal line = detail.getPricePerNight()
                .multiply(BigDecimal.valueOf(nights))
                .setScale(0, RoundingMode.HALF_UP);
            totalAmount = totalAmount.add(line);
        }
        final BigDecimal recalculatedTotal = totalAmount;
        BigDecimal depositAmount = recalculatedTotal.multiply(ONLINE_DEPOSIT_RATE).setScale(0, RoundingMode.HALF_UP);

        booking.setTotalAmount(recalculatedTotal);
        booking.setDepositAmount(depositAmount);
        Booking updated = bookingRepository.save(booking);

        invoiceRepository.findByBookingId(updated.getId()).ifPresent(inv -> {
            inv.setRoomCharge(recalculatedTotal);
            inv.setTotalAmount(recalculatedTotal);
            inv.setRemainingAmount(recalculatedTotal);
            invoiceRepository.save(inv);
        });
        return updated;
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
        }

        Customer customer;
        if (byIdentity.isPresent()) {
            customer = byIdentity.get();
        } else {
            Optional<Customer> byPhone = customerRepository.findByPhone(phone);
            if (byPhone.isPresent() && (!StringUtils.hasText(byPhone.get().getIdentityCard())
                || identityCard.equalsIgnoreCase(byPhone.get().getIdentityCard()))) {
                customer = byPhone.get();
            } else {
                customer = Customer.builder().vipRank(VipRank.STANDARD).build();
                if (authenticatedAccountId != null) {
                    accountRepository.findById(authenticatedAccountId).ifPresent(customer::setAccount);
                }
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
            case PENDING -> "Chờ thanh toán tiền cọc";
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
        LocalDateTime expiresAt
    ) {
    }
}
