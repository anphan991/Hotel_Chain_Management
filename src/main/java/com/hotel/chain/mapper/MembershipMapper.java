package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.MembershipPolicyFormRequest;
import com.hotel.chain.dto.response.LoyaltySummaryDTO;
import com.hotel.chain.dto.response.MembershipTierPolicyDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.LoyaltyTransaction;
import com.hotel.chain.entity.MembershipTierPolicy;
import com.hotel.chain.entity.enums.VipRank;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;

/**
 * Manual mapper chuyển đổi Entity ↔ DTO cho chính sách hạng thành viên VIP và tóm tắt điểm thưởng.
 * Không phụ thuộc Repository.
 */
@Component
public class MembershipMapper {

    public static final String CHAIN_SCOPE_LABEL = "Toàn chuỗi UTEHotel";

    public MembershipTierPolicyDTO toDto(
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
            .branchName(entity.getBranch() != null ? entity.getBranch().getBranchName() : CHAIN_SCOPE_LABEL)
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

    public MembershipTierPolicyDTO buildDefaultFallbackPolicy(VipRank rank) {
        VipRank safeRank = rank != null ? rank : VipRank.STANDARD;
        return switch (safeRank) {
            case SILVER -> MembershipTierPolicyDTO.builder()
                .branchName(CHAIN_SCOPE_LABEL).overriddenByBranch(false)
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
                .branchName(CHAIN_SCOPE_LABEL).overriddenByBranch(false)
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
                .branchName(CHAIN_SCOPE_LABEL).overriddenByBranch(false)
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
                .branchName(CHAIN_SCOPE_LABEL).overriddenByBranch(false)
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

    public MembershipTierPolicy toNewPolicy(HotelBranch branch, VipRank rank) {
        Long branchId = branch != null ? branch.getId() : null;
        return MembershipTierPolicy.builder()
            .policyScopeKey(MembershipTierPolicy.buildScopeKey(branchId, rank))
            .vipRank(rank)
            .branch(branch)
            .build();
    }

    public void applyFormToEntity(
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

    public LoyaltySummaryDTO toLoyaltySummaryDto(
        Account acc,
        Customer customer,
        List<MembershipTierPolicyDTO> chainPolicies,
        List<LoyaltyTransaction> transactions,
        List<Booking> recentBookings
    ) {
        VipRank currentRank = (customer != null && customer.getVipRank() != null)
            ? customer.getVipRank()
            : VipRank.STANDARD;
        BigDecimal totalSpent = customer != null ? customer.getSafeTotalSpent() : BigDecimal.ZERO;
        int points = customer != null ? customer.getSafeLoyaltyPoints() : 0;

        List<MembershipTierPolicyDTO> safePolicies = chainPolicies != null ? chainPolicies : Collections.emptyList();
        MembershipTierPolicyDTO nextPolicy = safePolicies.stream()
            .filter(p -> p.getVipRank() != null && p.getVipRank().ordinal() > currentRank.ordinal())
            .findFirst()
            .orElse(null);

        VipRank nextRank = nextPolicy != null ? nextPolicy.getVipRank() : null;
        String nextRankName = nextPolicy != null ? nextPolicy.getTierName() : null;
        BigDecimal nextThreshold = nextPolicy != null ? nextPolicy.getMinTotalSpent() : totalSpent;
        BigDecimal amountToNext = nextPolicy != null
            ? nextThreshold.subtract(totalSpent).max(BigDecimal.ZERO)
            : BigDecimal.ZERO;
        int progressPercent = 100;
        if (nextPolicy != null && nextThreshold != null && nextThreshold.compareTo(BigDecimal.ZERO) > 0) {
            progressPercent = Math.min(100, Math.max(0,
                totalSpent.multiply(BigDecimal.valueOf(100))
                    .divide(nextThreshold, 0, RoundingMode.FLOOR)
                    .intValue()));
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
            .chainPolicies(safePolicies)
            .transactions(transactions != null ? transactions : Collections.emptyList())
            .recentBookings(recentBookings != null ? recentBookings : Collections.emptyList())
            .build();
    }
}
