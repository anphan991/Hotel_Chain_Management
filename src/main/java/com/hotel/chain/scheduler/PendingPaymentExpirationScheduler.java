package com.hotel.chain.scheduler;

import com.hotel.chain.service.PaymentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tác vụ nền giải phóng phòng khóa cứng sau 15 phút ở Bước 2 nếu khách chưa hoàn tất thanh toán cọc.
 */
@Slf4j
@Component
public class PendingPaymentExpirationScheduler {

    private final PaymentService paymentService;

    public PendingPaymentExpirationScheduler(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Scheduled(initialDelay = 30000L, fixedDelay = 30000L)
    public void releaseExpiredPaymentLocks() {
        int released = paymentService.expireOverduePaymentLocks();
        if (released > 0) {
            log.info("Đã giải phóng {} đơn giữ thanh toán PayOS quá 15 phút chưa hoàn tất giao dịch.", released);
        }
    }
}
