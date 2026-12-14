package com.hotel.chain.dto.response;

import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.LoyaltyTransaction;
import com.hotel.chain.entity.enums.VipRank;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoyaltySummaryDTO {
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private String identityCard;
    private String address;
    private String avatarUrl;
    private VipRank currentRank;
    private String currentRankName;
    private BigDecimal totalSpent;
    private int loyaltyPoints;

    private VipRank nextRank;
    private String nextRankName;
    private BigDecimal nextTierThreshold;
    private BigDecimal amountToNextTier;
    private int progressPercent;

    private List<MembershipTierPolicyDTO> chainPolicies;
    private List<LoyaltyTransaction> transactions;
    private List<Booking> recentBookings;
}
