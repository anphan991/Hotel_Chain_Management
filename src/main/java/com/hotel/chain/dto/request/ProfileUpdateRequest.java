package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * UC11 (REQ-012 / API 1.5) - Yêu cầu cập nhật thông tin hồ sơ cá nhân.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProfileUpdateRequest {

    @NotBlank(message = "{profile.validation.fullNameRequired}")
    @Size(max = 100, message = "{profile.validation.fullNameMax}")
    private String fullName;

    @NotBlank(message = "{profile.validation.phoneRequired}")
    @Pattern(regexp = "^[0-9+\\s-]{9,20}$", message = "{profile.validation.phoneInvalid}")
    private String phone;

    @Pattern(regexp = "^([A-Za-z0-9]{8,20})?$", message = "{profile.validation.identityCardInvalid}")
    private String identityCard;

    @Size(max = 255, message = "{profile.validation.addressMax}")
    private String address;

    @Size(max = 500, message = "{profile.validation.avatarUrlMax}")
    private String avatarUrl;

    public void setFullName(String fullName) {
        this.fullName = fullName != null ? fullName.trim() : null;
    }

    public void setPhone(String phone) {
        this.phone = phone != null ? phone.trim() : null;
    }

    public void setIdentityCard(String identityCard) {
        this.identityCard = identityCard != null ? identityCard.trim() : null;
    }

    public void setAddress(String address) {
        this.address = address != null ? address.trim() : null;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl != null ? avatarUrl.trim() : null;
    }
}
