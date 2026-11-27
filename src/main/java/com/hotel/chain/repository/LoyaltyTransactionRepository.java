package com.hotel.chain.repository;

import com.hotel.chain.entity.LoyaltyTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LoyaltyTransactionRepository extends JpaRepository<LoyaltyTransaction, Long> {

    List<LoyaltyTransaction> findTop30ByCustomerIdOrderByCreatedAtDescIdDesc(Long customerId);
}
