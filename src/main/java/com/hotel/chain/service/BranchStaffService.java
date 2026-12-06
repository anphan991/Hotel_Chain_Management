package com.hotel.chain.service;

import com.hotel.chain.dto.request.BranchStaffFormRequest;
import com.hotel.chain.dto.response.BranchStaffRowDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.mapper.BranchStaffMapper;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import static com.hotel.chain.dto.request.BranchStaffFormRequest.STAFF_ROLES;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BranchStaffService {

    private final AccountRepository accountRepository;
    private final HotelBranchRepository branchRepository;
    private final BranchStaffMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public HotelBranch getBranch(CustomUserDetails actor) {
        return branchRepository.findById(requireBranchId(actor))
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi nhánh công tác."));
    }

    public List<BranchStaffRowDTO> list(CustomUserDetails actor) {
        return accountRepository.findByBranchIdAndRoleInOrderByFullNameAscIdAsc(requireBranchId(actor), STAFF_ROLES)
            .stream()
            .map(mapper::toRowDto)
            .toList();
    }

    public BranchStaffRowDTO getStaff(CustomUserDetails actor, Long id) {
        return mapper.toRowDto(findStaff(requireBranchId(actor), id, false));
    }

    @Transactional
    public void create(CustomUserDetails actor, BranchStaffFormRequest form) {
        HotelBranch branch = getBranch(actor);
        requireStaffRole(form.getRole());
        String username = form.getUsername().toLowerCase(Locale.ROOT);
        if (accountRepository.existsByUsernameIgnoreCase(username)
            || accountRepository.existsByEmailIgnoreCase(username)) {
            throw new DuplicateResourceException("username", "Tên đăng nhập đã được sử dụng.");
        }
        checkEmail(form.getEmail(), null);
        accountRepository.save(mapper.toNewEntity(form, branch, encodePassword(form.getInitialPassword())));
    }

    @Transactional
    public void update(CustomUserDetails actor, Long id, BranchStaffFormRequest form) {
        Account account = findStaff(requireBranchId(actor), id, true);
        requireStaffRole(form.getRole());
        if (!account.getUsername().equals(form.getUsername())) {
            throw new IllegalArgumentException("Tên đăng nhập đã tạo không thể thay đổi.");
        }
        checkEmail(form.getEmail(), account.getEmail());
        if (form.getInitialPassword() != null && !form.getInitialPassword().isEmpty()) {
            account.setPasswordHash(encodePassword(form.getInitialPassword()));
            account.setPasswordResetToken(null);
            account.setPasswordResetTokenExpiresAt(null);
        }
        mapper.updateEntity(account, form);
    }

    @Transactional
    public void toggleActive(CustomUserDetails actor, Long id) {
        Account account = findStaff(requireBranchId(actor), id, true);
        account.setIsActive(!Boolean.TRUE.equals(account.getIsActive()));
    }

    public void requireStaffRole(Role role) {
        if (role == null || !STAFF_ROLES.contains(role)) {
            throw new AccessDeniedException("Chỉ được quản lý tài khoản Lễ tân và Buồng phòng.");
        }
    }

    private Long requireBranchId(CustomUserDetails actor) {
        if (actor == null || actor.getBranchId() == null
            || (actor.getRole() != Role.ROLE_MANAGER && actor.getRole() != Role.ROLE_ADMIN)) {
            throw new AccessDeniedException("Tài khoản cần được phân công chi nhánh để quản lý nhân viên.");
        }
        return actor.getBranchId();
    }

    private Account findStaff(Long branchId, Long id, boolean forUpdate) {
        Account account = (forUpdate ? accountRepository.findByIdForUpdate(id) : accountRepository.findById(id))
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên."));
        if (account.getBranch() == null || !branchId.equals(account.getBranch().getId())) {
            throw new AccessDeniedException("Không được thao tác với tài khoản ngoài chi nhánh.");
        }
        requireStaffRole(account.getRole());
        return account;
    }

    private void checkEmail(String submittedEmail, String currentEmail) {
        String email = submittedEmail.trim().toLowerCase(Locale.ROOT);
        if (!email.equalsIgnoreCase(currentEmail)
            && (accountRepository.existsByEmailIgnoreCase(email) || accountRepository.existsByUsernameIgnoreCase(email))) {
            throw new DuplicateResourceException("email", "Địa chỉ email đã được sử dụng.");
        }
    }

    private String encodePassword(String password) {
        if (password == null || password.isBlank() || password.length() < 6
            || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Mật khẩu cần ít nhất 6 ký tự và tối đa 72 byte.");
        }
        return passwordEncoder.encode(password);
    }
}
