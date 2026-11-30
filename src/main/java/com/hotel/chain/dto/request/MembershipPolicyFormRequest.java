package com.hotel.chain.dto.request;

import com.hotel.chain.entity.enums.VipRank;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipPolicyFormRequest {

    @NotNull(message = "Thiếu hạng thành viên")
    private VipRank vipRank;

    private String tierName;

    @NotNull
    @DecimalMin(value = "0", message = "Ngưỡng chi tiêu không được âm")
    @Builder.Default
    private BigDecimal minTotalSpent = BigDecimal.ZERO;

    @NotNull
    @DecimalMin(value = "0", message = "Tỷ lệ giảm giá tối thiểu 0%")
    @Max(value = 60, message = "Tỷ lệ giảm giá tối đa 60%")
    @Builder.Default
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @NotNull
    @DecimalMin(value = "1.0", message = "Hệ số điểm tối thiểu là 1.0")
    @Builder.Default
    private BigDecimal pointsMultiplier = BigDecimal.ONE;

    @NotNull
    @Min(100)
    @Builder.Default
    private Integer pointRedeemValueVnd = 1000;

    @NotNull
    @Min(0)
    @Max(50)
    @Builder.Default
    private Integer redeemMaxPercent = 20;

    @NotNull
    @DecimalMin(value = "0")
    @Builder.Default
    private BigDecimal serviceCreditAmount = BigDecimal.ZERO;

    @NotNull
    @Min(0)
    @Max(8)
    @Builder.Default
    private Integer flexibleHours = 0;

    @Builder.Default
    private Boolean allowFreeUpgrade = false;

    @Builder.Default
    private Boolean blockDiscountOnSeasonal = true;

    @NotNull
    @Min(0)
    @Builder.Default
    private Integer seasonalBonusPoints = 0;

    @NotNull
    @DecimalMin(value = "0")
    @Builder.Default
    private BigDecimal seasonalBonusCredit = BigDecimal.ZERO;

    private String perkSummary;
}
