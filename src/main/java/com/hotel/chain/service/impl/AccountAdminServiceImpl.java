package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.AccountFormRequest;
import com.hotel.chain.dto.response.AccountAdminRowDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.service.AccountAdminService;
import com.hotel.chain.service.EmailService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AccountAdminServiceImpl implements AccountAdminService {

    private static final int PASSWORD_RESET_TTL_HOURS = 24;

    private final AccountRepository accountRepository;
    private final HotelBranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public AccountAdminServiceImpl(
        AccountRepository accountRepository,
        HotelBranchRepository branchRepository,
        PasswordEncoder passwordEncoder,
        EmailService emailService
    ) {
        this.accountRepository = accountRepository;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AccountAdminRowDTO> searchAccounts(Role role, Long branchId, String keyword, Pageable pageable) {
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase() : null;

        List<AccountAdminRowDTO> filtered = accountRepository.findAll().stream()
            .filter(a -> role == null || a.getRole() == role)
            .filter(a -> branchId == null || (a.getBranch() != null && branchId.equals(a.getBranch().getId())))
            .filter(a -> normalizedKeyword == null || matchesKeyword(a, normalizedKeyword))
            .sorted((a, b) -> Long.compare(
                b.getId() != null ? b.getId() : 0L,
                a.getId() != null ? a.getId() : 0L))
            .map(this::toRow)
            .toList();

        int fromIndex = Math.min((int) pageable.getOffset(), filtered.size());
        int toIndex = Math.min(fromIndex + pageable.getPageSize(), filtered.size());
        return new PageImpl<>(filtered.subList(fromIndex, toIndex), pageable, filtered.size());
    }

    @Override
    @Transactional(readOnly = true)
    public AccountAdminRowDTO getAccountRow(Long accountId) {
        return toRow(findAccount(accountId));
    }

    @Override
    @Transactional
    public void createAccount(AccountFormRequest form) {
        if (!StringUtils.hasText(form.getUsername())) {
            throw new IllegalArgumentException("Vui lòng nhập tên đăng nhập cho tài khoản mới.");
        }
        if (!StringUtils.hasText(form.getTemporaryPassword())) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu tạm cấp cho tài khoản mới.");
        }
        String username = form.getUsername().trim();
        String email = form.getEmail().trim().toLowerCase();

        if (accountRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("username", "Tên đăng nhập đã được sử dụng");
        }
        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("email", "Địa chỉ email đã được đăng ký");
        }

        HotelBranch branch = resolveAssignableBranch(form.getRole(), form.getBranchId());
        String resetToken = UUID.randomUUID().toString();

        Account account = accountRepository.save(Account.builder()
            .username(username)
            .passwordHash(passwordEncoder.encode(form.getTemporaryPassword()))
            .fullName(form.getFullName().trim())
            .email(email)
            .phone(StringUtils.hasText(form.getPhone()) ? form.getPhone().trim() : null)
            .role(form.getRole())
            .branch(branch)
            .isActive(Boolean.TRUE.equals(form.getIsActive()))
            .passwordResetToken(resetToken)
            .passwordResetTokenExpiresAt(LocalDateTime.now().plusHours(PASSWORD_RESET_TTL_HOURS))
            .build());

        if (Boolean.TRUE.equals(account.getIsActive())) {
            emailService.sendPasswordChangeEmail(
                account.getEmail(), account.getFullName(), resetToken, PASSWORD_RESET_TTL_HOURS);
        }
    }

    @Override
    @Transactional
    public void updateAccount(Long accountId, AccountFormRequest form, Long actingAdminId) {
        Account account = findAccount(accountId);

        if (actingAdminId != null && actingAdminId.equals(accountId)
            && form.getRole() != Role.ROLE_ADMIN) {
            throw new IllegalStateException("Không thể tự hạ quyền quản trị của chính mình.");
        }

        String email = form.getEmail().trim().toLowerCase();
        if (!email.equalsIgnoreCase(account.getEmail()) && accountRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("email", "Địa chỉ email đã được đăng ký");
        }

        account.setFullName(form.getFullName().trim());
        account.setEmail(email);
        account.setPhone(StringUtils.hasText(form.getPhone()) ? form.getPhone().trim() : null);
        account.setRole(form.getRole());
        // Chi nhánh công tác chỉ được thay đổi với vai trò Quản lý chi nhánh;
        // các vai trò khác giữ nguyên chi nhánh hiện có (chỉ xem trên dashboard).
        if (form.getRole() == Role.ROLE_MANAGER) {
            account.setBranch(requireManagerBranch(form.getBranchId()));
        }
        account.setIsActive(Boolean.TRUE.equals(form.getIsActive()));
        accountRepository.save(account);
    }

    @Override
    @Transactional
    public void toggleActive(Long accountId, Long actingAdminId) {
        Account account = findAccount(accountId);
        boolean nextActive = !Boolean.TRUE.equals(account.getIsActive());
        if (!nextActive && actingAdminId != null && actingAdminId.equals(accountId)) {
            throw new IllegalStateException(
                "Bạn không thể tự khóa tài khoản của chính mình để đảm bảo an toàn vận hành.");
        }
        account.setIsActive(nextActive);
        accountRepository.save(account);
    }

    @Override
    @Transactional
    public void issueTemporaryPassword(Long accountId, String temporaryPassword) {
        Account account = findAccount(accountId);
        if (!StringUtils.hasText(temporaryPassword)) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu tạm cấp cho tài khoản.");
        }

        String resetToken = UUID.randomUUID().toString();
        account.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        account.setPasswordResetToken(resetToken);
        account.setPasswordResetTokenExpiresAt(LocalDateTime.now().plusHours(PASSWORD_RESET_TTL_HOURS));
        accountRepository.save(account);

        emailService.sendPasswordChangeEmail(
            account.getEmail(), account.getFullName(), resetToken, PASSWORD_RESET_TTL_HOURS);
    }

    private Account findAccount(Long accountId) {
        return accountRepository.findById(accountId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản #" + accountId));
    }

    /**
     * Khi tạo mới, chi nhánh công tác chỉ được gán cho vai trò Quản lý chi nhánh.
     */
    private HotelBranch resolveAssignableBranch(Role role, Long branchId) {
        if (role != Role.ROLE_MANAGER) {
            return null;
        }
        return requireManagerBranch(branchId);
    }

    private HotelBranch requireManagerBranch(Long branchId) {
        if (branchId == null) {
            throw new IllegalArgumentException(
                "Vai trò Quản lý chi nhánh bắt buộc phải chọn chi nhánh công tác.");
        }
        return branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi nhánh #" + branchId));
    }

    private boolean matchesKeyword(Account account, String keyword) {
        return contains(account.getUsername(), keyword)
            || contains(account.getFullName(), keyword)
            || contains(account.getEmail(), keyword);
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase().contains(keyword);
    }

    private AccountAdminRowDTO toRow(Account account) {
        boolean branchEditable = account.getRole() == Role.ROLE_MANAGER;
        return AccountAdminRowDTO.builder()
            .id(account.getId())
            .username(account.getUsername())
            .fullName(account.getFullName())
            .email(account.getEmail())
            .phone(account.getPhone())
            .role(account.getRole())
            .roleLabel(account.getRole().getDisplayName())
            .branchId(account.getBranch() != null ? account.getBranch().getId() : null)
            .branchName(account.getBranch() != null ? account.getBranch().getBranchName() : null)
            .branchEditable(branchEditable)
            .active(Boolean.TRUE.equals(account.getIsActive()))
            .passwordResetPending(account.getPasswordResetToken() != null)
            .createdAt(account.getCreatedAt())
            .build();
    }
}
