package com.hotel.chain.entity;

import com.hotel.chain.entity.base.BaseEntity;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.VipRank;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking extends BaseEntity {

    @Column(name = "booking_code", nullable = false, unique = true, length = 30)
    private String bookingCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id", nullable = false)
    private HotelBranch branch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_staff_id")
    private Account createdByStaff;

    @Column(name = "booking_channel", length = 30)
    @Builder.Default
    private String bookingChannel = "WEBSITE";

    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;

    @Column(name = "check_out_date", nullable = false)
    private LocalDate checkOutDate;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "deposit_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal depositAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "applied_vip_rank", length = 20)
    private VipRank appliedVipRank;

    @Column(name = "tier_discount_percent", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal tierDiscountPercent = BigDecimal.ZERO;

    @Column(name = "tier_discount_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal tierDiscountAmount = BigDecimal.ZERO;

    @Column(name = "points_used")
    @Builder.Default
    private Integer pointsUsed = 0;

    @Column(name = "points_discount_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal pointsDiscountAmount = BigDecimal.ZERO;

    @Column(name = "seasonal_discount_blocked")
    @Builder.Default
    private Boolean seasonalDiscountBlocked = false;

    @Column(name = "seasonal_bonus_points")
    @Builder.Default
    private Integer seasonalBonusPoints = 0;

    @Column(name = "service_credit_granted", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal serviceCreditGranted = BigDecimal.ZERO;

    @Column(name = "flexible_hours_granted")
    @Builder.Default
    private Integer flexibleHoursGranted = 0;

    @Column(name = "upgrade_eligible")
    @Builder.Default
    private Boolean upgradeEligible = false;

    @Column(name = "requested_perks", length = 500)
    private String requestedPerks;

    @Column(name = "points_reserved")
    @Builder.Default
    private Boolean pointsReserved = false;

    @Column(name = "loyalty_rewarded")
    @Builder.Default
    private Boolean loyaltyRewarded = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "payment_locked")
    @Builder.Default
    private Boolean paymentLocked = false;

    @Column(name = "hold_expires_at")
    private LocalDateTime holdExpiresAt;

    @Column(name = "payos_order_code")
    private Long payosOrderCode;

    @Column(name = "payos_payment_link_id", length = 120)
    private String payosPaymentLinkId;

    @Column(name = "payos_checkout_url", length = 500)
    private String payosCheckoutUrl;

    @Column(name = "payos_qr_code", columnDefinition = "TEXT")
    private String payosQrCode;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BookingDetail> bookingDetails = new ArrayList<>();
}
