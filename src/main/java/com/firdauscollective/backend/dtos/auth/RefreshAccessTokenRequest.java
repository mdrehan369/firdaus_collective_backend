package com.firdauscollective.backend.dtos.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Access token refresh request")
public record RefreshAccessTokenRequest(
        @Schema(description = "Refresh token issued at login", example = "c2VjdXJlLXJlZnJlc2gtdG9rZW4")
        @NotBlank
        @Size(max = 150)
        String refreshToken
) {}
