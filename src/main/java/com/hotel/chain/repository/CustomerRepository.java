package com.hotel.chain.repository;

import com.hotel.chain.entity.Customer;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Customer c WHERE c.id = :id")
    Optional<Customer> findByIdForUpdate(@Param("id") Long id);

    Optional<Customer> findByAccountId(Long accountId);
    Optional<Customer> findByEmailIgnoreCase(String email);
    Optional<Customer> findFirstByPhoneAndAccountIsNullOrderByIdDesc(String phone);
    Optional<Customer> findByIdentityCard(String identityCard);

    @Query("""
        SELECT c
        FROM Customer c
        JOIN FETCH c.account a
        WHERE LOWER(c.email) = LOWER(:email)
        ORDER BY c.id DESC
        """)
    List<Customer> findLinkedByEmailIgnoreCaseOrderByIdDesc(@Param("email") String email);
}
