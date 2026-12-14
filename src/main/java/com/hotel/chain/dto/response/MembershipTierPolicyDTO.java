package com.hotel.chain.dto.response;

import com.hotel.chain.entity.enums.VipRank;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipTierPolicyDTO {
    private Long id;
    private Long branchId;
    private String branchName;
    private boolean overriddenByBranch;
    private VipRank vipRank;
    private String tierName;
    private BigDecimal minTotalSpent;
    private BigDecimal discountPercent;
    private BigDecimal pointsMultiplier;
    private int pointRedeemValueVnd;
    private int redeemMaxPercent;
    private BigDecimal serviceCreditAmount;
    private int flexibleHours;
    private boolean allowFreeUpgrade;
    private boolean blockDiscountOnSeasonal;
    private int seasonalBonusPoints;
    private BigDecimal seasonalBonusCredit;
    private String perkSummary;
    private boolean active;
}
