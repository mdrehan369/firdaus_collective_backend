package com.firdauscollective.backend.controllers.auth;

import com.firdauscollective.backend.dtos.auth.CreateAccountRequest;
import com.firdauscollective.backend.dtos.auth.CreateAccountResponse;
import com.firdauscollective.backend.dtos.auth.LoginRequest;
import com.firdauscollective.backend.dtos.auth.LoginResponse;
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

    @PostMapping("/admin/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = this.authService.adminLogin(request);
        return new ApiResponse<>(
                HttpStatus.OK,
                "Logged in successfully!",
                response
        );
    }
}
