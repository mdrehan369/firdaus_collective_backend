package com.firdauscollective.backend.dtos.auth;

import com.firdauscollective.backend.utils.enums.AccountRole;

public record CreateAccountResponse(
        Long id,
        String email,
        String passwordHash,
        String phoneNumber,
        AccountRole role,
        String name,
        Boolean isVerified
) {}