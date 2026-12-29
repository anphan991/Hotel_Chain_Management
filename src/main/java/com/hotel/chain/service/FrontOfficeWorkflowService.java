package com.hotel.chain.service;

import com.hotel.chain.entity.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Check-in, in-stay services, check-out, and invoice views for one branch. */
public interface FrontOfficeWorkflowService {
    record RoomChoice(Long id, String number, Integer floor) { }
    record CheckInLine(Long detailId, String roomType, String assignedRoom,
                       Long assignedRoomId, List<RoomChoice> choices) { }
    record CheckInView(Long bookingId, String bookingCode, String customerName,
                       String customerPhone, String identityCard, LocalDate checkInDate,
                       LocalDate checkOutDate, BigDecimal deposit, List<CheckInLine> lines) { }
    record OccupiedRoom(Long detailId, Long bookingId, String bookingCode,
                        String roomNumber, String customerName) { }
    record ServiceChoice(Long id, String name, String unit, BigDecimal price) { }
    record UsageLine(String roomNumber, String serviceName, String unit,
                     Integer quantity, BigDecimal unitPrice, BigDecimal total,
                     LocalDateTime usedAt) { }
    record ServiceRecordView(List<OccupiedRoom> occupiedRooms, Long selectedDetailId,
                             List<ServiceChoice> services, List<UsageLine> usages) { }
    record ChargeLine(Long detailId, String roomNumber, String roomType, long nights,
                      BigDecimal rate, BigDecimal total) { }
    record SettlementView(Long bookingId, String bookingCode, String customerName,
                          String customerPhone, String identityCard, String branchName,
                          String branchAddress, LocalDate checkInDate, LocalDate checkOutDate,
                          List<ChargeLine> rooms, List<UsageLine> usages,
                          BigDecimal roomCharge, BigDecimal serviceCharge,
                          BigDecimal roomDiscount, BigDecimal serviceCredit,
                          BigDecimal total, BigDecimal deposit, BigDecimal due) {
        public BigDecimal refundAmount() {
            if (deposit == null || total == null) {
                return BigDecimal.ZERO;
            }
            return deposit.subtract(total).max(BigDecimal.ZERO);
        }
    }
    record PrintView(SettlementView settlement, String invoiceNumber,
                     LocalDateTime closedAt, BigDecimal vatPercent,
                     BigDecimal netBeforeVat, BigDecimal vatAmount,
                     String paymentMethod) { }

    CheckInView checkInView(Long branchId, Long bookingId);

    void checkIn(Long branchId, Long bookingId, Long staffId, String identityCard,
                 Map<Long, Long> roomAssignments);

    ServiceRecordView serviceRecordView(Long branchId, Long selectedDetailId);

    String recordService(Long branchId, Long detailId, Long staffId, Long serviceId, Integer quantity);

    SettlementView checkOutView(Long branchId, Long bookingId);

    void checkOut(Long branchId, Long bookingId, Long staffId, PaymentMethod method);

    PrintView printView(Long branchId, Long bookingId);
}
