package com.firdauscollective.backend.dtos.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Logout request")
public record LogoutRequest(
        @Schema(description = "Refresh token to invalidate", example = "c2VjdXJlLXJlZnJlc2gtdG9rZW4")
        @NotBlank
        String refreshToken
) {
}
