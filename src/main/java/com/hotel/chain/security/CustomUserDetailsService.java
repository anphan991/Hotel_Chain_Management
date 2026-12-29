package com.hotel.chain.security;

import com.hotel.chain.entity.Account;
import com.hotel.chain.repository.AccountRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final AccountRepository accountRepository;

    public CustomUserDetailsService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional(readOnly = true)
    public boolean isBranchSessionCurrent(CustomUserDetails principal) {
        return accountRepository.isSessionCurrent(
            principal.getAccountId(),
            principal.getRole(),
            principal.getBranchId(),
            principal.getTokenVersion()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        if (identifier == null || identifier.isBlank()) {
            throw new UsernameNotFoundException("Tên đăng nhập không được để trống");
        }
        Account account = accountRepository.findByIdentifier(identifier.trim())
            .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + identifier));
        return new CustomUserDetails(account);
    }
}
