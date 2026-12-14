package com.firdauscollective.backend.controllers.auth;

import com.firdauscollective.backend.dtos.auth.*;
import com.firdauscollective.backend.services.AuthService;
import com.firdauscollective.backend.services.CartService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping
@Tag(name = "Auth", description = "Public authentication and account endpoints")
@SecurityRequirements
public class AuthController {

    private final AuthService authService;
    private final CartService cartService;

    public AuthController(AuthService authService, CartService cartService) {
        this.authService = authService;
        this.cartService = cartService;
    }

    @Operation(
            operationId = "createAccount",
            summary = "Create an account",
            description = "Creates a customer or admin account. No access token is required."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Account created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid account request",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping
    public ApiResponse<CreateAccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        CreateAccountResponse response = this.authService.createAccount(request);
        return new ApiResponse<>(HttpStatus.CREATED, "Created!", response);
    }

    @Operation(
            operationId = "loginWithGoogle",
            summary = "Log in with Google",
            description = "Exchanges a Google ID token for an access token and refresh token. Creates the account when it does not exist."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Logged in successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Missing Google ID token",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Invalid Google ID token",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping("/login/google")
    public ApiResponse<ClientLoginResponse> loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request, HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {
        ClientLoginResponse response = this.authService.loginWithGoogle(request);
        this.cartService.mergeCarts(httpServletRequest, httpServletResponse);

        return new ApiResponse<>(
                HttpStatus.OK,
                "Logged in via google successfully!",
                response
        );
    }

    @Operation(
            operationId = "refreshAccessToken",
            summary = "Refresh an access token",
            description = "Rotates a valid refresh token and returns a new access token and refresh token pair."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Tokens generated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Missing or invalid refresh token request",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Refresh token is invalid or expired",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping("/refresh")
    public ApiResponse<ClientLoginResponse> refresh(@Valid @RequestBody RefreshAccessTokenRequest request) {
        ClientLoginResponse response = this.authService.refresh(request);
        return new ApiResponse<>(
                HttpStatus.OK,
                "Tokens generated successfully!",
                response
        );
    }

    @Operation(
            operationId = "adminLogin",
            summary = "Log in as an admin",
            description = "Authenticates an admin account and returns an admin access token."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Logged in successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid login request",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Invalid email or password",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "403",
                    description = "Account does not have admin access",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping("/admin/login")
    public ApiResponse<LoginResponse> adminLogin(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = this.authService.adminLogin(request);
        return new ApiResponse<>(
                HttpStatus.OK,
                "Logged in successfully!",
                response
        );
    }

    @Operation(
            operationId = "logout",
            summary = "Log out",
            description = "Invalidates the supplied refresh token. The operation is idempotent."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Logged out successfully", content = @Content),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Missing refresh token",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping("/logout")
    public ApiResponse logout(@Valid @RequestBody LogoutRequest request) {
        this.authService.logout(request);
        return new ApiResponse<>(HttpStatus.NO_CONTENT, "Deleted!", null);
    }

    @Operation(
            operationId = "getCurrentUser",
            summary = "Get current authenticated user",
            description = "Returns the authenticated account profile. Requires a valid bearer access token."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User fetched successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid access token",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/me")
    public ApiResponse<ClientAccountResponse> getCurrUser() {
        ClientAccountResponse response = this.authService.getCurrUser();
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", response);
    }

    @Operation(
            operationId = "clientLogin",
            summary = "Log in with email and password",
            description = "Authenticates a customer account and returns an access token and refresh token. Temporary development endpoint."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Logged in successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid login request",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Invalid email or password",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "403",
                    description = "Account does not have customer access",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping("/login")
    public ApiResponse<ClientLoginResponse> clientLogin(@Valid @RequestBody LoginRequest request) {
        ClientLoginResponse response = this.authService.loginWithPassword(request);
        return new ApiResponse<>(
                HttpStatus.OK,
                "Logged in successfully!",
                response
        );
    }
}
