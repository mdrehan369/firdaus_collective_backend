package com.firdauscollective.backend.dtos.auth;

import com.firdauscollective.backend.utils.enums.AccountRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request body for creating an account")
public record CreateAccountRequest(
        @Schema(description = "Account email address", example = "jane@example.com")
        @NotBlank(message = "Email is required!")
        String email,
        @Schema(description = "Raw password used to authenticate the account", example = "secret123")
        String password,
        @Schema(description = "Role assigned to the account", example = "CUSTOMER")
        AccountRole role,
        @Schema(description = "Account display name", example = "Jane Doe")
        String name
) {}
