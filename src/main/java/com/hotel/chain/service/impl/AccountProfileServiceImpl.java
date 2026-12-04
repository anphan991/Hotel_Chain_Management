package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.ChangePasswordRequest;
import com.hotel.chain.dto.request.ProfileUpdateRequest;
import com.hotel.chain.dto.response.ImageUploadResultDTO;
import com.hotel.chain.dto.response.UserProfileDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.AccountProfileService;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.storage.CloudinaryStorageService;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class AccountProfileServiceImpl implements AccountProfileService {

    private static final Pattern PASSWORD_STRENGTH = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{6,100}$");

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final CloudinaryStorageService cloudinaryStorageService;

    public AccountProfileServiceImpl(
        AccountRepository accountRepository,
        CustomerRepository customerRepository,
        PasswordEncoder passwordEncoder,
        CloudinaryStorageService cloudinaryStorageService
    ) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.cloudinaryStorageService = cloudinaryStorageService;
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileDTO getProfile(Long accountId) {
        Account account = loadAccount(accountId);
        Customer customer = customerRepository.findByAccountId(accountId).orElse(null);
        return buildProfileDto(account, customer);
    }

    @Override
    @Transactional
    public UserProfileDTO updateProfile(Long accountId, ProfileUpdateRequest request) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        Account account = loadAccount(accountId);

        String fullName = trimToNull(request.getFullName());
        String phone = trimToNull(request.getPhone());
        if (!StringUtils.hasText(fullName) || !StringUtils.hasText(phone)) {
            throw new IllegalArgumentException(en
                ? "Full name and phone number are required."
                : "Vui lòng nhập đầy đủ họ tên và số điện thoại.");
        }

        String rawIdCard = trimToNull(request.getIdentityCard());
        String normalizedIdCard = rawIdCard != null ? rawIdCard.toUpperCase(Locale.ROOT) : null;
        String address = trimToNull(request.getAddress());
        String avatarUrl = trimToNull(request.getAvatarUrl());

        if (avatarUrl != null && !isSafeAvatarUrl(avatarUrl)) {
            throw new IllegalArgumentException(en
                ? "Avatar URL must use http(s) or a valid uploaded path."
                : "Đường dẫn ảnh đại diện không hợp lệ.");
        }

        account.setFullName(fullName);
        account.setPhone(phone);
        if (avatarUrl != null) {
            account.setAvatarUrl(avatarUrl);
        }
        Account savedAccount = accountRepository.save(account);

        Customer customer = resolveCustomerForProfileUpdate(savedAccount);
        if (customer != null) {
            if (normalizedIdCard != null) {
                Optional<Customer> duplicate = customerRepository.findByIdentityCard(normalizedIdCard);
                if (duplicate.isPresent() && !duplicate.get().getId().equals(customer.getId())) {
                    throw new DuplicateResourceException("identityCard", en
                        ? "This National ID / Passport is already linked to another customer profile."
                        : "Số CCCD hoặc Hộ chiếu này đã gắn với một hồ sơ khách hàng khác.");
                }
            }
            customer.setFullName(fullName);
            customer.setPhone(phone);
            customer.setIdentityCard(normalizedIdCard);
            customer.setAddress(address);
            if (!StringUtils.hasText(customer.getEmail())) {
                customer.setEmail(savedAccount.getEmail());
            }
            customer = customerRepository.save(customer);
        }

        refreshSecurityPrincipal(savedAccount);
        return buildProfileDto(savedAccount, customer);
    }

    @Override
    @Transactional
    public UserProfileDTO uploadAvatar(Long accountId, MultipartFile avatarFile) {
        Account account = loadAccount(accountId);
        ImageUploadResultDTO uploaded = cloudinaryStorageService.uploadImage(avatarFile, "avatars");
        account.setAvatarUrl(uploaded.getImageUrl());
        Account savedAccount = accountRepository.save(account);

        refreshSecurityPrincipal(savedAccount);
        Customer customer = customerRepository.findByAccountId(accountId).orElse(null);
        return buildProfileDto(savedAccount, customer);
    }

    @Override
    @Transactional
    public void changePassword(Long accountId, ChangePasswordRequest request) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        Account account = loadAccount(accountId);

        if (request == null || !StringUtils.hasText(request.getCurrentPassword())) {
            throw new IllegalArgumentException(en
                ? "Please enter your current password."
                : "Vui lòng nhập mật khẩu hiện tại.");
        }
        if (!passwordEncoder.matches(request.getCurrentPassword(), account.getPasswordHash())) {
            throw new IllegalArgumentException(en
                ? "Current password is incorrect."
                : "Mật khẩu hiện tại không đúng.");
        }
        String newPassword = request.getNewPassword();
        if (!StringUtils.hasText(newPassword) || !PASSWORD_STRENGTH.matcher(newPassword).matches()) {
            throw new IllegalArgumentException(en
                ? "New password must be 6-100 characters and contain both letters and numbers."
                : "Mật khẩu mới phải từ 6 đến 100 ký tự, bao gồm cả chữ và số.");
        }
        if (passwordEncoder.matches(newPassword, account.getPasswordHash())) {
            throw new IllegalArgumentException(en
                ? "New password must be different from your current password."
                : "Mật khẩu mới phải khác mật khẩu hiện tại.");
        }
        if (!newPassword.equals(request.getConfirmNewPassword())) {
            throw new IllegalArgumentException(en
                ? "Confirmation password does not match."
                : "Mật khẩu xác nhận không khớp.");
        }

        account.setPasswordHash(passwordEncoder.encode(newPassword));
        Account savedAccount = accountRepository.save(account);
        refreshSecurityPrincipal(savedAccount);
    }

    private Account loadAccount(Long accountId) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        return accountRepository.findById(accountId)
            .orElseThrow(() -> new ResourceNotFoundException(en
                ? "Account not found."
                : "Không tìm thấy tài khoản."));
    }

    private Customer resolveCustomerForProfileUpdate(Account account) {
        Optional<Customer> existing = customerRepository.findByAccountId(account.getId());
        if (existing.isPresent()) {
            return existing.get();
        }
        if (account.getRole() == Role.ROLE_CUSTOMER) {
            return Customer.builder()
                .account(account)
                .fullName(account.getFullName())
                .phone(account.getPhone() != null ? account.getPhone() : "")
                .email(account.getEmail())
                .vipRank(VipRank.STANDARD)
                .build();
        }
        return null;
    }

    private UserProfileDTO buildProfileDto(Account account, Customer customer) {
        boolean en = I18nTextService.isCurrentLocaleEn();
        Long branchId = account.getBranch() != null ? account.getBranch().getId() : null;
        String branchName = account.getBranch() != null
            ? I18nTextService.localizeBranchName(account.getBranch().getBranchName(), en)
            : null;
        VipRank rank = customer != null && customer.getVipRank() != null ? customer.getVipRank() : null;

        return UserProfileDTO.builder()
            .id(account.getId())
            .username(account.getUsername())
            .fullName(customer != null && StringUtils.hasText(customer.getFullName()) ? customer.getFullName() : account.getFullName())
            .email(account.getEmail())
            .phone(customer != null && StringUtils.hasText(customer.getPhone()) ? customer.getPhone() : account.getPhone())
            .role(account.getRole())
            .branchId(branchId)
            .branchName(branchName)
            .avatarUrl(account.getAvatarUrl())
            .identityCard(customer != null ? customer.getIdentityCard() : null)
            .address(customer != null ? customer.getAddress() : null)
            .vipRank(rank)
            .vipRankName(rank != null ? rank.getDisplayName() : null)
            .build();
    }

    private void refreshSecurityPrincipal(Account savedAccount) {
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        if (current != null && current.getPrincipal() instanceof CustomUserDetails details
            && details.getAccountId().equals(savedAccount.getId())) {
            CustomUserDetails updatedDetails = new CustomUserDetails(savedAccount);
            UsernamePasswordAuthenticationToken refreshed = new UsernamePasswordAuthenticationToken(
                updatedDetails, current.getCredentials(), updatedDetails.getAuthorities()
            );
            refreshed.setDetails(current.getDetails());
            SecurityContextHolder.getContext().setAuthentication(refreshed);
        }
    }

    private boolean isSafeAvatarUrl(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.startsWith("https://")
            || lower.startsWith("http://")
            || lower.startsWith("/uploads/");
    }

    private String trimToNull(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
