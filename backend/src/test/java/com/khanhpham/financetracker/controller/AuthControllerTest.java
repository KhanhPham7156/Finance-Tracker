package com.khanhpham.financetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.request.LoginRequest;
import com.khanhpham.financetracker.dto.request.RegisterRequest;
import com.khanhpham.financetracker.dto.request.TokenRefreshRequest;
import com.khanhpham.financetracker.dto.response.AuthResponse;
import com.khanhpham.financetracker.dto.response.SessionResponse;
import com.khanhpham.financetracker.dto.response.UserResponse;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.exception.ResourceNotFoundException;
import com.khanhpham.financetracker.exception.TokenRefreshException;
import com.khanhpham.financetracker.exception.UserAlreadyExistsException;
import com.khanhpham.financetracker.exception.UserDisabledException;
import com.khanhpham.financetracker.security.AuthEntryPointJwt;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.security.UserDetailsServiceImpl;
import com.khanhpham.financetracker.service.AuthService;
import com.khanhpham.financetracker.service.RateLimiterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@Import({
        SecurityConfig.class,
        AuthEntryPointJwt.class,
        JwtAuthenticationFilter.class,
        RateLimitingFilter.class,
        GlobalExceptionHandler.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    @MockitoBean
    private JwtUtils jwtUtils;

    @MockitoBean
    private RateLimiterService rateLimiterService;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        when(rateLimiterService.isEnabled()).thenReturn(false);
    }

    private UserResponse sampleUserResponse() {
        return UserResponse.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .fullName("Alice Nguyen")
                .defaultCurrency("VND")
                .language("vi")
                .timezone("Asia/Ho_Chi_Minh")
                .role("USER")
                .isActive(true)
                .emailVerified(false)
                .build();
    }

    // ==================== POST /api/v1/auth/register ====================

    @Test
    void register_whenValid_returns201Created() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("alice");
        request.setEmail("alice@example.com");
        request.setPassword("secret123");
        request.setFullName("Alice Nguyen");

        when(authService.register(any(RegisterRequest.class))).thenReturn(sampleUserResponse());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void register_whenInvalidRequest_returns400() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("ab");
        request.setEmail("not-an-email");
        request.setPassword("123");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.username").exists())
                .andExpect(jsonPath("$.details.email").exists())
                .andExpect(jsonPath("$.details.password").exists());

        verifyNoInteractions(authService);
    }

    @Test
    void register_whenDuplicateUsernameOrEmail_returns409() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("alice");
        request.setEmail("alice@example.com");
        request.setPassword("secret123");

        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new UserAlreadyExistsException("Email already exists"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email already exists"));
    }

    // ==================== POST /api/v1/auth/login ====================

    @Test
    void login_whenValidWithDeviceHeaders_returns200() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("alice");
        request.setPassword("secret123");

        AuthResponse authResponse = AuthResponse.builder()
                .accessToken("jwt-token")
                .refreshToken("refresh-uuid")
                .user(sampleUserResponse())
                .build();

        when(authService.login(any(LoginRequest.class), any(), eq("Mozilla/5.0"), eq("MacBook Pro")))
                .thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("User-Agent", "Mozilla/5.0")
                        .header("X-Device-Name", "MacBook Pro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-uuid"))
                .andExpect(jsonPath("$.user.username").value("alice"));
    }

    @Test
    void login_whenDeviceHeaderMissing_defaultsToUnknownDevice() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("alice@example.com");
        request.setPassword("secret123");

        AuthResponse authResponse = AuthResponse.builder()
                .accessToken("jwt-token")
                .refreshToken("refresh-uuid")
                .user(sampleUserResponse())
                .build();

        when(authService.login(any(LoginRequest.class), any(), any(), eq("Unknown Device")))
                .thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"));

        verify(authService).login(any(LoginRequest.class), any(), any(), eq("Unknown Device"));
    }

    @Test
    void login_whenBlankFields_returns400() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("");
        request.setPassword("");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.usernameOrEmail").exists())
                .andExpect(jsonPath("$.details.password").exists());

        verifyNoInteractions(authService);
    }

    @Test
    void login_whenBadCredentials_returns401() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("alice");
        request.setPassword("wrong");

        when(authService.login(any(LoginRequest.class), any(), any(), any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Username or password is not correct"));
    }

    @Test
    void login_whenUserDisabled_returns403() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("alice");
        request.setPassword("secret123");

        when(authService.login(any(LoginRequest.class), any(), any(), any()))
                .thenThrow(new UserDisabledException("Your account is disabled."));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    // ==================== POST /api/v1/auth/refresh ====================

    @Test
    void refreshToken_whenValid_returns200WithRotatedTokens() throws Exception {
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("old-refresh");

        AuthResponse authResponse = AuthResponse.builder()
                .accessToken("new-jwt")
                .refreshToken("new-refresh")
                .user(sampleUserResponse())
                .build();

        when(authService.refreshToken(any(TokenRefreshRequest.class), any(), any(), eq("Unknown Device")))
                .thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-jwt"))
                .andExpect(jsonPath("$.refreshToken").value("new-refresh"));
    }

    @Test
    void refreshToken_whenBlankToken_returns400() throws Exception {
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("");

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.refreshToken").exists());

        verifyNoInteractions(authService);
    }

    @Test
    void refreshToken_whenExpiredOrRevoked_returns403() throws Exception {
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("expired-token");

        when(authService.refreshToken(any(TokenRefreshRequest.class), any(), any(), any()))
                .thenThrow(new TokenRefreshException("expired-token", "Refresh token expired"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    // ==================== POST /api/v1/auth/logout ====================

    @Test
    void logout_whenValid_returns204NoContent() throws Exception {
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("valid-refresh");
        doNothing().when(authService).logout("valid-refresh");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());

        verify(authService).logout("valid-refresh");
    }

    @Test
    void logout_whenBlankToken_returns400() throws Exception {
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(authService);
    }

    // ==================== GET /api/v1/auth/sessions ====================

    @Test
    @WithMockUser(username = "alice")
    void getActiveSessions_whenAuthenticated_returns200WithSessions() throws Exception {
        SessionResponse session = SessionResponse.builder()
                .id(10L)
                .deviceName("Chrome on Windows")
                .userAgent("Mozilla/5.0")
                .ipAddress("127.0.0.1")
                .createdAt(LocalDateTime.of(2026, 11, 20, 10, 0))
                .expiresAt(LocalDateTime.of(2026, 12, 20, 10, 0))
                .build();

        when(authService.getActiveSessions("alice")).thenReturn(List.of(session));

        mockMvc.perform(get("/api/v1/auth/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].deviceName").value("Chrome on Windows"))
                .andExpect(jsonPath("$[0].ipAddress").value("127.0.0.1"));
    }

    @Test
    void getActiveSessions_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/sessions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(authService);
    }

    // ==================== DELETE /api/v1/auth/sessions/{id} ====================

    @Test
    @WithMockUser(username = "alice")
    void revokeSession_whenValid_returns204NoContent() throws Exception {
        doNothing().when(authService).revokeSession("alice", 10L);

        mockMvc.perform(delete("/api/v1/auth/sessions/10"))
                .andExpect(status().isNoContent());

        verify(authService).revokeSession("alice", 10L);
    }

    @Test
    @WithMockUser(username = "alice")
    void revokeSession_whenNotFoundOrOtherUser_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Session not found with id: 99"))
                .when(authService).revokeSession("alice", 99L);

        mockMvc.perform(delete("/api/v1/auth/sessions/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Session not found with id: 99"));
    }

    @Test
    @WithMockUser(username = "alice")
    void revokeSession_whenInvalidId_returns400() throws Exception {
        mockMvc.perform(delete("/api/v1/auth/sessions/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(authService);
    }

    @Test
    void revokeSession_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(delete("/api/v1/auth/sessions/10"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(authService);
    }
}
