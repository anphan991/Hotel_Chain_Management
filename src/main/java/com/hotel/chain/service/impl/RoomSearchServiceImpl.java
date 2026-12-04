package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.RoomSearchFilterRequest;
import com.hotel.chain.dto.response.*;
import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.exception.InvalidDateRangeException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.*;
import com.hotel.chain.service.PriceListService;
import com.hotel.chain.service.RoomSearchService;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class RoomSearchServiceImpl implements RoomSearchService {

    private static final Set<BookingStatus> ACTIVE_BOOKING_STATUSES =
        EnumSet.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN);

    private static final BigDecimal DEPOSIT_RATE = new BigDecimal("0.50");

    private final HotelBranchRepository branchRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final AmenityRepository amenityRepository;
    private final RoomImageRepository roomImageRepository;
    private final PriceListService priceListService;
    private final ReviewRepository reviewRepository;

    public RoomSearchServiceImpl(
        HotelBranchRepository branchRepository,
        RoomTypeRepository roomTypeRepository,
        RoomRepository roomRepository,
        AmenityRepository amenityRepository,
        RoomImageRepository roomImageRepository,
        PriceListService priceListService,
        ReviewRepository reviewRepository
    ) {
        this.branchRepository = branchRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.amenityRepository = amenityRepository;
        this.roomImageRepository = roomImageRepository;
        this.priceListService = priceListService;
        this.reviewRepository = reviewRepository;
    }

    @Override
    public void validateDateRange(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null && checkOut == null) {
            return;
        }
        if (checkIn == null) {
            throw new InvalidDateRangeException("checkInDate", null, "Vui lòng chọn ngày nhận phòng");
        }
        if (checkOut == null) {
            throw new InvalidDateRangeException("checkOutDate", null, "Vui lòng chọn ngày trả phòng");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new InvalidDateRangeException("checkInDate", checkIn.toString(), "Ngày nhận phòng không được ở trong quá khứ");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new InvalidDateRangeException("checkOutDate", checkOut.toString(), "Ngày trả phòng phải sau ngày nhận phòng");
        }
    }

    @Override
    public List<BranchSummaryDTO> getActiveBranches(String city) {
        List<HotelBranch> branches;
        if (city != null && !city.isBlank()) {
            branches = branchRepository.findByCityIgnoreCaseAndIsActiveTrue(city.trim());
        } else {
            branches = branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc();
        }

        List<RoomType> allRoomTypes = roomTypeRepository.findActiveWithBranchAndAmenities(null);
        List<Room> allRooms = roomRepository.findOperationalRoomsByBranch(null);

        Map<Long, List<RoomType>> roomTypesByBranch = allRoomTypes.stream()
            .collect(Collectors.groupingBy(rt -> rt.getBranch().getId()));
        Map<Long, List<Room>> roomsByBranch = allRooms.stream()
            .collect(Collectors.groupingBy(r -> r.getBranch().getId()));

        List<BranchSummaryDTO> result = new ArrayList<>();
        for (HotelBranch branch : branches) {
            List<RoomType> branchRoomTypes = roomTypesByBranch.getOrDefault(branch.getId(), Collections.emptyList());
            List<Room> branchRooms = roomsByBranch.getOrDefault(branch.getId(), Collections.emptyList());

            BigDecimal minPrice = branchRoomTypes.stream()
                .map(RoomType::getBasePrice)
                .filter(Objects::nonNull)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

            double[] coords = resolveBranchCoordinates(branch);
            result.add(BranchSummaryDTO.builder()
                .id(branch.getId())
                .branchCode(branch.getBranchCode())
                .branchName(branch.getBranchName())
                .collectionName(resolveCollectionName(branch))
                .collectionSlug(resolveCollectionSlug(branch))
                .city(branch.getCity())
                .address(branch.getAddress())
                .phone(branch.getPhone())
                .email(branch.getEmail())
                .starRating(branch.getStarRating() != null ? branch.getStarRating() : 5)
                .imageUrl(resolveBranchImage(branch))
                .description(branch.getDescription())
                .roomTypeCount(branchRoomTypes.size())
                .totalPhysicalRooms(branchRooms.size())
                .startingPrice(minPrice)
                .latitude(coords[0])
                .longitude(coords[1])
                .coordinatesLabel(resolveCoordinatesLabel(branch))
                .build());
        }
        return result;
    }

    @Override
    public BranchDetailDTO getBranchDetail(Long branchId, LocalDate checkIn, LocalDate checkOut) {
        HotelBranch branch = branchRepository.findByIdAndIsActiveTrue(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Chi nhánh không tồn tại hoặc đang tạm ngưng hoạt động"));

        LocalDate effectiveCheckIn = checkIn;
        LocalDate effectiveCheckOut = checkOut;
        if (effectiveCheckIn != null && effectiveCheckOut != null) {
            validateDateRange(effectiveCheckIn, effectiveCheckOut);
        }

        RoomSearchFilterRequest filter = RoomSearchFilterRequest.builder()
            .branchId(branchId)
            .checkIn(effectiveCheckIn)
            .checkOut(effectiveCheckOut)
            .numGuests(1)
            .page(0)
            .size(50)
            .build();

        List<RoomTypeSearchResultDTO> roomTypes = buildRoomTypeSearchResults(filter, false);
        List<Room> branchRooms = roomRepository.findOperationalRoomsByBranch(branchId);

        BigDecimal minPrice = roomTypes.stream()
            .map(RoomTypeSearchResultDTO::getEffectivePrice)
            .filter(Objects::nonNull)
            .min(BigDecimal::compareTo)
            .orElse(BigDecimal.ZERO);

        double[] coords = resolveBranchCoordinates(branch);
        return BranchDetailDTO.builder()
            .id(branch.getId())
            .branchCode(branch.getBranchCode())
            .branchName(branch.getBranchName())
            .collectionName(resolveCollectionName(branch))
            .collectionSlug(resolveCollectionSlug(branch))
            .city(branch.getCity())
            .address(branch.getAddress())
            .phone(branch.getPhone())
            .email(branch.getEmail())
            .starRating(branch.getStarRating() != null ? branch.getStarRating() : 5)
            .imageUrl(resolveBranchImage(branch))
            .description(branch.getDescription())
            .totalPhysicalRooms(branchRooms.size())
            .startingPrice(minPrice)
            .latitude(coords[0])
            .longitude(coords[1])
            .coordinatesLabel(resolveCoordinatesLabel(branch))
            .roomTypes(roomTypes)
            .build();
    }

    @Override
    public Page<RoomTypeSearchResultDTO> searchAvailableRoomTypes(RoomSearchFilterRequest filter) {
        if (filter.getCheckIn() != null || filter.getCheckOut() != null) {
            validateDateRange(filter.getCheckIn(), filter.getCheckOut());
        }

        boolean requireDateAvailability = (filter.getCheckIn() != null && filter.getCheckOut() != null);
        List<RoomTypeSearchResultDTO> matched = buildRoomTypeSearchResults(filter, requireDateAvailability);

        int page = Math.max(filter.getPage(), 0);
        int size = filter.getSize() > 0 ? filter.getSize() : 9;
        Pageable pageable = PageRequest.of(page, size);

        int start = (int) pageable.getOffset();
        if (start >= matched.size()) {
            return new PageImpl<>(Collections.emptyList(), pageable, matched.size());
        }
        int end = Math.min(start + pageable.getPageSize(), matched.size());
        return new PageImpl<>(matched.subList(start, end), pageable, matched.size());
    }

    @Override
    public List<RoomTypeSearchResultDTO> getFeaturedRoomTypes(int limit) {
        RoomSearchFilterRequest filter = RoomSearchFilterRequest.builder()
            .sortBy("price_asc")
            .page(0)
            .size(limit)
            .build();
        List<RoomTypeSearchResultDTO> all = buildRoomTypeSearchResults(filter, false);
        return all.stream().limit(limit).collect(Collectors.toList());
    }

    @Override
    public RoomTypeDetailDTO getRoomTypeDetail(Long roomTypeId, LocalDate checkIn, LocalDate checkOut, Integer numGuests) {
        RoomType roomType = roomTypeRepository.findActiveByIdWithBranchAndAmenities(roomTypeId)
            .orElseThrow(() -> new ResourceNotFoundException("Mã loại phòng không tồn tại trong hệ thống"));

        LocalDate effCheckIn = checkIn != null ? checkIn : LocalDate.now().plusDays(1);
        LocalDate effCheckOut = checkOut != null ? checkOut : effCheckIn.plusDays(1);
        if (!effCheckOut.isAfter(effCheckIn) || effCheckIn.isBefore(LocalDate.now())) {
            effCheckIn = LocalDate.now().plusDays(1);
            effCheckOut = effCheckIn.plusDays(1);
        }

        List<Room> operationalRooms = roomRepository.findOperationalRoomsByRoomTypeId(roomTypeId);
        List<Long> bookedRoomIds = roomRepository.findBookedRoomIdsByRoomType(
            roomTypeId, effCheckIn, effCheckOut, ACTIVE_BOOKING_STATUSES
        );
        Set<Long> bookedSet = new HashSet<>(bookedRoomIds);
        int availableCount = (int) operationalRooms.stream()
            .filter(r -> !bookedSet.contains(r.getId()))
            .count();

        PriceCalculationResult priceCalc = calculatePriceForStay(roomType, effCheckIn, effCheckOut);

        List<RoomImage> rawImages = roomImageRepository.findByRoomTypeIdOrderByDisplayOrderAscIdAsc(roomTypeId);
        List<RoomImageDTO> images = mapRoomImages(roomType, rawImages);
        String primaryImageUrl = images.stream()
            .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
            .map(RoomImageDTO::getImageUrl)
            .findFirst()
            .orElseGet(() -> images.isEmpty() ? resolveFallbackRoomImage(roomType.getTypeCode()) : images.get(0).getImageUrl());

        List<AmenityDTO> amenities = mapAmenities(roomType.getAmenities());

        List<PriceList> seasonalList = priceListService.getPriceListsByRoomType(roomTypeId);
        List<PriceAdjustmentDTO> seasonalDtos = seasonalList.stream()
            .map(pl -> PriceAdjustmentDTO.builder()
                .id(pl.getId())
                .priceName(pl.getPriceName())
                .startDate(pl.getStartDate())
                .endDate(pl.getEndDate())
                .price(pl.getPrice())
                .build())
            .collect(Collectors.toList());

        List<Review> approvedReviews = reviewRepository.findAllByRoomTypeIdAndStatusWithCustomer(roomTypeId, "APPROVED");
        double avgRating = approvedReviews.isEmpty()
            ? 5.0
            : Math.round(approvedReviews.stream().mapToInt(Review::getRatingStars).average().orElse(5.0) * 10.0) / 10.0;

        Map<Integer, Long> ratingCounts = new LinkedHashMap<>();
        Map<Integer, Integer> ratingPercentages = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            final int s = star;
            long count = approvedReviews.stream().filter(r -> r.getRatingStars() != null && r.getRatingStars() == s).count();
            ratingCounts.put(star, count);
            int pct = approvedReviews.isEmpty() ? 0 : (int) Math.round((count * 100.0) / approvedReviews.size());
            ratingPercentages.put(star, pct);
        }

        // Other room types in the same branch
        RoomSearchFilterRequest relatedFilter = RoomSearchFilterRequest.builder()
            .branchId(roomType.getBranch().getId())
            .checkIn(effCheckIn)
            .checkOut(effCheckOut)
            .build();
        List<RoomTypeSearchResultDTO> related = buildRoomTypeSearchResults(relatedFilter, false).stream()
            .filter(dto -> !dto.getId().equals(roomTypeId))
            .limit(3)
            .collect(Collectors.toList());

        HotelBranch branch = roomType.getBranch();
        return RoomTypeDetailDTO.builder()
            .id(roomType.getId())
            .branchId(branch.getId())
            .branchCode(branch.getBranchCode())
            .branchName(branch.getBranchName())
            .branchCity(branch.getCity())
            .branchAddress(branch.getAddress())
            .branchPhone(branch.getPhone())
            .branchEmail(branch.getEmail())
            .branchStarRating(branch.getStarRating() != null ? branch.getStarRating() : 5)
            .typeCode(roomType.getTypeCode())
            .typeName(roomType.getTypeName())
            .maxCapacity(roomType.getMaxCapacity())
            .numBeds(roomType.getNumBeds())
            .areaM2(roomType.getAreaM2() != null ? roomType.getAreaM2() : 30)
            .description(roomType.getDescription())
            .basePrice(roomType.getBasePrice())
            .effectivePrice(priceCalc.effectiveNightlyPrice)
            .memberPrice(calculateMemberRate(priceCalc.effectiveNightlyPrice))
            .hasSeasonalPrice(priceCalc.hasSeasonalPrice)
            .seasonalPriceName(priceCalc.seasonalPriceName)
            .totalNights(priceCalc.totalNights)
            .estimatedTotalPrice(priceCalc.totalPrice)
            .requiredDeposit(priceCalc.totalPrice.multiply(DEPOSIT_RATE).setScale(2, RoundingMode.HALF_UP))
            .availableRoomCount(availableCount)
            .totalRoomCount(operationalRooms.size())
            .primaryImageUrl(primaryImageUrl)
            .images(images)
            .amenities(amenities)
            .seasonalPrices(seasonalDtos)
            .averageRating(avgRating)
            .reviewCount(approvedReviews.size())
            .ratingCounts(ratingCounts)
            .ratingPercentages(ratingPercentages)
            .relatedRoomTypes(related)
            .build();
    }

    @Override
    public Page<ReviewDTO> getApprovedReviews(Long roomTypeId, Integer ratingFilter, Boolean hasImages, int page, int size) {
        if (!roomTypeRepository.existsById(roomTypeId)) {
            throw new ResourceNotFoundException("Không tìm thấy hạng phòng");
        }

        List<Review> allApproved = reviewRepository.findAllByRoomTypeIdAndStatusWithCustomer(roomTypeId, "APPROVED");

        List<ReviewDTO> filtered = allApproved.stream()
            .filter(r -> ratingFilter == null || (r.getRatingStars() != null && r.getRatingStars().equals(ratingFilter)))
            .map(this::mapReviewToDTO)
            .filter(dto -> !Boolean.TRUE.equals(hasImages) || (dto.getImageUrls() != null && !dto.getImageUrls().isEmpty()))
            .collect(Collectors.toList());

        int p = Math.max(page, 0);
        int s = size > 0 ? size : 5;
        Pageable pageable = PageRequest.of(p, s);
        int start = (int) pageable.getOffset();
        if (start >= filtered.size()) {
            return new PageImpl<>(Collections.emptyList(), pageable, filtered.size());
        }
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        return new PageImpl<>(filtered.subList(start, end), pageable, filtered.size());
    }

    @Override
    @Cacheable("activeAmenities")
    public List<AmenityDTO> getAllActiveAmenities() {
        return amenityRepository.findByIsActiveTrueOrderByIdAsc().stream()
            .map(a -> AmenityDTO.builder()
                .id(a.getId())
                .amenityCode(a.getAmenityCode())
                .amenityName(a.getAmenityName())
                .iconClass(a.getIconClass() != null ? a.getIconClass() : "bi-check-circle")
                .description(a.getDescription())
                .build())
            .collect(Collectors.toList());
    }

    private List<RoomTypeSearchResultDTO> buildRoomTypeSearchResults(
        RoomSearchFilterRequest filter,
        boolean requireDateAvailability
    ) {
        Long branchId = filter.getBranchId();
        List<RoomType> roomTypes = roomTypeRepository.findActiveWithBranchAndAmenities(branchId);

        if (filter.getCity() != null && !filter.getCity().isBlank()) {
            String cityLower = filter.getCity().trim().toLowerCase();
            roomTypes = roomTypes.stream()
                .filter(rt -> rt.getBranch().getCity() != null && rt.getBranch().getCity().toLowerCase().contains(cityLower))
                .collect(Collectors.toList());
        }

        if (roomTypes.isEmpty()) {
            return Collections.emptyList();
        }

        List<Room> operationalRooms = roomRepository.findOperationalRoomsByBranch(branchId);
        Map<Long, List<Room>> roomsByType = operationalRooms.stream()
            .collect(Collectors.groupingBy(r -> r.getRoomType().getId()));

        Set<Long> bookedRoomIds = new HashSet<>();
        boolean hasValidDateRange = filter.getCheckIn() != null && filter.getCheckOut() != null
            && filter.getCheckOut().isAfter(filter.getCheckIn());

        if (hasValidDateRange) {
            bookedRoomIds.addAll(roomRepository.findBookedRoomIds(
                branchId, filter.getCheckIn(), filter.getCheckOut(), ACTIVE_BOOKING_STATUSES
            ));
        }

        List<Long> roomTypeIds = roomTypes.stream().map(RoomType::getId).collect(Collectors.toList());
        Map<Long, List<RoomImage>> imagesByRoomType = roomImageRepository
            .findByRoomTypeIdInOrderByDisplayOrderAscIdAsc(roomTypeIds)
            .stream()
            .collect(Collectors.groupingBy(img -> img.getRoomType().getId()));

        Map<Long, List<Review>> reviewsByRoomType = reviewRepository
            .findAllByRoomTypeIdInAndStatus(roomTypeIds, "APPROVED")
            .stream()
            .collect(Collectors.groupingBy(rev -> rev.getRoomType().getId()));

        List<RoomTypeSearchResultDTO> results = new ArrayList<>();

        for (RoomType rt : roomTypes) {
            List<Room> typeRooms = roomsByType.getOrDefault(rt.getId(), Collections.emptyList());
            int totalRooms = typeRooms.size();
            int availableRooms;
            if (hasValidDateRange) {
                availableRooms = (int) typeRooms.stream()
                    .filter(r -> !bookedRoomIds.contains(r.getId()))
                    .count();
            } else {
                availableRooms = (int) typeRooms.stream()
                    .filter(r -> r.getStatus() == RoomStatus.AVAILABLE)
                    .count();
            }

            if (requireDateAvailability && availableRooms <= 0) {
                continue;
            }

            // Filter by guest capacity
            if (filter.getNumGuests() != null && filter.getNumGuests() > 0) {
                if (rt.getMaxCapacity() == null || rt.getMaxCapacity() < filter.getNumGuests()) {
                    continue;
                }
            }

            // Filter by number of beds
            if (filter.getNumBeds() != null && filter.getNumBeds() > 0) {
                if (rt.getNumBeds() == null || rt.getNumBeds() < filter.getNumBeds()) {
                    continue;
                }
            }

            // Filter by minimum area
            if (filter.getMinArea() != null && filter.getMinArea() > 0) {
                if (rt.getAreaM2() == null || rt.getAreaM2() < filter.getMinArea()) {
                    continue;
                }
            }

            // Filter by amenities (must contain all selected amenityIds)
            if (filter.getAmenityIds() != null && !filter.getAmenityIds().isEmpty()) {
                Set<Long> rtAmenityIds = rt.getAmenities().stream()
                    .map(Amenity::getId)
                    .collect(Collectors.toSet());
                if (!rtAmenityIds.containsAll(filter.getAmenityIds())) {
                    continue;
                }
            }

            LocalDate calcCheckIn = hasValidDateRange ? filter.getCheckIn() : LocalDate.now();
            LocalDate calcCheckOut = hasValidDateRange ? filter.getCheckOut() : calcCheckIn.plusDays(1);
            PriceCalculationResult priceCalc = calculatePriceForStay(rt, calcCheckIn, calcCheckOut);

            // Filter by price range against effective nightly price
            if (filter.getMinPrice() != null && priceCalc.effectiveNightlyPrice.compareTo(filter.getMinPrice()) < 0) {
                continue;
            }
            if (filter.getMaxPrice() != null && priceCalc.effectiveNightlyPrice.compareTo(filter.getMaxPrice()) > 0) {
                continue;
            }

            List<RoomImage> rtImages = imagesByRoomType.getOrDefault(rt.getId(), Collections.emptyList());
            List<RoomImageDTO> mappedImages = mapRoomImages(rt, rtImages);
            String primaryImg = mappedImages.stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .map(RoomImageDTO::getImageUrl)
                .findFirst()
                .orElseGet(() -> mappedImages.isEmpty() ? resolveFallbackRoomImage(rt.getTypeCode()) : mappedImages.get(0).getImageUrl());

            List<Review> rtReviews = reviewsByRoomType.getOrDefault(rt.getId(), Collections.emptyList());
            double avgRating = rtReviews.isEmpty()
                ? 5.0
                : Math.round(rtReviews.stream().mapToInt(Review::getRatingStars).average().orElse(5.0) * 10.0) / 10.0;

            HotelBranch branch = rt.getBranch();
            results.add(RoomTypeSearchResultDTO.builder()
                .id(rt.getId())
                .branchId(branch.getId())
                .branchCode(branch.getBranchCode())
                .branchName(branch.getBranchName())
                .branchCity(branch.getCity())
                .branchAddress(branch.getAddress())
                .branchStarRating(branch.getStarRating() != null ? branch.getStarRating() : 5)
                .typeCode(rt.getTypeCode())
                .typeName(rt.getTypeName())
                .maxCapacity(rt.getMaxCapacity())
                .numBeds(rt.getNumBeds())
                .areaM2(rt.getAreaM2() != null ? rt.getAreaM2() : 30)
                .description(rt.getDescription())
                .basePrice(rt.getBasePrice())
                .effectivePrice(priceCalc.effectiveNightlyPrice)
                .memberPrice(calculateMemberRate(priceCalc.effectiveNightlyPrice))
                .hasSeasonalPrice(priceCalc.hasSeasonalPrice)
                .seasonalPriceName(priceCalc.seasonalPriceName)
                .totalNights(priceCalc.totalNights)
                .estimatedTotalPrice(priceCalc.totalPrice)
                .requiredDeposit(priceCalc.totalPrice.multiply(DEPOSIT_RATE).setScale(2, RoundingMode.HALF_UP))
                .availableRoomCount(availableRooms)
                .totalRoomCount(totalRooms)
                .primaryImageUrl(primaryImg)
                .imageUrls(mappedImages.stream().map(RoomImageDTO::getImageUrl).collect(Collectors.toList()))
                .amenities(mapAmenities(rt.getAmenities()))
                .averageRating(avgRating)
                .reviewCount(rtReviews.size())
                .build());
        }

        sortSearchResults(results, filter.getSortBy());
        return results;
    }

    private void sortSearchResults(List<RoomTypeSearchResultDTO> results, String sortBy) {
        if (sortBy == null) {
            sortBy = "price_asc";
        }
        switch (sortBy) {
            case "price_desc" -> results.sort(Comparator.comparing(RoomTypeSearchResultDTO::getEffectivePrice).reversed());
            case "capacity_desc" -> results.sort(Comparator.comparing(RoomTypeSearchResultDTO::getMaxCapacity).reversed());
            case "area_desc" -> results.sort(Comparator.comparing(RoomTypeSearchResultDTO::getAreaM2).reversed());
            case "rating_desc" -> results.sort(Comparator.comparingDouble(RoomTypeSearchResultDTO::getAverageRating).reversed());
            default -> results.sort(Comparator.comparing(RoomTypeSearchResultDTO::getEffectivePrice));
        }
    }

    private PriceCalculationResult calculatePriceForStay(RoomType roomType, LocalDate checkIn, LocalDate checkOut) {
        long nights = Math.max(1, ChronoUnit.DAYS.between(checkIn, checkOut));
        List<PriceList> activeSeasonalPrices = priceListService.getPriceListsByRoomType(roomType.getId());

        if (activeSeasonalPrices.isEmpty()) {
            BigDecimal nightly = roomType.getBasePrice();
            BigDecimal total = nightly.multiply(BigDecimal.valueOf(nights));
            return new PriceCalculationResult(nightly, total, nights, false, null);
        }

        BigDecimal total = BigDecimal.ZERO;
        boolean hasSeasonal = false;
        String seasonalName = null;

        for (int i = 0; i < nights; i++) {
            LocalDate currentNight = checkIn.plusDays(i);
            PriceList matchedSeasonal = activeSeasonalPrices.stream()
                .filter(pl -> pl.isEffective(currentNight))
                .max(Comparator.comparing(PriceList::getPrice))
                .orElse(null);

            BigDecimal nightlyPrice = priceListService.calculateEffectivePrice(roomType.getId(), currentNight);
            total = total.add(nightlyPrice);

            if (matchedSeasonal != null) {
                hasSeasonal = true;
                if (seasonalName == null) {
                    seasonalName = matchedSeasonal.getPriceName();
                }
            }
        }

        BigDecimal effectiveNightly = total.divide(BigDecimal.valueOf(nights), 2, RoundingMode.HALF_UP);
        return new PriceCalculationResult(effectiveNightly, total, nights, hasSeasonal, seasonalName);
    }

    private List<AmenityDTO> mapAmenities(Set<Amenity> amenities) {
        if (amenities == null || amenities.isEmpty()) {
            return Collections.emptyList();
        }
        return amenities.stream()
            .filter(a -> !Boolean.FALSE.equals(a.getIsActive()))
            .sorted(Comparator.comparing(Amenity::getId))
            .map(a -> AmenityDTO.builder()
                .id(a.getId())
                .amenityCode(a.getAmenityCode())
                .amenityName(a.getAmenityName())
                .iconClass(a.getIconClass() != null ? a.getIconClass() : "bi-check-circle")
                .description(a.getDescription())
                .build())
            .collect(Collectors.toList());
    }

    private List<RoomImageDTO> mapRoomImages(RoomType roomType, List<RoomImage> rawImages) {
        if (rawImages != null && !rawImages.isEmpty()) {
            return rawImages.stream()
                .map(img -> RoomImageDTO.builder()
                    .id(img.getId())
                    .imageUrl(img.getImageUrl())
                    .caption(img.getCaption() != null ? img.getCaption() : roomType.getTypeName())
                    .isPrimary(Boolean.TRUE.equals(img.getIsPrimary()))
                    .displayOrder(img.getDisplayOrder() != null ? img.getDisplayOrder() : 0)
                    .build())
                .collect(Collectors.toList());
        }
        // Fallback gallery if DB does not have room_images rows for this roomType
        String primary = resolveFallbackRoomImage(roomType.getTypeCode());
        return List.of(
            RoomImageDTO.builder()
                .id(1L)
                .imageUrl(primary)
                .caption(roomType.getTypeName() + " - Không gian phòng ngủ chính")
                .isPrimary(true)
                .displayOrder(1)
                .build(),
            RoomImageDTO.builder()
                .id(2L)
                .imageUrl("https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?auto=format&fit=crop&w=1000&q=80")
                .caption(roomType.getTypeName() + " - Góc thư giãn cùng tầm nhìn")
                .isPrimary(false)
                .displayOrder(2)
                .build(),
            RoomImageDTO.builder()
                .id(3L)
                .imageUrl("https://images.unsplash.com/photo-1584622650111-993a426fbf0a?auto=format&fit=crop&w=1000&q=80")
                .caption(roomType.getTypeName() + " - Phòng tắm cẩm thạch cao cấp")
                .isPrimary(false)
                .displayOrder(3)
                .build()
        );
    }

    private ReviewDTO mapReviewToDTO(Review review) {
        Customer cust = review.getCustomer();
        String custName = cust != null && cust.getFullName() != null ? cust.getFullName() : "Khách lưu trú";
        String initials = Arrays.stream(custName.trim().split("\\s+"))
            .filter(s -> !s.isEmpty())
            .reduce((first, second) -> String.valueOf(first.charAt(0)) + second.charAt(0))
            .map(String::toUpperCase)
            .orElse("KH");
        if (initials.length() > 2) {
            initials = initials.substring(0, 2);
        }

        VipRank rank = (cust != null && cust.getVipRank() != null) ? cust.getVipRank() : VipRank.STANDARD;
        List<String> parsedImages = new ArrayList<>();
        if (review.getImageUrls() != null && !review.getImageUrls().isBlank()) {
            for (String url : review.getImageUrls().split(",")) {
                if (!url.trim().isEmpty()) {
                    parsedImages.add(url.trim());
                }
            }
        }

        return ReviewDTO.builder()
            .id(review.getId())
            .roomTypeId(review.getRoomType().getId())
            .customerName(custName)
            .customerInitials(initials)
            .customerVipRank(rank.name())
            .customerVipLabel(rank.getDisplayName())
            .ratingStars(review.getRatingStars())
            .commentText(review.getCommentText())
            .imageUrls(parsedImages)
            .createdAt(review.getCreatedAt())
            .build();
    }

    private BigDecimal calculateMemberRate(BigDecimal effectivePrice) {
        if (effectivePrice == null) {
            return BigDecimal.ZERO;
        }
        return effectivePrice.multiply(new BigDecimal("0.85"))
            .divide(new BigDecimal("1000"), 0, RoundingMode.HALF_UP)
            .multiply(new BigDecimal("1000"));
    }

    private double[] resolveBranchCoordinates(HotelBranch branch) {
        String code = branch.getBranchCode() != null ? branch.getBranchCode().toUpperCase() : "";
        if (code.contains("DANANG") || code.contains("DN")) {
            return new double[]{16.0594, 108.2458};
        }
        if (code.contains("SAIGON") || code.contains("SG") || code.contains("HCM")) {
            return new double[]{10.7818, 106.7005};
        }
        return new double[]{21.0258, 105.8552};
    }

    private String resolveCoordinatesLabel(HotelBranch branch) {
        String code = branch.getBranchCode() != null ? branch.getBranchCode().toUpperCase() : "";
        if (code.contains("DANANG") || code.contains("DN")) {
            return "16.0594° N - 108.2458° E";
        }
        if (code.contains("SAIGON") || code.contains("SG") || code.contains("HCM")) {
            return "10.7818° N - 106.7005° E";
        }
        return "21.0258° N - 105.8552° E";
    }

    private String resolveCollectionName(HotelBranch branch) {
        String code = branch.getBranchCode() != null ? branch.getBranchCode().toUpperCase() : "";
        if (code.contains("DANANG") || code.contains("DN")) {
            return "Sanctuary Resorts";
        }
        if (code.contains("SAIGON") || code.contains("SG") || code.contains("HCM")) {
            return "City Residences";
        }
        return "Heritage Collection";
    }

    private String resolveCollectionSlug(HotelBranch branch) {
        String code = branch.getBranchCode() != null ? branch.getBranchCode().toUpperCase() : "";
        if (code.contains("DANANG") || code.contains("DN")) {
            return "sanctuary";
        }
        if (code.contains("SAIGON") || code.contains("SG") || code.contains("HCM")) {
            return "residence";
        }
        return "heritage";
    }

    private String resolveBranchImage(HotelBranch branch) {
        if (branch.getImageUrl() != null && !branch.getImageUrl().isBlank()) {
            return branch.getImageUrl();
        }
        String code = branch.getBranchCode() != null ? branch.getBranchCode().toUpperCase() : "";
        if (code.contains("DANANG") || code.contains("DN")) {
            return "https://images.unsplash.com/photo-1571896349842-33c89424de2d?auto=format&fit=crop&w=1000&q=80";
        }
        if (code.contains("SAIGON") || code.contains("SG") || code.contains("HCM")) {
            return "https://images.unsplash.com/photo-1551882547-ff40c63fe5fa?auto=format&fit=crop&w=1000&q=80";
        }
        return "https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1000&q=80";
    }

    private String resolveFallbackRoomImage(String typeCode) {
        String code = typeCode != null ? typeCode.toUpperCase() : "";
        if (code.contains("VIL")) {
            return "https://images.unsplash.com/photo-1580587771525-78b9dba3b914?auto=format&fit=crop&w=1000&q=80";
        }
        if (code.contains("SUI")) {
            return "https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1000&q=80";
        }
        if (code.contains("DLX") || code.contains("SUP")) {
            return "https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1000&q=80";
        }
        return "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=1000&q=80";
    }

    private static class PriceCalculationResult {
        private final BigDecimal effectiveNightlyPrice;
        private final BigDecimal totalPrice;
        private final long totalNights;
        private final boolean hasSeasonalPrice;
        private final String seasonalPriceName;

        private PriceCalculationResult(
            BigDecimal effectiveNightlyPrice,
            BigDecimal totalPrice,
            long totalNights,
            boolean hasSeasonalPrice,
            String seasonalPriceName
        ) {
            this.effectiveNightlyPrice = effectiveNightlyPrice;
            this.totalPrice = totalPrice;
            this.totalNights = totalNights;
            this.hasSeasonalPrice = hasSeasonalPrice;
            this.seasonalPriceName = seasonalPriceName;
        }
    }
}
