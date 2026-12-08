package com.firdauscollective.backend.dtos.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Admin login request")
public record LoginRequest(

        @Schema(description = "Admin email address", example = "admin@example.com")
        @NotBlank
        @Email
        String email,

        @Schema(description = "Admin password", example = "secret123")
        @NotBlank
        String password

) {}
