package com.firdauscollective.backend.dtos.auth;

import com.firdauscollective.backend.utils.enums.AccountRole;
import jakarta.validation.constraints.NotBlank;

//import com.firdauscollective.backend.utils.enums.AccountRole;
//import jakarta.persistence.Column;
//import jakarta.persistence.EnumType;
//import jakarta.persistence.Enumerated;
//
//private boolean isVerified;
//
//@Column(unique = true, nullable = false)
//private String email;
//
//@Column(unique = true)
//private String phoneNumber;
//
//private String passwordHash;
//
//@Enumerated(EnumType.STRING)
//private AccountRole role;
//
//private String name;
public record CreateAccountRequest(
        @NotBlank(message = "Email is required!")
    String email,
    String password,
    String phoneNumber,
    AccountRole role,
    String name
) {}
