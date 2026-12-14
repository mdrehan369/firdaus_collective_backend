package com.firdauscollective.backend.dtos.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Authenticated account profile returned by the current-user endpoint.")
public record ClientAccountResponse(
        @Schema(description = "Account identifier", example = "1")
        Long id,
        @Schema(description = "Account email address", example = "jane@example.com")
        String email,
        @Schema(description = "Account display name", example = "Jane Doe")
        String name,
        @Schema(description = "Profile image URL", example = "https://example.com/avatar.png", nullable = true)
        String image,
        @Schema(description = "Whether the account is verified", example = "true")
        boolean isVarified
) {
}
