package com.firdauscollective.backend.services;

import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AccountDetailsService
        implements UserDetailsService {

    private final AccountRepository accountRepository;

    public AccountDetailsService(
            AccountRepository accountRepository
    ) {
        this.accountRepository = accountRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {

        AccountModel account = accountRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Account not found"
                        )
                );

        return new AccountPrincipal(account);
    }


}