package com.firdauscollective.backend.security;

import com.firdauscollective.backend.models.AccountModel;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class AccountPrincipal implements UserDetails {

    @Getter
    private final AccountModel account;

    public AccountPrincipal(AccountModel account) {
        this.account = account;
    }

    @Override
    public String getUsername() {
        return account.getEmail();
    }

    @Override
    public String getPassword() {
        return account.getPasswordHash();
    }

    @Override
    public Collection<? extends GrantedAuthority>
    getAuthorities() {

        return List.of(
                new SimpleGrantedAuthority(
                    account.getRole().name()
                )
        );
    }

    @Override
    public boolean isEnabled() {
        return account.isVerified();
    }

    public Long getAccountId() { return account.getId(); }
}