package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.ForbiddenRequestException;
import com.firdauscollective.backend.core.exceptions.InvalidCredentialsException;
import com.firdauscollective.backend.core.exceptions.UnauthorizedRequestException;
import com.firdauscollective.backend.dtos.auth.*;
import com.firdauscollective.backend.mappers.AccountMapper;
import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.security.JwtService;
import com.firdauscollective.backend.security.RefreshTokenService;
import com.firdauscollective.backend.utils.UtilityMethods;
import com.firdauscollective.backend.utils.enums.AccountRole;
import com.firdauscollective.backend.utils.enums.OAuthProvider;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuthService {
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccountMapper accountMapper;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    @Value("${security.jwt.expiration-ms}")
    private long expiration;

    @Value("${security.jwt.admin-token-expiration-ms}")
    private long admin_token_expiration;

    @Value("${spring.security.oauth2.client.registration.google.client-id}")
    private String googleClientId;

    public AuthService(AccountRepository accountRepository, PasswordEncoder passwordEncoder, AccountMapper accountMapper, AuthenticationManager authenticationManager, JwtService jwtService, RefreshTokenService refreshTokenService) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.accountMapper = accountMapper;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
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

        account.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        account.setRole(request.role());
        account.setVerified(true);

        AccountModel savedAccount = accountRepository.save(account);
        return this.accountMapper.toResponse(savedAccount);
    }

    public LoginResponse adminLogin(LoginRequest request) {

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.email(),
                            request.password()
                    )
            );
        } catch (BadCredentialsException ex) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        AccountPrincipal account = (AccountPrincipal) authentication.getPrincipal();
        if(!account.getAuthorities().contains(new SimpleGrantedAuthority(AccountRole.ADMIN.name())))
            throw new ForbiddenRequestException("This user is not authorized for this endpoint!");

        String token = jwtService.generateAdminToken(
                (UserDetails)
                        authentication.getPrincipal()
        );

        return new LoginResponse(
                token,
                "Bearer",
                admin_token_expiration / 1000
        );
    }

    public ClientLoginResponse loginWithGoogle(GoogleLoginRequest request) {
        GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(List.of(googleClientId))
                .build();

        try {
            String idTokenString = request.idToken();
            GoogleIdToken idToken = verifier.verify(idTokenString);
            if (idToken == null) {
                throw new UnauthorizedRequestException("Invalid Google ID token");
            }

            GoogleIdToken.Payload payload = idToken.getPayload();
            String email = payload.getEmail();
            String name = (String) payload.get("name");
            String image = (String) payload.get("picture");

            AccountModel account = this.accountRepository.findByEmail(email)
                    .orElseGet(() -> {
                        AccountModel newAccount = new AccountModel();
                        newAccount.setRole(AccountRole.CUSTOMER);
                        newAccount.setOAuthProvider(OAuthProvider.GOOGLE);
                        return newAccount;
                    });

            account.setEmail(email);
            account.setName(name);
            account.setImage(image);

            account = this.accountRepository.save(account);

            AccountPrincipal principal = new AccountPrincipal(account);
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            principal.getAuthorities()
                    )
            );

            String accessToken = jwtService.generateToken(new AccountPrincipal(account));
            String refreshToken = refreshTokenService.createRefreshToken(account);

            return new ClientLoginResponse(
                    accessToken,
                    refreshToken,
                    "Bearer",
                    expiration / 1000
            );
        } catch (Exception ex) {
            System.out.println(ex.getMessage());
            throw new UnauthorizedRequestException("Invalid Google ID token");
        }
    }

    public ClientLoginResponse refresh(RefreshAccessTokenRequest request) {
        return this.refreshTokenService.refreshAccessToken(request.refreshToken());
    }

    public void logout(LogoutRequest request) {
        this.refreshTokenService.logout(request.refreshToken());
    }

    public ClientAccountResponse getCurrUser() {
        boolean isAuthenticated = UtilityMethods.isAuthenticated();
        if(!isAuthenticated) throw new UnauthorizedRequestException("User not logged in");

        AccountPrincipal account = (AccountPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return this.accountMapper.toClientResponse(account.getAccount());
    }

    // temporary for development and debugging purpose
    public ClientLoginResponse loginWithPassword(LoginRequest request) {

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.email(),
                                request.password()
                        )
                );

        AccountPrincipal account = (AccountPrincipal) authentication.getPrincipal();
        if(account.getAuthorities().contains(new SimpleGrantedAuthority(AccountRole.ADMIN.name())))
            throw new ForbiddenRequestException("This user is not authorized for this endpoint!");

        String accessToken = jwtService.generateToken(account);
        String refreshToken = refreshTokenService.createRefreshToken(account.getAccount());

        return new ClientLoginResponse(
                accessToken,
                refreshToken,
                "Bearer",
                admin_token_expiration / 1000
        );
    }
}
