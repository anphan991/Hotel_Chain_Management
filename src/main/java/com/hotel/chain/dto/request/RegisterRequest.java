package com.hotel.chain.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterRequest {

    @NotBlank(message = "{auth.validation.fullNameRequired}")
    @Size(max = 100, message = "{auth.validation.fullNameMax}")
    private String fullName;

    @NotBlank(message = "{auth.validation.usernameRequired}")
    @Size(min = 3, max = 50, message = "{auth.validation.usernameSize}")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "{auth.validation.usernamePattern}")
    private String username;

    @NotBlank(message = "{auth.validation.emailRequired}")
    @Email(message = "{auth.validation.emailInvalid}")
    private String email;

    @NotBlank(message = "{auth.validation.phoneRequired}")
    @Pattern(regexp = "^[0-9+\\s-]{9,20}$", message = "{auth.validation.phoneInvalid}")
    private String phone;

    @NotBlank(message = "{auth.validation.passwordRequired}")
    @Size(min = 6, max = 100, message = "{auth.validation.passwordSize}")
    private String password;

    @NotBlank(message = "{auth.validation.confirmPasswordRequired}")
    private String confirmPassword;
}
