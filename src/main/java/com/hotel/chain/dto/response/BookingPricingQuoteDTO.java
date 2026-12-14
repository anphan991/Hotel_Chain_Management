package com.hotel.chain.dto.response;

import com.hotel.chain.entity.enums.VipRank;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingPricingQuoteDTO {
    private boolean authenticatedMember;
    private boolean branchOverrideApplied;
    private VipRank appliedVipRank;
    private String tierName;

    private long totalNights;
    private int quantity;
    private boolean hasSeasonalPrice;
    private String seasonalPriceName;
    private boolean seasonalDiscountBlocked;

    private BigDecimal grossNightlyPrice;
    private BigDecimal grossTotalAmount;
    private BigDecimal effectiveNightlyPrice;
    private BigDecimal tierDiscountPercent;
    private BigDecimal tierDiscountAmount;
    private BigDecimal subtotalAfterTier;

    private int availablePoints;
    private int pointRedeemValueVnd;
    private int redeemMaxPercent;
    private int maxRedeemablePoints;
    private int pointsUsed;
    private BigDecimal pointsDiscountAmount;

    private BigDecimal finalTotalAmount;
    private BigDecimal requiredDeposit;
    private BigDecimal remainingAtCheckOut;

    private int expectedBaseEarnPoints;
    private int seasonalBonusPoints;
    private int totalExpectedEarnPoints;

    private BigDecimal baseServiceCredit;
    private BigDecimal seasonalBonusCredit;
    private BigDecimal serviceCreditGranted;

    private int flexibleHoursGranted;
    private boolean upgradeEligible;
    private String perkSummary;

    @Builder.Default
    private BigDecimal serviceChargeTotal = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal serviceCreditApplied = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal netServiceCharge = BigDecimal.ZERO;
}
