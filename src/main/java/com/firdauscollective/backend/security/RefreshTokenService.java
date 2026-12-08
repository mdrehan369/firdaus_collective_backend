package com.firdauscollective.backend.security;

import com.firdauscollective.backend.core.exceptions.UnauthorizedRequestException;
import com.firdauscollective.backend.dtos.auth.ClientLoginResponse;
import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.models.RefreshTokenModel;
import com.firdauscollective.backend.repositories.RefreshTokenRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Value("${security.jwt.expiration-ms}")
    private long expiration;

    public String createRefreshToken(AccountModel account) {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshTokenModel refreshToken = new RefreshTokenModel();
        refreshToken.setAccount(account);
        refreshToken.setToken(token);
        refreshToken.setExpiresAt(Instant.now().plus(30, ChronoUnit.DAYS));

        refreshTokenRepository.save(refreshToken);
        return token;
    }

    @Transactional
    public ClientLoginResponse refreshAccessToken(String requestToken) {
        RefreshTokenModel stored = refreshTokenRepository.findByToken(requestToken)
                .orElseThrow(() -> new UnauthorizedRequestException("Invalid refresh token"));

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            refreshTokenRepository.delete(stored);
            throw new UnauthorizedRequestException("Refresh token expired");
        }

        AccountModel account = stored.getAccount();

        // Rotate: delete old token and issue a fresh pair
        refreshTokenRepository.delete(stored);
        String newAccessToken = jwtService.generateToken(new AccountPrincipal(account));
        String newRefreshToken = createRefreshToken(account);

        return new ClientLoginResponse(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                expiration / 1000
        );
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.deleteByToken(refreshToken);
    }
}