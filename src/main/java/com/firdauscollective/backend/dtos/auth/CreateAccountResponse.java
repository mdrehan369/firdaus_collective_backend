package com.firdauscollective.backend.dtos.auth;

import com.firdauscollective.backend.utils.enums.AccountRole;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Created account details")
public record CreateAccountResponse(
        @Schema(description = "Account identifier", example = "1")
        Long id,
        @Schema(description = "Account email address", example = "jane@example.com")
        String email,
        @Schema(description = "Account role", example = "CUSTOMER")
        AccountRole role,
        @Schema(description = "Account display name", example = "Jane Doe")
        String name,
        @Schema(description = "Whether the account is verified", example = "true")
        Boolean isVerified
) {}
