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
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    private static final long CONFIRMATION_TOKEN_TTL_HOURS = 24;
    private static final long RESET_OTP_TTL_MINUTES = 15;
    private static final int MAX_RESET_OTP_ATTEMPTS = 5;
    private static final String OTP_TOKEN_PREFIX = "OTP:";
    private static final SecureRandom OTP_RANDOM = new SecureRandom();
    private static final Pattern PASSWORD_STRENGTH = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{6,100}$");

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
        account.setPasswordResetAttempts(0);
        account.bumpTokenVersion();
        accountRepository.save(account);
    }

    @Override
    @Transactional
    public void requestPasswordReset(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Optional<Account> accountOpt = resolveActiveAccountByEmail(normalizedEmail);
        if (accountOpt.isEmpty()) {
            log.warn("UC04 - Bỏ qua gửi OTP khôi phục mật khẩu vì không tìm thấy tài khoản hoạt động khớp email '{}'",
                normalizedEmail);
            return;
        }
        Account account = accountOpt.get();

        String otp = String.format("%06d", 100_000 + OTP_RANDOM.nextInt(900_000));
        account.setPasswordResetToken(OTP_TOKEN_PREFIX + otp);
        account.setPasswordResetTokenExpiresAt(LocalDateTime.now().plusMinutes(RESET_OTP_TTL_MINUTES));
        account.setPasswordResetAttempts(0);
        accountRepository.save(account);

        String targetEmail = normalizedEmail.contains("@") ? normalizedEmail : account.getEmail();
        log.info("UC04 - Đã tạo OTP khôi phục mật khẩu cho tài khoản '{}' và gửi tới email '{}'",
            account.getUsername(), targetEmail);
        emailService.sendPasswordResetEmail(
            targetEmail, account.getFullName(), otp, RESET_OTP_TTL_MINUTES
        );
    }

    @Override
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void resetPasswordWithOtp(String email, String otp, String newPassword, String confirmNewPassword) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        if (email == null || email.isBlank() || otp == null || otp.isBlank()) {
            throw new IllegalArgumentException(en
                ? "Please enter your registered email and 6-digit verification code."
                : "Vui lòng nhập đầy đủ email và mã OTP 6 chữ số.");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String expectedToken = OTP_TOKEN_PREFIX + otp.trim();

        Account candidate = resolveActiveAccountByEmail(normalizedEmail).orElse(null);
        if (candidate == null || candidate.getPasswordResetToken() == null) {
            throw new IllegalArgumentException(en
                ? "Invalid verification code or email."
                : "Mã xác thực OTP hoặc email không chính xác.");
        }

        if (candidate.getPasswordResetTokenExpiresAt() == null
            || candidate.getPasswordResetTokenExpiresAt().isBefore(LocalDateTime.now())) {
            candidate.setPasswordResetToken(null);
            candidate.setPasswordResetTokenExpiresAt(null);
            candidate.setPasswordResetAttempts(0);
            accountRepository.save(candidate);
            throw new IllegalArgumentException(en
                ? "Verification code has expired (15-minute limit). Please request a new code."
                : "Mã xác thực OTP đã hết hạn (quá 15 phút). Vui lòng yêu cầu gửi lại mã mới.");
        }

        boolean matchesOtp = MessageDigest.isEqual(
            candidate.getPasswordResetToken().getBytes(StandardCharsets.UTF_8),
            expectedToken.getBytes(StandardCharsets.UTF_8)
        );
        if (!matchesOtp) {
            int nextAttempts = candidate.getSafePasswordResetAttempts() + 1;
            if (nextAttempts >= MAX_RESET_OTP_ATTEMPTS) {
                candidate.setPasswordResetToken(null);
                candidate.setPasswordResetTokenExpiresAt(null);
                candidate.setPasswordResetAttempts(0);
                accountRepository.save(candidate);
                throw new IllegalArgumentException(en
                    ? "Too many incorrect OTP attempts. Please request a new verification code."
                    : "Bạn đã nhập sai mã OTP quá 5 lần. Vui lòng yêu cầu gửi lại mã mới.");
            }
            candidate.setPasswordResetAttempts(nextAttempts);
            accountRepository.save(candidate);
            throw new IllegalArgumentException(en
                ? "Invalid verification code or email."
                : "Mã xác thực OTP hoặc email không chính xác.");
        }

        if (newPassword == null || !PASSWORD_STRENGTH.matcher(newPassword).matches()) {
            throw new IllegalArgumentException(en
                ? "New password must be 6-100 characters and include both letters and numbers."
                : "Mật khẩu mới phải từ 6 đến 100 ký tự, bao gồm cả chữ và số.");
        }
        if (!newPassword.equals(confirmNewPassword)) {
            throw new IllegalArgumentException(en
                ? "Confirmation password does not match."
                : "Mật khẩu xác nhận không khớp.");
        }

        candidate.setPasswordHash(passwordEncoder.encode(newPassword));
        candidate.setPasswordResetToken(null);
        candidate.setPasswordResetTokenExpiresAt(null);
        candidate.setPasswordResetAttempts(0);
        candidate.bumpTokenVersion();
        accountRepository.save(candidate);
    }

    private Optional<Account> resolveActiveAccountByEmail(String normalizedEmail) {
        Optional<Account> byAccount = accountRepository.findByEmailIgnoreCase(normalizedEmail)
            .filter(acc -> Boolean.TRUE.equals(acc.getIsActive()));
        if (byAccount.isPresent()) {
            return byAccount;
        }
        return customerRepository.findLinkedByEmailIgnoreCaseOrderByIdDesc(normalizedEmail).stream()
            .map(Customer::getAccount)
            .filter(acc -> acc != null && Boolean.TRUE.equals(acc.getIsActive()))
            .findFirst();
    }
}
