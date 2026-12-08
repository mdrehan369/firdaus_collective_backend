package com.firdauscollective.backend.dtos.auth;

public record ClientLoginResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn
) {}
