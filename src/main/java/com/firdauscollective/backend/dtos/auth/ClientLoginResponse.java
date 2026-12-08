package com.firdauscollective.backend.dtos.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Customer login tokens")
public record ClientLoginResponse(
        @Schema(description = "JWT access token", example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,
        @Schema(description = "Refresh token used to obtain a new access token", example = "c2VjdXJlLXJlZnJlc2gtdG9rZW4")
        String refreshToken,
        @Schema(description = "Authentication scheme", example = "Bearer")
        String tokenType,
        @Schema(description = "Access token lifetime in seconds", example = "900")
        long expiresIn
) {}
