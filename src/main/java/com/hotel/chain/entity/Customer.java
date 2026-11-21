package com.hotel.chain.entity;

import com.hotel.chain.entity.base.BaseEntity;
import com.hotel.chain.entity.enums.VipRank;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", unique = true)
    private Account account;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "identity_card", unique = true, length = 25)
    private String identityCard;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "email", nullable = false, length = 100)
    private String email;

    @Column(name = "address", length = 255)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "vip_rank", length = 20)
    @Builder.Default
    private VipRank vipRank = VipRank.STANDARD;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    public double getDiscountPercent() {
        return vipRank != null ? vipRank.getDiscountPercent() : 0.0;
    }
}
