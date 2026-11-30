package com.hotel.chain.repository;

import com.hotel.chain.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByInvoiceIdOrderByPaymentTimeDesc(Long invoiceId);
    Optional<Payment> findTopByInvoiceIdOrderByPaymentTimeDesc(Long invoiceId);
    Optional<Payment> findByTransactionCode(String transactionCode);
    List<Payment> findByTransactionCodeOrderByIdAsc(String transactionCode);
}
