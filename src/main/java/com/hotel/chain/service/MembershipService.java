package com.hotel.chain.service;

import com.hotel.chain.dto.request.MembershipPolicyFormRequest;
import com.hotel.chain.dto.response.BookingPricingQuoteDTO;
import com.hotel.chain.dto.response.LoyaltySummaryDTO;
import com.hotel.chain.dto.response.MembershipTierPolicyDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.enums.VipRank;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Trung tâm nghiệp vụ phân tầng hạng thành viên (Tiered Pricing), tích/đổi điểm và đặc quyền theo chuỗi hoặc chi nhánh.
 */
public interface MembershipService {

    MembershipTierPolicyDTO resolveEffectivePolicy(Long branchId, VipRank rank);

    List<MembershipTierPolicyDTO> getChainPolicies();

    List<MembershipTierPolicyDTO> getEffectivePoliciesForBranch(Long branchId);

    void saveChainPolicy(MembershipPolicyFormRequest form);

    void saveBranchOverride(Long branchId, MembershipPolicyFormRequest form);

    void resetBranchOverride(Long branchId, VipRank rank);

    BookingPricingQuoteDTO calculateQuote(
        Long roomTypeId,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        int quantity,
        int numGuests,
        Integer requestedPointsToRedeem,
        Long authenticatedAccountId
    );

    void reserveRedeemedPoints(Customer customer, Booking booking, int pointsToUse, BigDecimal discountAmount);

    void refundReservedPoints(Booking booking, String reason);

    /**
     * Khấu trừ credit dịch vụ trên hóa đơn, cộng dồn chi tiêu tích lũy, cộng điểm thưởng và tự động nâng hạng VIP.
     */
    VipRank awardLoyaltyAndUpgradeTier(Booking booking, BigDecimal qualifyingAmountVnd);

    LoyaltySummaryDTO getCustomerLoyaltySummary(Long accountId);

    BigDecimal calculateEffectiveNightlyRate(BigDecimal grossNightly, BigDecimal discountPercent);
}
