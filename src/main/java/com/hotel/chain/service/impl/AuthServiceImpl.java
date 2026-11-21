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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(
        AccountRepository accountRepository,
        CustomerRepository customerRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public Account registerCustomer(RegisterRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();
        String fullName = request.getFullName().trim();
        String phone = request.getPhone().trim();

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp");
        }
        if (accountRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("username", "Tên đăng nhập đã được sử dụng");
        }
        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("email", "Địa chỉ email đã được đăng ký");
        }

        Account account = accountRepository.save(Account.builder()
            .username(username)
            .passwordHash(passwordEncoder.encode(request.getPassword()))
            .fullName(fullName)
            .email(email)
            .phone(phone)
            .role(Role.ROLE_CUSTOMER)
            .isActive(true)
            .build());

        customerRepository.save(Customer.builder()
            .account(account)
            .fullName(fullName)
            .phone(phone)
            .email(email)
            .vipRank(VipRank.STANDARD)
            .build());

        return account;
    }
}
