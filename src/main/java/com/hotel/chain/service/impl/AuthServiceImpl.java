package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.RegisterRequest;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.service.AuthService;
import com.hotel.chain.service.EmailService;
import com.hotel.chain.service.I18nTextService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private static final long CONFIRMATION_TOKEN_TTL_HOURS = 24;

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public AuthServiceImpl(
        AccountRepository accountRepository,
        CustomerRepository customerRepository,
        PasswordEncoder passwordEncoder,
        EmailService emailService
    ) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public Account registerCustomer(RegisterRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();
        String fullName = request.getFullName().trim();
        String phone = request.getPhone().trim();

        boolean en = I18nTextService.isCurrentLocaleEn();
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException(en ? "Confirmation password does not match" : "Mật khẩu xác nhận không khớp");
        }
        if (accountRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("username", en ? "Username is already taken" : "Tên đăng nhập đã được sử dụng");
        }
        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("email", en ? "Email address is already registered" : "Địa chỉ email đã được đăng ký");
        }

        String confirmationToken = UUID.randomUUID().toString();

        Account account = accountRepository.save(Account.builder()
            .username(username)
            .passwordHash(passwordEncoder.encode(request.getPassword()))
            .fullName(fullName)
            .email(email)
            .phone(phone)
            .role(Role.ROLE_CUSTOMER)
            .isActive(false)
            .confirmationToken(confirmationToken)
            .confirmationTokenExpiresAt(LocalDateTime.now().plusHours(CONFIRMATION_TOKEN_TTL_HOURS))
            .build());

        customerRepository.save(Customer.builder()
            .account(account)
            .fullName(fullName)
            .phone(phone)
            .email(email)
            .vipRank(VipRank.STANDARD)
            .build());

        emailService.sendConfirmationEmail(account.getEmail(), account.getFullName(), confirmationToken);

        return account;
    }

    @Override
    @Transactional
    public Account confirmAccount(String token) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(en ? "Invalid confirmation link." : "Liên kết xác nhận không hợp lệ.");
        }

        Account account = accountRepository.findByConfirmationToken(token)
            .orElseThrow(() -> new IllegalArgumentException(en
                ? "Confirmation link is invalid or has already been used."
                : "Liên kết xác nhận không hợp lệ hoặc đã được sử dụng."));

        if (account.getConfirmationTokenExpiresAt() != null
            && account.getConfirmationTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(en
                ? "Confirmation link has expired. Please register again."
                : "Liên kết xác nhận đã hết hạn. Vui lòng đăng ký lại.");
        }

        account.setIsActive(true);
        account.setConfirmationToken(null);
        account.setConfirmationTokenExpiresAt(null);
        return accountRepository.save(account);
    }

    @Override
    @Transactional
    public void changePasswordByToken(String token, String temporaryPassword, String newPassword) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(en ? "Invalid password reset link." : "Liên kết đổi mật khẩu không hợp lệ.");
        }
        if (temporaryPassword == null || temporaryPassword.isBlank()) {
            throw new IllegalStateException(en
                ? "Please enter the temporary password issued by the administrator."
                : "Vui lòng nhập mật khẩu tạm do quản trị viên cấp.");
        }

        Account account = accountRepository.findByPasswordResetToken(token)
            .orElseThrow(() -> new IllegalArgumentException(en
                ? "Password reset link is invalid or has already been used."
                : "Liên kết đổi mật khẩu không hợp lệ hoặc đã được sử dụng."));

        if (account.getPasswordResetTokenExpiresAt() != null
            && account.getPasswordResetTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(en
                ? "Password reset link has expired. Please contact an administrator to reissue one."
                : "Liên kết đổi mật khẩu đã hết hạn. Vui lòng liên hệ quản trị viên để cấp lại.");
        }
        if (!passwordEncoder.matches(temporaryPassword, account.getPasswordHash())) {
            throw new IllegalStateException(en
                ? "Temporary password is incorrect. Please check the password issued by your administrator."
                : "Mật khẩu tạm không chính xác. Vui lòng kiểm tra lại mật khẩu quản trị viên đã cấp.");
        }
        if (newPassword == null || newPassword.equals(temporaryPassword)) {
            throw new IllegalStateException(en
                ? "New password must be different from the administrator-issued temporary password."
                : "Mật khẩu mới phải khác mật khẩu tạm do quản trị viên cấp.");
        }

        account.setPasswordHash(passwordEncoder.encode(newPassword));
        account.setPasswordResetToken(null);
        account.setPasswordResetTokenExpiresAt(null);
        accountRepository.save(account);
    }
}
