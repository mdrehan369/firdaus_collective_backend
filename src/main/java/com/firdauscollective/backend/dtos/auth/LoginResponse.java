package com.firdauscollective.backend.dtos.auth;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {}

