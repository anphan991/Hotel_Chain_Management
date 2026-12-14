package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.MembershipPolicyFormRequest;
import com.hotel.chain.dto.response.BookingPricingQuoteDTO;
import com.hotel.chain.dto.response.LoyaltySummaryDTO;
import com.hotel.chain.dto.response.MembershipTierPolicyDTO;
import com.hotel.chain.dto.response.RoomTypeDetailDTO;
import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.LoyaltyTransactionType;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.*;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.RoomSearchService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class MembershipServiceImpl implements MembershipService {

    private static final BigDecimal ONLINE_DEPOSIT_RATE = new BigDecimal("0.50");
    private static final BigDecimal VND_PER_BASE_POINT = new BigDecimal("100000");

    private final MembershipTierPolicyRepository policyRepository;
    private final LoyaltyTransactionRepository transactionRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final HotelBranchRepository branchRepository;
    private final BookingRepository bookingRepository;
    private final RoomSearchService roomSearchService;

    public MembershipServiceImpl(
        MembershipTierPolicyRepository policyRepository,
        LoyaltyTransactionRepository transactionRepository,
        CustomerRepository customerRepository,
        AccountRepository accountRepository,
        HotelBranchRepository branchRepository,
        BookingRepository bookingRepository,
        RoomSearchService roomSearchService
    ) {
        this.policyRepository = policyRepository;
        this.transactionRepository = transactionRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.branchRepository = branchRepository;
        this.bookingRepository = bookingRepository;
        this.roomSearchService = roomSearchService;
    }

    @Override
    @Transactional(readOnly = true)
    public MembershipTierPolicyDTO resolveEffectivePolicy(Long branchId, VipRank rank) {
        VipRank safeRank = rank != null ? rank : VipRank.STANDARD;
        MembershipTierPolicy chainPolicy = policyRepository.findByBranchIsNullAndVipRank(safeRank).orElse(null);

        if (branchId != null) {
            MembershipTierPolicy branchPolicy = policyRepository
                .findByBranchIdAndVipRank(branchId, safeRank)
                .filter(p -> Boolean.TRUE.equals(p.getIsActive()))
                .orElse(null);
            if (branchPolicy != null) {
                return toDto(branchPolicy, true, chainPolicy);
            }
        }

        if (chainPolicy != null) {
            return toDto(chainPolicy, false, chainPolicy);
        }
        return buildDefaultFallbackPolicy(safeRank);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MembershipTierPolicyDTO> getChainPolicies() {
        List<MembershipTierPolicyDTO> list = new ArrayList<>();
        for (VipRank rank : VipRank.values()) {
            list.add(resolveEffectivePolicy(null, rank));
        }
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MembershipTierPolicyDTO> getEffectivePoliciesForBranch(Long branchId) {
        List<MembershipTierPolicyDTO> list = new ArrayList<>();
        for (VipRank rank : VipRank.values()) {
            list.add(resolveEffectivePolicy(branchId, rank));
        }
        return list;
    }

    @Override
    @Transactional
    public void saveChainPolicy(MembershipPolicyFormRequest form) {
        VipRank rank = form.getVipRank();
        String key = MembershipTierPolicy.buildScopeKey(null, rank);
        MembershipTierPolicy policy = policyRepository.findByPolicyScopeKey(key)
            .orElseGet(() -> MembershipTierPolicy.builder()
                .policyScopeKey(key)
                .vipRank(rank)
                .branch(null)
                .build());

        applyFormToEntity(policy, form, rank, true);
        policyRepository.save(policy);
    }

    @Override
    @Transactional
    public void saveBranchOverride(Long branchId, MembershipPolicyFormRequest form) {
        HotelBranch branch = branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi nhánh #" + branchId));
        VipRank rank = form.getVipRank();
        MembershipTierPolicyDTO chainDefault = resolveEffectivePolicy(null, rank);

        String key = MembershipTierPolicy.buildScopeKey(branchId, rank);
        MembershipTierPolicy policy = policyRepository.findByPolicyScopeKey(key)
            .orElseGet(() -> MembershipTierPolicy.builder()
                .policyScopeKey(key)
                .vipRank(rank)
                .branch(branch)
                .build());

        // Ngưỡng chi tiêu tích lũy luôn lấy theo chuẩn chuỗi
        form.setMinTotalSpent(chainDefault.getMinTotalSpent());
        applyFormToEntity(policy, form, rank, false);
        policyRepository.save(policy);
    }

    @Override
    @Transactional
    public void resetBranchOverride(Long branchId, VipRank rank) {
        String key = MembershipTierPolicy.buildScopeKey(branchId, rank);
        policyRepository.findByPolicyScopeKey(key).ifPresent(policyRepository::delete);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingPricingQuoteDTO calculateQuote(
        Long roomTypeId,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        int quantity,
        int numGuests,
        Integer requestedPointsToRedeem,
        Long authenticatedAccountId
    ) {
        int safeQty = Math.max(1, quantity);
        int safeGuests = Math.max(1, numGuests);
        long totalNights = Math.max(1L, ChronoUnit.DAYS.between(checkInDate, checkOutDate));

        RoomTypeDetailDTO detail = roomSearchService.getRoomTypeDetail(
            roomTypeId, checkInDate, checkOutDate, safeGuests
        );
        BigDecimal grossNightly = detail.getEffectivePrice() != null
            ? detail.getEffectivePrice().setScale(0, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;
        BigDecimal grossTotal = grossNightly
            .multiply(BigDecimal.valueOf(totalNights))
            .multiply(BigDecimal.valueOf(safeQty))
            .setScale(0, RoundingMode.HALF_UP);

        if (authenticatedAccountId == null) {
            BigDecimal guestDeposit = grossTotal.multiply(ONLINE_DEPOSIT_RATE).setScale(0, RoundingMode.HALF_UP);
            return BookingPricingQuoteDTO.builder()
                .authenticatedMember(false)
                .branchOverrideApplied(false)
                .appliedVipRank(null)
                .tierName("Khách vãng lai")
                .totalNights(totalNights)
                .quantity(safeQty)
                .hasSeasonalPrice(detail.isHasSeasonalPrice())
                .seasonalPriceName(detail.getSeasonalPriceName())
                .seasonalDiscountBlocked(false)
                .grossNightlyPrice(grossNightly)
                .grossTotalAmount(grossTotal)
                .effectiveNightlyPrice(grossNightly)
                .tierDiscountPercent(BigDecimal.ZERO)
                .tierDiscountAmount(BigDecimal.ZERO)
                .subtotalAfterTier(grossTotal)
                .availablePoints(0)
                .pointRedeemValueVnd(1000)
                .redeemMaxPercent(0)
                .maxRedeemablePoints(0)
                .pointsUsed(0)
                .pointsDiscountAmount(BigDecimal.ZERO)
                .finalTotalAmount(grossTotal)
                .requiredDeposit(guestDeposit)
                .remainingAtCheckOut(grossTotal.subtract(guestDeposit).max(BigDecimal.ZERO))
                .expectedBaseEarnPoints(0)
                .seasonalBonusPoints(0)
                .totalExpectedEarnPoints(0)
                .baseServiceCredit(BigDecimal.ZERO)
                .seasonalBonusCredit(BigDecimal.ZERO)
                .serviceCreditGranted(BigDecimal.ZERO)
                .flexibleHoursGranted(0)
                .upgradeEligible(false)
                .perkSummary("Đăng nhập tài khoản thành viên để áp dụng ưu đãi theo hạng và tích điểm.")
                .build();
        }

        Customer customer = customerRepository.findByAccountId(authenticatedAccountId).orElse(null);
        VipRank rank = (customer != null && customer.getVipRank() != null) ? customer.getVipRank() : VipRank.STANDARD;
        MembershipTierPolicyDTO policy = resolveEffectivePolicy(detail.getBranchId(), rank);

        boolean hasSeasonal = detail.isHasSeasonalPrice();
        boolean seasonalBlocked = hasSeasonal && policy.isBlockDiscountOnSeasonal();

        BigDecimal appliedDiscountPercent;
        BigDecimal effectiveNightly;
        BigDecimal subtotalAfterTier;
        BigDecimal tierDiscountAmount;
        int seasonalBonusPts;
        BigDecimal seasonalBonusCredit;

        if (seasonalBlocked) {
            appliedDiscountPercent = BigDecimal.ZERO;
            effectiveNightly = grossNightly;
            subtotalAfterTier = grossTotal;
            tierDiscountAmount = BigDecimal.ZERO;
            seasonalBonusPts = policy.getSeasonalBonusPoints();
            seasonalBonusCredit = policy.getSeasonalBonusCredit() != null
                ? policy.getSeasonalBonusCredit() : BigDecimal.ZERO;
        } else {
            appliedDiscountPercent = policy.getDiscountPercent() != null
                ? policy.getDiscountPercent() : BigDecimal.ZERO;
            effectiveNightly = calculateEffectiveNightlyRate(grossNightly, appliedDiscountPercent);
            subtotalAfterTier = effectiveNightly
                .multiply(BigDecimal.valueOf(totalNights))
                .multiply(BigDecimal.valueOf(safeQty))
                .setScale(0, RoundingMode.HALF_UP);
            tierDiscountAmount = grossTotal.subtract(subtotalAfterTier).max(BigDecimal.ZERO);
            seasonalBonusPts = 0;
            seasonalBonusCredit = BigDecimal.ZERO;
        }

        int availablePoints = customer != null ? customer.getSafeLoyaltyPoints() : 0;
        int pointValueVnd = Math.max(100, policy.getPointRedeemValueVnd());
        int redeemMaxPercent = Math.max(0, policy.getRedeemMaxPercent());

        BigDecimal maxRedeemVnd = subtotalAfterTier
            .multiply(BigDecimal.valueOf(redeemMaxPercent))
            .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
        int maxByCap = maxRedeemVnd.divide(BigDecimal.valueOf(pointValueVnd), 0, RoundingMode.FLOOR).intValue();
        int maxRedeemablePoints = Math.min(availablePoints, Math.max(0, maxByCap));

        int requestedPts = requestedPointsToRedeem != null ? Math.max(0, requestedPointsToRedeem) : 0;
        int pointsUsed = Math.min(requestedPts, maxRedeemablePoints);
        BigDecimal pointsDiscountAmount = BigDecimal.valueOf(pointsUsed)
            .multiply(BigDecimal.valueOf(pointValueVnd))
            .setScale(0, RoundingMode.HALF_UP);

        BigDecimal finalTotalAmount = subtotalAfterTier.subtract(pointsDiscountAmount).max(BigDecimal.ZERO);
        BigDecimal requiredDeposit = finalTotalAmount.multiply(ONLINE_DEPOSIT_RATE).setScale(0, RoundingMode.HALF_UP);
        BigDecimal remainingAtCheckOut = finalTotalAmount.subtract(requiredDeposit).max(BigDecimal.ZERO);

        BigDecimal multiplier = policy.getPointsMultiplier() != null ? policy.getPointsMultiplier() : BigDecimal.ONE;
        int baseEarnPoints = finalTotalAmount
            .divide(VND_PER_BASE_POINT, 4, RoundingMode.DOWN)
            .multiply(multiplier)
            .setScale(0, RoundingMode.FLOOR)
            .intValue();
        int totalExpectedPoints = Math.max(0, baseEarnPoints) + Math.max(0, seasonalBonusPts);

        BigDecimal baseCredit = policy.getServiceCreditAmount() != null ? policy.getServiceCreditAmount() : BigDecimal.ZERO;
        BigDecimal totalServiceCredit = baseCredit.add(seasonalBonusCredit).setScale(0, RoundingMode.HALF_UP);

        return BookingPricingQuoteDTO.builder()
            .authenticatedMember(true)
            .branchOverrideApplied(policy.isOverriddenByBranch())
            .appliedVipRank(rank)
            .tierName(policy.getTierName())
            .totalNights(totalNights)
            .quantity(safeQty)
            .hasSeasonalPrice(hasSeasonal)
            .seasonalPriceName(detail.getSeasonalPriceName())
            .seasonalDiscountBlocked(seasonalBlocked)
            .grossNightlyPrice(grossNightly)
            .grossTotalAmount(grossTotal)
            .effectiveNightlyPrice(effectiveNightly)
            .tierDiscountPercent(appliedDiscountPercent)
            .tierDiscountAmount(tierDiscountAmount)
            .subtotalAfterTier(subtotalAfterTier)
            .availablePoints(availablePoints)
            .pointRedeemValueVnd(pointValueVnd)
            .redeemMaxPercent(redeemMaxPercent)
            .maxRedeemablePoints(maxRedeemablePoints)
            .pointsUsed(pointsUsed)
            .pointsDiscountAmount(pointsDiscountAmount)
            .finalTotalAmount(finalTotalAmount)
            .requiredDeposit(requiredDeposit)
            .remainingAtCheckOut(remainingAtCheckOut)
            .expectedBaseEarnPoints(Math.max(0, baseEarnPoints))
            .seasonalBonusPoints(Math.max(0, seasonalBonusPts))
            .totalExpectedEarnPoints(totalExpectedPoints)
            .baseServiceCredit(baseCredit)
            .seasonalBonusCredit(seasonalBonusCredit)
            .serviceCreditGranted(totalServiceCredit)
            .flexibleHoursGranted(policy.getFlexibleHours())
            .upgradeEligible(policy.isAllowFreeUpgrade())
            .perkSummary(policy.getPerkSummary())
            .build();
    }

    @Override
    @Transactional
    public void reserveRedeemedPoints(Customer customer, Booking booking, int pointsToUse, BigDecimal discountAmount) {
        if (customer == null || booking == null || pointsToUse <= 0) {
            return;
        }
        int currentPoints = customer.getSafeLoyaltyPoints();
        int safeDeduct = Math.min(currentPoints, pointsToUse);
        if (safeDeduct <= 0) {
            return;
        }
        int balanceAfter = currentPoints - safeDeduct;
        customer.setLoyaltyPoints(balanceAfter);
        customerRepository.save(customer);

        booking.setPointsUsed(safeDeduct);
        booking.setPointsDiscountAmount(discountAmount != null ? discountAmount : BigDecimal.ZERO);
        booking.setPointsReserved(true);

        transactionRepository.save(LoyaltyTransaction.builder()
            .customer(customer)
            .booking(booking)
            .branch(booking.getBranch())
            .transactionType(LoyaltyTransactionType.REDEEM)
            .pointsDelta(-safeDeduct)
            .balanceAfter(balanceAfter)
            .amountReferenceVnd(discountAmount != null ? discountAmount : BigDecimal.ZERO)
            .description("Đổi " + safeDeduct + " điểm trừ trực tiếp vào đơn " + booking.getBookingCode())
            .build());
    }

    @Override
    @Transactional
    public void refundReservedPoints(Booking booking, String reason) {
        if (booking == null || !Boolean.TRUE.equals(booking.getPointsReserved())) {
            return;
        }
        int pts = booking.getPointsUsed() != null ? booking.getPointsUsed() : 0;
        if (pts <= 0 || booking.getCustomer() == null) {
            booking.setPointsReserved(false);
            return;
        }
        Customer customer = booking.getCustomer();
        int balanceAfter = customer.getSafeLoyaltyPoints() + pts;
        customer.setLoyaltyPoints(balanceAfter);
        customerRepository.save(customer);

        BigDecimal refAmount = booking.getPointsDiscountAmount();
        booking.setPointsReserved(false);
        booking.setPointsUsed(0);
        booking.setPointsDiscountAmount(BigDecimal.ZERO);

        transactionRepository.save(LoyaltyTransaction.builder()
            .customer(customer)
            .booking(booking)
            .branch(booking.getBranch())
            .transactionType(LoyaltyTransactionType.REFUND)
            .pointsDelta(pts)
            .balanceAfter(balanceAfter)
            .amountReferenceVnd(refAmount != null ? refAmount : BigDecimal.ZERO)
            .description(StringUtils.hasText(reason) ? reason : ("Hoàn điểm từ đơn " + booking.getBookingCode()))
            .build());
    }

    @Override
    @Transactional
    public VipRank awardLoyaltyAndUpgradeTier(Booking booking, BigDecimal qualifyingAmountVnd) {
        if (booking == null || booking.getCustomer() == null) {
            return VipRank.STANDARD;
        }
        Customer customer = booking.getCustomer();
        VipRank currentRank = customer.getVipRank() != null ? customer.getVipRank() : VipRank.STANDARD;

        if (Boolean.TRUE.equals(booking.getLoyaltyRewarded())) {
            return currentRank;
        }

        BigDecimal spend = (qualifyingAmountVnd != null && qualifyingAmountVnd.compareTo(BigDecimal.ZERO) > 0)
            ? qualifyingAmountVnd
            : (booking.getTotalAmount() != null ? booking.getTotalAmount() : BigDecimal.ZERO);

        Long branchId = booking.getBranch() != null ? booking.getBranch().getId() : null;
        MembershipTierPolicyDTO policy = resolveEffectivePolicy(branchId, currentRank);
        BigDecimal multiplier = policy.getPointsMultiplier() != null ? policy.getPointsMultiplier() : BigDecimal.ONE;

        int earnPts = spend
            .divide(VND_PER_BASE_POINT, 4, RoundingMode.DOWN)
            .multiply(multiplier)
            .setScale(0, RoundingMode.FLOOR)
            .intValue();
        int seasonalPts = booking.getSeasonalBonusPoints() != null ? Math.max(0, booking.getSeasonalBonusPoints()) : 0;

        int runningBalance = customer.getSafeLoyaltyPoints();
        if (earnPts > 0) {
            runningBalance += earnPts;
            transactionRepository.save(LoyaltyTransaction.builder()
                .customer(customer)
                .booking(booking)
                .branch(booking.getBranch())
                .transactionType(LoyaltyTransactionType.EARN)
                .pointsDelta(earnPts)
                .balanceAfter(runningBalance)
                .amountReferenceVnd(spend)
                .description("Tích điểm hoàn tất lưu trú đơn " + booking.getBookingCode())
                .build());
        }
        if (seasonalPts > 0) {
            runningBalance += seasonalPts;
            transactionRepository.save(LoyaltyTransaction.builder()
                .customer(customer)
                .booking(booking)
                .branch(booking.getBranch())
                .transactionType(LoyaltyTransactionType.SEASONAL_BONUS)
                .pointsDelta(seasonalPts)
                .balanceAfter(runningBalance)
                .amountReferenceVnd(spend)
                .description("Điểm thưởng mùa cao điểm cho đơn " + booking.getBookingCode())
                .build());
        }

        BigDecimal newTotalSpent = customer.getSafeTotalSpent().add(spend);
        customer.setTotalSpent(newTotalSpent);
        customer.setLoyaltyPoints(runningBalance);

        VipRank evaluatedRank = evaluateRankForTotalSpent(newTotalSpent, currentRank);
        customer.setVipRank(evaluatedRank);
        customerRepository.save(customer);

        booking.setLoyaltyRewarded(true);
        bookingRepository.save(booking);
        return evaluatedRank;
    }

    @Override
    @Transactional(readOnly = true)
    public LoyaltySummaryDTO getCustomerLoyaltySummary(Long accountId) {
        Account acc = accountRepository.findById(accountId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản."));
        Customer customer = customerRepository.findByAccountId(accountId).orElse(null);

        VipRank currentRank = (customer != null && customer.getVipRank() != null)
            ? customer.getVipRank()
            : VipRank.STANDARD;
        BigDecimal totalSpent = customer != null ? customer.getSafeTotalSpent() : BigDecimal.ZERO;
        int points = customer != null ? customer.getSafeLoyaltyPoints() : 0;

        List<MembershipTierPolicyDTO> chainPolicies = getChainPolicies();
        MembershipTierPolicyDTO nextPolicy = chainPolicies.stream()
            .filter(p -> p.getVipRank().ordinal() > currentRank.ordinal())
            .findFirst()
            .orElse(null);

        VipRank nextRank = nextPolicy != null ? nextPolicy.getVipRank() : null;
        String nextRankName = nextPolicy != null ? nextPolicy.getTierName() : null;
        BigDecimal nextThreshold = nextPolicy != null ? nextPolicy.getMinTotalSpent() : totalSpent;
        BigDecimal amountToNext = nextPolicy != null
            ? nextThreshold.subtract(totalSpent).max(BigDecimal.ZERO)
            : BigDecimal.ZERO;
        int progressPercent = 100;
        if (nextPolicy != null && nextThreshold.compareTo(BigDecimal.ZERO) > 0) {
            progressPercent = Math.min(100, Math.max(0,
                totalSpent.multiply(BigDecimal.valueOf(100))
                    .divide(nextThreshold, 0, RoundingMode.FLOOR)
                    .intValue()));
        }

        List<LoyaltyTransaction> transactions = customer != null
            ? transactionRepository.findTop30ByCustomerIdOrderByCreatedAtDescIdDesc(customer.getId())
            : Collections.emptyList();
        List<Booking> bookings = customer != null
            ? bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
            : Collections.emptyList();
        for (Booking b : bookings) {
            if (b.getBranch() != null) {
                b.getBranch().getBranchName();
            }
        }

        return LoyaltySummaryDTO.builder()
            .username(acc.getUsername())
            .fullName(customer != null ? customer.getFullName() : acc.getFullName())
            .email(customer != null ? customer.getEmail() : acc.getEmail())
            .phone(customer != null ? customer.getPhone() : acc.getPhone())
            .identityCard(customer != null ? customer.getIdentityCard() : null)
            .address(customer != null ? customer.getAddress() : null)
            .avatarUrl(acc.getAvatarUrl())
            .currentRank(currentRank)
            .currentRankName(currentRank.getDisplayName())
            .totalSpent(totalSpent)
            .loyaltyPoints(points)
            .nextRank(nextRank)
            .nextRankName(nextRankName)
            .nextTierThreshold(nextThreshold)
            .amountToNextTier(amountToNext)
            .progressPercent(progressPercent)
            .chainPolicies(chainPolicies)
            .transactions(transactions)
            .recentBookings(bookings)
            .build();
    }

    @Override
    public BigDecimal calculateEffectiveNightlyRate(BigDecimal grossNightly, BigDecimal discountPercent) {
        if (grossNightly == null) {
            return BigDecimal.ZERO;
        }
        if (discountPercent == null || discountPercent.compareTo(BigDecimal.ZERO) <= 0) {
            return grossNightly.setScale(0, RoundingMode.HALF_UP);
        }
        BigDecimal factor = BigDecimal.valueOf(100).subtract(discountPercent);
        return grossNightly.multiply(factor)
            .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

    private VipRank evaluateRankForTotalSpent(BigDecimal totalSpent, VipRank currentRank) {
        VipRank highestEligible = currentRank != null ? currentRank : VipRank.STANDARD;
        List<MembershipTierPolicyDTO> policies = getChainPolicies();
        for (MembershipTierPolicyDTO p : policies) {
            if (p.getMinTotalSpent() != null && totalSpent.compareTo(p.getMinTotalSpent()) >= 0) {
                if (p.getVipRank().ordinal() > highestEligible.ordinal()) {
                    highestEligible = p.getVipRank();
                }
            }
        }
        return highestEligible;
    }

    private void applyFormToEntity(
        MembershipTierPolicy policy,
        MembershipPolicyFormRequest form,
        VipRank rank,
        boolean updateMinSpent
    ) {
        policy.setTierName(StringUtils.hasText(form.getTierName()) ? form.getTierName().trim() : rank.getDisplayName());
        if (updateMinSpent || policy.getMinTotalSpent() == null) {
            policy.setMinTotalSpent(form.getMinTotalSpent() != null ? form.getMinTotalSpent() : BigDecimal.ZERO);
        }
        policy.setDiscountPercent(form.getDiscountPercent() != null ? form.getDiscountPercent() : BigDecimal.ZERO);
        policy.setPointsMultiplier(form.getPointsMultiplier() != null ? form.getPointsMultiplier() : BigDecimal.ONE);
        policy.setPointRedeemValueVnd(form.getPointRedeemValueVnd() != null ? form.getPointRedeemValueVnd() : 1000);
        policy.setRedeemMaxPercent(form.getRedeemMaxPercent() != null ? form.getRedeemMaxPercent() : 20);
        policy.setServiceCreditAmount(form.getServiceCreditAmount() != null ? form.getServiceCreditAmount() : BigDecimal.ZERO);
        policy.setFlexibleHours(form.getFlexibleHours() != null ? form.getFlexibleHours() : 0);
        policy.setAllowFreeUpgrade(Boolean.TRUE.equals(form.getAllowFreeUpgrade()));
        policy.setBlockDiscountOnSeasonal(Boolean.TRUE.equals(form.getBlockDiscountOnSeasonal()));
        policy.setSeasonalBonusPoints(form.getSeasonalBonusPoints() != null ? form.getSeasonalBonusPoints() : 0);
        policy.setSeasonalBonusCredit(form.getSeasonalBonusCredit() != null ? form.getSeasonalBonusCredit() : BigDecimal.ZERO);
        policy.setPerkSummary(form.getPerkSummary() != null ? form.getPerkSummary().trim() : "");
        policy.setIsActive(true);
    }

    private MembershipTierPolicyDTO toDto(
        MembershipTierPolicy entity,
        boolean overridden,
        MembershipTierPolicy chainPolicy
    ) {
        BigDecimal minSpent = (chainPolicy != null && chainPolicy.getMinTotalSpent() != null)
            ? chainPolicy.getMinTotalSpent()
            : entity.getMinTotalSpent();
        return MembershipTierPolicyDTO.builder()
            .id(entity.getId())
            .branchId(entity.getBranch() != null ? entity.getBranch().getId() : null)
            .branchName(entity.getBranch() != null ? entity.getBranch().getBranchName() : "Toàn chuỗi UTEHotel")
            .overriddenByBranch(overridden)
            .vipRank(entity.getVipRank())
            .tierName(entity.getTierName())
            .minTotalSpent(minSpent != null ? minSpent : BigDecimal.ZERO)
            .discountPercent(entity.getDiscountPercent())
            .pointsMultiplier(entity.getPointsMultiplier())
            .pointRedeemValueVnd(entity.getPointRedeemValueVnd())
            .redeemMaxPercent(entity.getRedeemMaxPercent())
            .serviceCreditAmount(entity.getServiceCreditAmount())
            .flexibleHours(entity.getFlexibleHours())
            .allowFreeUpgrade(Boolean.TRUE.equals(entity.getAllowFreeUpgrade()))
            .blockDiscountOnSeasonal(Boolean.TRUE.equals(entity.getBlockDiscountOnSeasonal()))
            .seasonalBonusPoints(entity.getSeasonalBonusPoints())
            .seasonalBonusCredit(entity.getSeasonalBonusCredit())
            .perkSummary(entity.getPerkSummary())
            .active(Boolean.TRUE.equals(entity.getIsActive()))
            .build();
    }

    private MembershipTierPolicyDTO buildDefaultFallbackPolicy(VipRank rank) {
        return switch (rank) {
            case SILVER -> MembershipTierPolicyDTO.builder()
                .branchName("Toàn chuỗi UTEHotel").overriddenByBranch(false)
                .vipRank(VipRank.SILVER).tierName(VipRank.SILVER.getDisplayName())
                .minTotalSpent(new BigDecimal("5000000"))
                .discountPercent(new BigDecimal("5.00"))
                .pointsMultiplier(new BigDecimal("1.20"))
                .pointRedeemValueVnd(1000).redeemMaxPercent(20)
                .serviceCreditAmount(BigDecimal.ZERO).flexibleHours(1)
                .allowFreeUpgrade(false).blockDiscountOnSeasonal(true)
                .seasonalBonusPoints(150).seasonalBonusCredit(new BigDecimal("100000"))
                .perkSummary("Giảm 5% giá phòng thường, tích điểm x1.2, linh hoạt +1 giờ.")
                .active(true).build();
            case GOLD -> MembershipTierPolicyDTO.builder()
                .branchName("Toàn chuỗi UTEHotel").overriddenByBranch(false)
                .vipRank(VipRank.GOLD).tierName(VipRank.GOLD.getDisplayName())
                .minTotalSpent(new BigDecimal("15000000"))
                .discountPercent(new BigDecimal("10.00"))
                .pointsMultiplier(new BigDecimal("1.50"))
                .pointRedeemValueVnd(1000).redeemMaxPercent(25)
                .serviceCreditAmount(new BigDecimal("200000")).flexibleHours(2)
                .allowFreeUpgrade(true).blockDiscountOnSeasonal(true)
                .seasonalBonusPoints(300).seasonalBonusCredit(new BigDecimal("150000"))
                .perkSummary("Giảm 10% giá phòng thường, 200.000 đ credit dịch vụ, nâng hạng miễn phí, linh hoạt +2 giờ.")
                .active(true).build();
            case PLATINUM -> MembershipTierPolicyDTO.builder()
                .branchName("Toàn chuỗi UTEHotel").overriddenByBranch(false)
                .vipRank(VipRank.PLATINUM).tierName(VipRank.PLATINUM.getDisplayName())
                .minTotalSpent(new BigDecimal("30000000"))
                .discountPercent(new BigDecimal("15.00"))
                .pointsMultiplier(new BigDecimal("2.00"))
                .pointRedeemValueVnd(1000).redeemMaxPercent(30)
                .serviceCreditAmount(new BigDecimal("500000")).flexibleHours(4)
                .allowFreeUpgrade(true).blockDiscountOnSeasonal(true)
                .seasonalBonusPoints(600).seasonalBonusCredit(new BigDecimal("300000"))
                .perkSummary("Giảm 15% giá phòng thường, 500.000 đ credit dịch vụ, nâng hạng miễn phí, linh hoạt +4 giờ.")
                .active(true).build();
            default -> MembershipTierPolicyDTO.builder()
                .branchName("Toàn chuỗi UTEHotel").overriddenByBranch(false)
                .vipRank(VipRank.STANDARD).tierName("Standard Member")
                .minTotalSpent(BigDecimal.ZERO)
                .discountPercent(BigDecimal.ZERO)
                .pointsMultiplier(BigDecimal.ONE)
                .pointRedeemValueVnd(1000).redeemMaxPercent(0)
                .serviceCreditAmount(BigDecimal.ZERO).flexibleHours(0)
                .allowFreeUpgrade(false).blockDiscountOnSeasonal(true)
                .seasonalBonusPoints(50).seasonalBonusCredit(BigDecimal.ZERO)
                .perkSummary("Tích điểm x1.0 cho mỗi kỳ lưu trú.")
                .active(true).build();
        };
    }
}
