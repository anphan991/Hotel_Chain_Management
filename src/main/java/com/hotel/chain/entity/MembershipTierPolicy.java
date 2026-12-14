package com.hotel.chain.entity;

import com.hotel.chain.entity.base.BaseEntity;
import com.hotel.chain.entity.enums.VipRank;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Chính sách phân tầng hạng thành viên (Tiered Pricing & Loyalty Perks).
 * branch = null biểu thị cấu hình mặc định toàn chuỗi; branch != null là bản ghi đè riêng của chi nhánh.
 */
@Entity
@Table(name = "membership_tier_policies")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipTierPolicy extends BaseEntity {

    @Column(name = "policy_scope_key", nullable = false, unique = true, length = 80)
    private String policyScopeKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private HotelBranch branch;

    @Enumerated(EnumType.STRING)
    @Column(name = "vip_rank", nullable = false, length = 20)
    private VipRank vipRank;

    @Column(name = "tier_name", nullable = false, length = 60)
    private String tierName;

    @Column(name = "min_total_spent", nullable = false, precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal minTotalSpent = BigDecimal.ZERO;

    @Column(name = "discount_percent", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @Column(name = "points_multiplier", nullable = false, precision = 4, scale = 2)
    @Builder.Default
    private BigDecimal pointsMultiplier = BigDecimal.ONE;

    @Column(name = "point_redeem_value_vnd", nullable = false)
    @Builder.Default
    private Integer pointRedeemValueVnd = 1000;

    @Column(name = "redeem_max_percent", nullable = false)
    @Builder.Default
    private Integer redeemMaxPercent = 20;

    @Column(name = "service_credit_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal serviceCreditAmount = BigDecimal.ZERO;

    @Column(name = "flexible_hours", nullable = false)
    @Builder.Default
    private Integer flexibleHours = 0;

    @Column(name = "allow_free_upgrade", nullable = false)
    @Builder.Default
    private Boolean allowFreeUpgrade = false;

    @Column(name = "block_discount_on_seasonal", nullable = false)
    @Builder.Default
    private Boolean blockDiscountOnSeasonal = true;

    @Column(name = "seasonal_bonus_points", nullable = false)
    @Builder.Default
    private Integer seasonalBonusPoints = 0;

    @Column(name = "seasonal_bonus_credit", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal seasonalBonusCredit = BigDecimal.ZERO;

    @Column(name = "perk_summary", length = 500)
    private String perkSummary;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    public static String buildScopeKey(Long branchId, VipRank rank) {
        if (branchId == null) {
            return "CHAIN:" + rank.name();
        }
        return "BRANCH:" + branchId + ":" + rank.name();
    }
}
