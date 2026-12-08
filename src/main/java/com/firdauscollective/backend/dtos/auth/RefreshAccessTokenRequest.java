package com.firdauscollective.backend.dtos.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshAccessTokenRequest(
        @NotBlank
        @Size(max = 48)
        String refreshToken
) {
}
