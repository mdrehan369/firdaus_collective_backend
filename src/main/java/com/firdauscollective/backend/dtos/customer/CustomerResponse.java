package com.firdauscollective.backend.dtos.customer;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Customer account summary")
public record CustomerResponse(
        @Schema(description = "Account identifier", example = "1")
        Long id,
        @Schema(description = "Whether the account is verified", example = "true")
        boolean isVerified,
        @Schema(description = "Account email address", example = "jane@example.com")
        String email,
        @Schema(description = "Account display name", example = "Jane Doe")
        String name,
        @Schema(description = "Profile image URL", example = "https://ik.imagekit.io/firdauscollective/avatar.png")
        String image,
        @Schema(description = "OAuth provider used by the account, if any", example = "GOOGLE")
        String oAuthProvider,
        @Schema(description = "Account creation timestamp")
        LocalDateTime createdAt
) {
}
