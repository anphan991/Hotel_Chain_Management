package com.hotel.chain.repository;

import com.hotel.chain.entity.MembershipTierPolicy;
import com.hotel.chain.entity.enums.VipRank;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MembershipTierPolicyRepository extends JpaRepository<MembershipTierPolicy, Long> {

    List<MembershipTierPolicy> findByBranchIsNullOrderByMinTotalSpentAsc();

    List<MembershipTierPolicy> findByBranchIdOrderByMinTotalSpentAsc(Long branchId);

    Optional<MembershipTierPolicy> findByBranchIsNullAndVipRank(VipRank vipRank);

    Optional<MembershipTierPolicy> findByBranchIdAndVipRank(Long branchId, VipRank vipRank);

    Optional<MembershipTierPolicy> findByPolicyScopeKey(String policyScopeKey);
}
