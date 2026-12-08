package com.firdauscollective.backend.dtos.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Admin login token")
public record LoginResponse(
        @Schema(description = "JWT access token", example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,
        @Schema(description = "Authentication scheme", example = "Bearer")
        String tokenType,
        @Schema(description = "Access token lifetime in seconds", example = "3600")
        long expiresIn
) {}
