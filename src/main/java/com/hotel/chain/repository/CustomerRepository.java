package com.hotel.chain.repository;

import com.hotel.chain.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByAccountId(Long accountId);
    Optional<Customer> findByEmailIgnoreCase(String email);
    Optional<Customer> findByPhone(String phone);
    Optional<Customer> findFirstByPhoneAndAccountIsNullOrderByIdDesc(String phone);
    Optional<Customer> findByIdentityCard(String identityCard);
}
