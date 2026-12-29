package com.hotel.chain.security;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.enums.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomUserDetails implements UserDetails {

    private final Long accountId;
    private final String username;
    private final String password;
    private final String fullName;
    private final String email;
    private final Role role;
    private final Long branchId;
    private final String avatarUrl;
    private final int tokenVersion;
    private final boolean active;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(Account account) {
        this.accountId = account.getId();
        this.username = account.getUsername();
        this.password = account.getPasswordHash();
        this.fullName = account.getFullName();
        this.email = account.getEmail();
        this.role = account.getRole();
        this.branchId = account.getBranch() != null ? account.getBranch().getId() : null;
        this.avatarUrl = account.getAvatarUrl();
        this.tokenVersion = account.getSafeTokenVersion();
        this.active = Boolean.TRUE.equals(account.getIsActive());
        this.authorities = List.of(new SimpleGrantedAuthority(account.getRole().name()));
    }

    public Long getAccountId() {
        return accountId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
