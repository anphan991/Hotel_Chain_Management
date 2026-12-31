package com.hotel.chain.repository;

import com.hotel.chain.entity.Invoice;
import com.hotel.chain.repository.projection.InvoiceComparisonProjection;
import com.hotel.chain.repository.projection.InvoiceRevenueProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByBookingId(Long bookingId);
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);
    boolean existsByInvoiceNumber(String invoiceNumber);

    /**
     * Doanh thu đã ghi nhận của chi nhánh trong khoảng thời gian.
     * Chỉ lấy hóa đơn PAID; thời điểm ghi nhận là lúc tất toán ({@code closedAt}),
     * fallback {@code issuedAt} cho các hóa đơn được thanh toán ngay khi tạo.
     */
    @Query("""
        SELECT COALESCE(i.closedAt, i.issuedAt) AS recognizedAt,
               i.roomCharge AS roomCharge,
               i.serviceCharge AS serviceCharge
        FROM Invoice i
        WHERE i.booking.branch.id = :branchId
          AND i.status = com.hotel.chain.entity.enums.InvoiceStatus.PAID
          AND COALESCE(i.closedAt, i.issuedAt) >= :from
          AND COALESCE(i.closedAt, i.issuedAt) < :to
        """)
    List<InvoiceRevenueProjection> findPaidRevenueByBranchAndPeriod(
        @Param("branchId") Long branchId,
        @Param("from") LocalDateTime from,
        @Param("to") LocalDateTime to
    );

    @Query("""
        SELECT i.roomCharge AS roomCharge,
               i.serviceCharge AS serviceCharge,
               i.discountAmount AS discountAmount,
               i.serviceCreditApplied AS serviceCreditApplied,
               i.totalAmount AS totalAmount
        FROM Invoice i
        WHERE i.booking.branch.id = :branchId
          AND i.status = com.hotel.chain.entity.enums.InvoiceStatus.PAID
          AND COALESCE(i.closedAt, i.issuedAt) >= :from
          AND COALESCE(i.closedAt, i.issuedAt) < :to
        """)
    List<InvoiceComparisonProjection> findPaidComparisonByBranchAndPeriod(
        @Param("branchId") Long branchId,
        @Param("from") LocalDateTime from,
        @Param("to") LocalDateTime to
    );

}
