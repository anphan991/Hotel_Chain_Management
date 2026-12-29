package com.hotel.chain.entity;

import com.hotel.chain.entity.base.BaseEntity;
import com.hotel.chain.entity.enums.Role;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account extends BaseEntity {

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "phone", length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private HotelBranch branch;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "confirmation_token", length = 64)
    private String confirmationToken;

    @Column(name = "confirmation_token_expires_at")
    private LocalDateTime confirmationTokenExpiresAt;

    @Column(name = "password_reset_token", length = 64)
    private String passwordResetToken;

    @Column(name = "password_reset_token_expires_at")
    private LocalDateTime passwordResetTokenExpiresAt;

    @Column(name = "password_reset_attempts")
    @Builder.Default
    private Integer passwordResetAttempts = 0;

    @Column(name = "token_version")
    @Builder.Default
    private Integer tokenVersion = 0;

    public int getSafePasswordResetAttempts() {
        return passwordResetAttempts != null ? passwordResetAttempts : 0;
    }

    public int getSafeTokenVersion() {
        return tokenVersion != null ? tokenVersion : 0;
    }

    public void bumpTokenVersion() {
        this.tokenVersion = getSafeTokenVersion() + 1;
    }
}
