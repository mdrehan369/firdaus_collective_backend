package com.firdauscollective.backend.controllers.auth;

import com.firdauscollective.backend.dtos.auth.ClientAccountResponse;
import com.firdauscollective.backend.dtos.auth.ClientLoginResponse;
import com.firdauscollective.backend.dtos.auth.CreateAccountRequest;
import com.firdauscollective.backend.dtos.auth.CreateAccountResponse;
import com.firdauscollective.backend.dtos.auth.LoginResponse;
import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.security.JwtService;
import com.firdauscollective.backend.services.AuthService;
import com.firdauscollective.backend.services.CartService;
import com.firdauscollective.backend.utils.enums.AccountRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/auth";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AccountRepository accountRepository;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private CartService cartService;

    @Test
    void createAccount_isPublic() throws Exception {
        when(authService.createAccount(any())).thenReturn(createAccountResponse());

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createAccountRequest()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Created!"))
                .andExpect(jsonPath("$.data.email").value("jane@example.com"));
    }

    @Test
    void createAccount_ignoresStaleBearerToken() throws Exception {
        when(authService.createAccount(any())).thenReturn(createAccountResponse());

        mockMvc.perform(post(BASE_PATH)
                        .header("Authorization", "Bearer not-a-valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createAccountRequest()))
                .andExpect(status().isCreated());
    }

    @Test
    void createAccount_ignoresValidTokenForUnknownAccount() throws Exception {
        String token = jwtService.generateToken(User.withUsername("missing@example.com")
                .password("secret")
                .roles("CUSTOMER")
                .build());

        when(authService.createAccount(any())).thenReturn(createAccountResponse());

        mockMvc.perform(post(BASE_PATH)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createAccountRequest()))
                .andExpect(status().isCreated());
    }

    @Test
    void createAccount_rejectsMissingEmail() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "password": "secret",
                                  "role": "CUSTOMER",
                                  "name": "Jane"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation Error"))
                .andExpect(jsonPath("$.errors.errors.email").value("Email is required!"));

        verify(authService, never()).createAccount(any(CreateAccountRequest.class));
    }

    @Test
    void loginWithGoogle_returnsTokens() throws Exception {
        when(authService.loginWithGoogle(any())).thenReturn(clientLoginResponse());

        mockMvc.perform(post(BASE_PATH + "/login/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idToken": "google-id-token"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged in via google successfully!"))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"))
                .andExpect(jsonPath("$.data.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(900));

        verify(cartService).mergeCarts(any(), any());
    }

    @Test
    void refresh_returnsRotatedTokens() throws Exception {
        when(authService.refresh(any())).thenReturn(clientLoginResponse());

        mockMvc.perform(post(BASE_PATH + "/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "old-refresh-token"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Tokens generated successfully!"))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"))
                .andExpect(jsonPath("$.data.refreshToken").value("refresh-token"));
    }

    @Test
    void adminLogin_returnsAdminToken() throws Exception {
        when(authService.adminLogin(any())).thenReturn(new LoginResponse("admin-token", "Bearer", 3600));

        mockMvc.perform(post(BASE_PATH + "/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@example.com",
                                  "password": "secret"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged in successfully!"))
                .andExpect(jsonPath("$.data.accessToken").value("admin-token"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(3600));
    }

    @Test
    void logout_returnsNoContent() throws Exception {
        mockMvc.perform(post(BASE_PATH + "/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "refresh-token"
                                }
                                """))
                .andExpect(status().isNoContent());

        verify(authService).logout(any());
    }

    @Test
    void getCurrentUser_returnsProfile() throws Exception {
        AccountModel account = new AccountModel();
        account.setEmail("me@example.com");
        account.setName("Me User");
        account.setImage("https://example.com/me.png");
        account.setRole(AccountRole.CUSTOMER);
        account.setVerified(true);
        account = accountRepository.save(account);

        String token = jwtService.generateToken(new AccountPrincipal(account));
        when(authService.getCurrUser()).thenReturn(
                new ClientAccountResponse(account.getId(), "me@example.com", "Me User", "https://example.com/me.png", true)
        );

        mockMvc.perform(get(BASE_PATH + "/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Fetched!"))
                .andExpect(jsonPath("$.data.email").value("me@example.com"))
                .andExpect(jsonPath("$.data.name").value("Me User"))
                .andExpect(jsonPath("$.data.image").value("https://example.com/me.png"))
                .andExpect(jsonPath("$.data.id").value(account.getId().intValue()));
    }

    @Test
    void getCurrentUser_requiresAuthentication() throws Exception {
        mockMvc.perform(get(BASE_PATH + "/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clientLogin_returnsTokens() throws Exception {
        when(authService.loginWithPassword(any())).thenReturn(clientLoginResponse());

        mockMvc.perform(post(BASE_PATH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "jane@example.com",
                                  "password": "secret"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged in successfully!"))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"))
                .andExpect(jsonPath("$.data.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(900));
    }

    @Test
    void openApiDocs_describeAllAuthOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/auth'].post.operationId").value("createAccount"))
                .andExpect(jsonPath("$.paths['/api/v1/auth'].post.tags[0]").value("Auth"))
                .andExpect(jsonPath("$.paths['/api/v1/auth'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth'].post.responses['400'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth'].post.requestBody.content['application/json'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login/google'].post.operationId").value("loginWithGoogle"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/login/google'].post.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login/google'].post.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post.operationId").value("refreshAccessToken"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/admin/login'].post.operationId").value("adminLogin"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/admin/login'].post.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/admin/login'].post.responses['403'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.operationId").value("logout"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/me'].get.operationId").value("getCurrentUser"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/me'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/me'].get.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/me'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.operationId").value("clientLogin"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.responses['400'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.responses['403'].content['*/*'].schema['$ref']").exists());
    }

    private CreateAccountResponse createAccountResponse() {
        return new CreateAccountResponse(
                1L,
                "jane@example.com",
                "hash",
                null,
                AccountRole.CUSTOMER,
                "Jane",
                true
        );
    }

    private ClientLoginResponse clientLoginResponse() {
        return new ClientLoginResponse("access-token", "refresh-token", "Bearer", 900);
    }

    private String createAccountRequest() {
        return """
                {
                  "email": "jane@example.com",
                  "password": "secret",
                  "role": "CUSTOMER",
                  "name": "Jane"
                }
                """;
    }
}
