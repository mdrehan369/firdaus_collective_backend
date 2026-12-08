package com.firdauscollective.backend.dtos.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Google login request")
public record GoogleLoginRequest(
        @Schema(description = "Google ID token returned by Google Sign-In", example = "eyJhbGciOiJSUzI1NiIs...")
        @NotBlank
        String idToken
) {
}
