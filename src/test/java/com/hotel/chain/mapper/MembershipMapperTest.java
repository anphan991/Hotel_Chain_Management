package com.hotel.chain.mapper;

import com.hotel.chain.dto.request.MembershipPolicyFormRequest;
import com.hotel.chain.dto.response.LoyaltySummaryDTO;
import com.hotel.chain.dto.response.MembershipTierPolicyDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.MembershipTierPolicy;
import com.hotel.chain.entity.enums.VipRank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MembershipMapperTest {

    private final MembershipMapper mapper = new MembershipMapper();

    @Test
    @DisplayName("toDto: override chi nhánh giữ minTotalSpent của chuỗi và gắn cờ overriddenByBranch")
    void toDtoBranchOverrideInheritsChainMinSpent() {
        HotelBranch branch = HotelBranch.builder().branchName("UTEHotel Đà Nẵng").build();
        branch.setId(2L);
        MembershipTierPolicy chainPolicy = MembershipTierPolicy.builder()
            .vipRank(VipRank.GOLD).tierName("Gold").minTotalSpent(new BigDecimal("15000000"))
            .discountPercent(new BigDecimal("10")).pointsMultiplier(new BigDecimal("1.5"))
            .isActive(true).build();
        chainPolicy.setId(1L);
        MembershipTierPolicy branchPolicy = MembershipTierPolicy.builder()
            .branch(branch).vipRank(VipRank.GOLD).tierName("Gold Đà Nẵng")
            .minTotalSpent(new BigDecimal("999")).discountPercent(new BigDecimal("12"))
            .pointsMultiplier(new BigDecimal("1.8")).allowFreeUpgrade(true).isActive(true).build();
        branchPolicy.setId(2L);

        MembershipTierPolicyDTO chainDto = mapper.toDto(chainPolicy, false, chainPolicy);
        assertThat(chainDto.getBranchName()).isEqualTo(MembershipMapper.CHAIN_SCOPE_LABEL);
        assertThat(chainDto.isOverriddenByBranch()).isFalse();

        MembershipTierPolicyDTO branchDto = mapper.toDto(branchPolicy, true, chainPolicy);
        assertThat(branchDto.getBranchId()).isEqualTo(2L);
        assertThat(branchDto.getBranchName()).isEqualTo("UTEHotel Đà Nẵng");
        assertThat(branchDto.isOverriddenByBranch()).isTrue();
        assertThat(branchDto.getMinTotalSpent()).isEqualByComparingTo("15000000");
        assertThat(branchDto.isAllowFreeUpgrade()).isTrue();
    }

    @Test
    @DisplayName("buildDefaultFallbackPolicy: trả về cấu hình mặc định cho từng VipRank và null")
    void buildDefaultFallbackPolicyAllRanks() {
        assertThat(mapper.buildDefaultFallbackPolicy(null).getVipRank()).isEqualTo(VipRank.STANDARD);
        assertThat(mapper.buildDefaultFallbackPolicy(VipRank.STANDARD).getRedeemMaxPercent()).isZero();
        assertThat(mapper.buildDefaultFallbackPolicy(VipRank.SILVER).getDiscountPercent()).isEqualByComparingTo("5.00");
        assertThat(mapper.buildDefaultFallbackPolicy(VipRank.GOLD).isAllowFreeUpgrade()).isTrue();
        assertThat(mapper.buildDefaultFallbackPolicy(VipRank.PLATINUM).getFlexibleHours()).isEqualTo(4);
    }

    @Test
    @DisplayName("toNewPolicy & applyFormToEntity: giá trị mặc định và giữ minTotalSpent khi updateMinSpent=false")
    void applyFormToEntityRespectsDefaultsAndUpdateMinSpent() {
        HotelBranch branch = HotelBranch.builder().branchName("Sài Gòn").build();
        branch.setId(3L);
        MembershipTierPolicy policy = mapper.toNewPolicy(branch, VipRank.SILVER);
        assertThat(policy.getPolicyScopeKey()).isEqualTo("BRANCH:3:SILVER");

        policy.setMinTotalSpent(new BigDecimal("5000000"));
        MembershipPolicyFormRequest form = MembershipPolicyFormRequest.builder()
            .tierName("   ")
            .minTotalSpent(new BigDecimal("1000000"))
            .perkSummary("  Ưu đãi bạc  ")
            .build();

        mapper.applyFormToEntity(policy, form, VipRank.SILVER, false);
        assertThat(policy.getTierName()).isEqualTo(VipRank.SILVER.getDisplayName());
        assertThat(policy.getMinTotalSpent()).isEqualByComparingTo("5000000");
        assertThat(policy.getPointRedeemValueVnd()).isEqualTo(1000);
        assertThat(policy.getRedeemMaxPercent()).isEqualTo(20);
        assertThat(policy.getPerkSummary()).isEqualTo("Ưu đãi bạc");
        assertThat(policy.getIsActive()).isTrue();

        mapper.applyFormToEntity(policy, form, VipRank.SILVER, true);
        assertThat(policy.getMinTotalSpent()).isEqualByComparingTo("1000000");
    }

    @Test
    @DisplayName("toLoyaltySummaryDto: tính tiến độ lên hạng, hạng cao nhất và fallback khi chưa có Customer")
    void toLoyaltySummaryDtoComputesProgressAndFallbacks() {
        List<MembershipTierPolicyDTO> policies = List.of(
            mapper.buildDefaultFallbackPolicy(VipRank.STANDARD),
            mapper.buildDefaultFallbackPolicy(VipRank.SILVER),
            mapper.buildDefaultFallbackPolicy(VipRank.GOLD),
            mapper.buildDefaultFallbackPolicy(VipRank.PLATINUM)
        );
        Account acc = Account.builder()
            .username("cust1").fullName("Nguyễn Văn A").email("a@ute.vn").phone("0901").avatarUrl("/avt.png").build();

        LoyaltySummaryDTO noCustomer = mapper.toLoyaltySummaryDto(acc, null, policies, null, null);
        assertThat(noCustomer.getCurrentRank()).isEqualTo(VipRank.STANDARD);
        assertThat(noCustomer.getFullName()).isEqualTo("Nguyễn Văn A");
        assertThat(noCustomer.getNextRank()).isEqualTo(VipRank.SILVER);
        assertThat(noCustomer.getAmountToNextTier()).isEqualByComparingTo("5000000");
        assertThat(noCustomer.getProgressPercent()).isZero();

        Customer silver = Customer.builder()
            .fullName("Khách Bạc").email("b@ute.vn").phone("0902")
            .vipRank(VipRank.SILVER).totalSpent(new BigDecimal("7500000")).loyaltyPoints(200).build();
        LoyaltySummaryDTO midTier = mapper.toLoyaltySummaryDto(acc, silver, policies, List.of(), List.of());
        assertThat(midTier.getNextRank()).isEqualTo(VipRank.GOLD);
        assertThat(midTier.getAmountToNextTier()).isEqualByComparingTo("7500000");
        assertThat(midTier.getProgressPercent()).isEqualTo(50);

        Customer platinum = Customer.builder()
            .fullName("Khách Bạch Kim").vipRank(VipRank.PLATINUM).totalSpent(new BigDecimal("40000000")).build();
        LoyaltySummaryDTO maxTier = mapper.toLoyaltySummaryDto(acc, platinum, policies, List.of(), List.of());
        assertThat(maxTier.getNextRank()).isNull();
        assertThat(maxTier.getAmountToNextTier()).isEqualByComparingTo("0");
        assertThat(maxTier.getProgressPercent()).isEqualTo(100);
    }
}
