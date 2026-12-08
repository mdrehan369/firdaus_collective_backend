package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.ForbiddenRequestException;
import com.firdauscollective.backend.core.exceptions.UnauthorizedRequestException;
import com.firdauscollective.backend.dtos.auth.CreateAccountRequest;
import com.firdauscollective.backend.dtos.auth.CreateAccountResponse;
import com.firdauscollective.backend.dtos.auth.LoginRequest;
import com.firdauscollective.backend.dtos.auth.LoginResponse;
import com.firdauscollective.backend.mappers.AccountMapper;
import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.security.JwtService;
import com.firdauscollective.backend.utils.enums.AccountRole;
import com.firdauscollective.backend.utils.enums.OAuthProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

@Service
public class AuthService {
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccountMapper accountMapper;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Value("${security.jwt.expiration-ms}")
    private long expiration;

    public AuthService(AccountRepository accountRepository, PasswordEncoder passwordEncoder, AccountMapper accountMapper, AuthenticationManager authenticationManager, JwtService jwtService) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.accountMapper = accountMapper;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public CreateAccountResponse createAccount(CreateAccountRequest request) {
        if (accountRepository
                .findByEmail(request.email())
                .isPresent()) {
            throw new RuntimeException(
                    "Email already registered"
            );
        }

        AccountModel account = new AccountModel();

        account.setName(request.name());
        account.setEmail(request.email());
        account.setPhoneNumber(request.phoneNumber());
//        account.setOAuthProvider(OAuthProvider.GOOGLE);

        account.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        account.setRole(request.role());
        account.setVerified(true);

        AccountModel savedAccount = accountRepository.save(account);
        return this.accountMapper.toResponse(savedAccount);
    }

    public LoginResponse adminLogin(LoginRequest request) {

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.email(),
                                request.password()
                        )
                );

        AccountPrincipal account = (AccountPrincipal) authentication.getPrincipal();
        if(!account.getAuthorities().contains(new SimpleGrantedAuthority(AccountRole.ADMIN.name())))
            throw new ForbiddenRequestException("This user is not authorized for this endpoint!");

        String token = jwtService.generateToken(
                (UserDetails)
                        authentication.getPrincipal()
        );

        return new LoginResponse(
                token,
                "Bearer",
                expiration / 1000
        );
    }
}
