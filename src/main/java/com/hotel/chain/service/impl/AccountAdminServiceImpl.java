package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.AccountFormRequest;
import com.hotel.chain.dto.response.AccountAdminRowDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.mapper.AccountMapper;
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
    private final AccountMapper accountMapper;

    public AccountAdminServiceImpl(
        AccountRepository accountRepository,
        HotelBranchRepository branchRepository,
        PasswordEncoder passwordEncoder,
        EmailService emailService,
        AccountMapper accountMapper
    ) {
        this.accountRepository = accountRepository;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.accountMapper = accountMapper;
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
            .map(accountMapper::toAdminRow)
            .toList();

        int fromIndex = Math.min((int) pageable.getOffset(), filtered.size());
        int toIndex = Math.min(fromIndex + pageable.getPageSize(), filtered.size());
        return new PageImpl<>(filtered.subList(fromIndex, toIndex), pageable, filtered.size());
    }

    @Override
    @Transactional(readOnly = true)
    public AccountAdminRowDTO getAccountRow(Long accountId) {
        return accountMapper.toAdminRow(findAccount(accountId));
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
        boolean roleOrBranchChanged = account.getRole() != form.getRole();
        account.setRole(form.getRole());
        if (isBranchScopedRole(form.getRole())) {
            HotelBranch targetBranch = requireBranchForStaff(form.getBranchId(), form.getRole());
            if (account.getBranch() == null || !account.getBranch().getId().equals(targetBranch.getId())) {
                roleOrBranchChanged = true;
            }
            account.setBranch(targetBranch);
        } else {
            if (account.getBranch() != null) {
                roleOrBranchChanged = true;
            }
            account.setBranch(null);
        }
        account.setIsActive(Boolean.TRUE.equals(form.getIsActive()));
        if (roleOrBranchChanged || !Boolean.TRUE.equals(account.getIsActive())) {
            account.bumpTokenVersion();
        }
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
        if (!nextActive) {
            account.bumpTokenVersion();
        }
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
        account.bumpTokenVersion();
        accountRepository.save(account);

        emailService.sendPasswordChangeEmail(
            account.getEmail(), account.getFullName(), resetToken, PASSWORD_RESET_TTL_HOURS);
    }

    private Account findAccount(Long accountId) {
        return accountRepository.findById(accountId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản #" + accountId));
    }

    private boolean isBranchScopedRole(Role role) {
        return role == Role.ROLE_MANAGER
            || role == Role.ROLE_RECEPTIONIST
            || role == Role.ROLE_HOUSEKEEPER;
    }

    /**
     * Gán chi nhánh công tác cho quản lý, lễ tân và buồng phòng.
     */
    private HotelBranch resolveAssignableBranch(Role role, Long branchId) {
        if (!isBranchScopedRole(role)) {
            return null;
        }
        return requireBranchForStaff(branchId, role);
    }

    private HotelBranch requireBranchForStaff(Long branchId, Role role) {
        if (branchId == null) {
            throw new IllegalArgumentException(
                "Vai trò " + role.getDisplayName() + " bắt buộc phải chọn chi nhánh công tác.");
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
}
