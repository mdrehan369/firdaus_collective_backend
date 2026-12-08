package com.firdauscollective.backend.controllers.auth;

import com.firdauscollective.backend.dtos.auth.*;
import com.firdauscollective.backend.services.AuthService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping
@Tag(name = "Admin - Account", description = "Account management endpoints")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping
    public ApiResponse<CreateAccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        CreateAccountResponse response = this.authService.createAccount(request);
        return new ApiResponse<>(HttpStatus.CREATED, "Created!", response);
    }

    @PostMapping("/login/google")
    public ApiResponse<ClientLoginResponse> loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request) {
        ClientLoginResponse response = this.authService.loginWithGoogle(request);
        return new ApiResponse<>(
                HttpStatus.OK,
                "Logged in via google successfully!",
                response
        );
    }

    @PostMapping("/refresh")
    public ApiResponse<ClientLoginResponse> refresh(@Valid @RequestBody RefreshAccessTokenRequest request) {
        ClientLoginResponse response = this.authService.refresh(request);
        return new ApiResponse<>(
                HttpStatus.OK,
                "Tokens generated successfully!",
                response
        );
    }

    @PostMapping("/admin/login")
    public ApiResponse<LoginResponse> adminLogin(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = this.authService.adminLogin(request);
        return new ApiResponse<>(
                HttpStatus.OK,
                "Logged in successfully!",
                response
        );
    }

    @PostMapping("/logout")
    public ApiResponse logout(@Valid @RequestBody LogoutRequest request) {
        this.authService.logout(request);
        return new ApiResponse<>(HttpStatus.NO_CONTENT, "Deleted!", null);
    }
}
