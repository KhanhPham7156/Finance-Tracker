package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.LoginRequest;
import com.khanhpham.financetracker.dto.request.RegisterRequest;
import com.khanhpham.financetracker.dto.request.TokenRefreshRequest;
import com.khanhpham.financetracker.dto.response.AuthResponse;
import com.khanhpham.financetracker.dto.response.SessionResponse;
import com.khanhpham.financetracker.dto.response.UserResponse;
import com.khanhpham.financetracker.exception.ResourceNotFoundException;
import com.khanhpham.financetracker.exception.TokenRefreshException;
import com.khanhpham.financetracker.exception.UserAlreadyExistsException;
import com.khanhpham.financetracker.exception.UserDisabledException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.RefreshTokens;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.UserRole;
import com.khanhpham.financetracker.repository.RefreshTokensRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.security.JwtUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UsersRepository usersRepository;

    @Mock
    private RefreshTokensRepository refreshTokensRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtils jwtUtils;

    @InjectMocks
    private AuthServiceImpl authService;

    private Users activeUser;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshExpirationMs", 86400000L);

        activeUser = Users.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .password("encoded-password")
                .fullName("Alice Nguyen")
                .defaultCurrency("VND")
                .language("vi")
                .timezone("Asia/Ho_Chi_Minh")
                .role(UserRole.USER)
                .emailVerified(false)
                .isActive(true)
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ==================== register ====================

    @Test
    void register_whenValidWithCustomPreferences_savesUserAndReturnsResponse() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("alice");
        request.setEmail("alice@example.com");
        request.setPassword("secret123");
        request.setFullName("Alice Nguyen");
        request.setPhoneNumber("0901234567");
        request.setDefaultCurrency("USD");
        request.setLanguage("en");
        request.setTimezone("UTC");

        when(usersRepository.existsByUsernameAndDeletedAtIsNull("alice")).thenReturn(false);
        when(usersRepository.existsByEmailAndDeletedAtIsNull("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("bcrypt-hash");
        when(usersRepository.save(any(Users.class))).thenAnswer(inv -> {
            Users u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        UserResponse response = authService.register(request);

        ArgumentCaptor<Users> captor = ArgumentCaptor.forClass(Users.class);
        verify(usersRepository).save(captor.capture());
        Users saved = captor.getValue();
        assertThat(saved.getPassword()).isEqualTo("bcrypt-hash");
        assertThat(saved.getRole()).isEqualTo(UserRole.USER);
        assertThat(saved.getEmailVerified()).isFalse();
        assertThat(saved.getIsActive()).isTrue();
        assertThat(saved.getDefaultCurrency()).isEqualTo("USD");
        assertThat(saved.getLanguage()).isEqualTo("en");
        assertThat(saved.getTimezone()).isEqualTo("UTC");

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getUsername()).isEqualTo("alice");
        assertThat(response.getEmail()).isEqualTo("alice@example.com");
        assertThat(response.getRole()).isEqualTo("USER");
    }

    @Test
    void register_whenOptionalPreferencesNull_appliesDefaultPreferences() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("bob");
        request.setEmail("bob@example.com");
        request.setPassword("secret123");

        when(usersRepository.existsByUsernameAndDeletedAtIsNull("bob")).thenReturn(false);
        when(usersRepository.existsByEmailAndDeletedAtIsNull("bob@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("bcrypt-hash");
        when(usersRepository.save(any(Users.class))).thenAnswer(inv -> {
            Users u = inv.getArgument(0);
            u.setId(2L);
            return u;
        });

        UserResponse response = authService.register(request);

        assertThat(response.getDefaultCurrency()).isEqualTo("VND");
        assertThat(response.getLanguage()).isEqualTo("vi");
        assertThat(response.getTimezone()).isEqualTo("Asia/Ho_Chi_Minh");
    }

    @Test
    void register_whenUsernameAlreadyExists_throwsUserAlreadyExistsException() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("alice");
        request.setEmail("alice@example.com");
        request.setPassword("secret123");

        when(usersRepository.existsByUsernameAndDeletedAtIsNull("alice")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasMessage("Username already exists");

        verify(usersRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void register_whenEmailAlreadyExists_throwsUserAlreadyExistsException() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("alice2");
        request.setEmail("alice@example.com");
        request.setPassword("secret123");

        when(usersRepository.existsByUsernameAndDeletedAtIsNull("alice2")).thenReturn(false);
        when(usersRepository.existsByEmailAndDeletedAtIsNull("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasMessage("Email already exists");

        verify(usersRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    // ==================== login ====================

    @Test
    void login_whenValidUsername_returnsAuthResponseAndPersistsRefreshToken() {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("alice");
        request.setPassword("secret123");

        Authentication auth = mock(Authentication.class);
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(activeUser));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(jwtUtils.generateJwtToken(auth)).thenReturn("jwt-access-token");

        AuthResponse response = authService.login(request, "127.0.0.1", "Mozilla/5.0", "Chrome on Windows");

        assertThat(response.getAccessToken()).isEqualTo("jwt-access-token");
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getUser().getUsername()).isEqualTo("alice");
        assertThat(activeUser.getLastLoginAt()).isNotNull();

        verify(usersRepository).save(activeUser);

        ArgumentCaptor<RefreshTokens> tokenCaptor = ArgumentCaptor.forClass(RefreshTokens.class);
        verify(refreshTokensRepository).save(tokenCaptor.capture());
        RefreshTokens savedToken = tokenCaptor.getValue();
        assertThat(savedToken.getUser()).isEqualTo(activeUser);
        assertThat(savedToken.getToken()).isEqualTo(response.getRefreshToken());
        assertThat(savedToken.getIpAddress()).isEqualTo("127.0.0.1");
        assertThat(savedToken.getUserAgent()).isEqualTo("Mozilla/5.0");
        assertThat(savedToken.getDeviceName()).isEqualTo("Chrome on Windows");
        assertThat(savedToken.getIsRevoked()).isFalse();
        assertThat(savedToken.getExpiresAt()).isAfter(LocalDateTime.now());
    }

    @Test
    void login_whenValidEmail_fallsBackToEmailLookupAndSucceeds() {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("alice@example.com");
        request.setPassword("secret123");

        Authentication auth = mock(Authentication.class);
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice@example.com")).thenReturn(Optional.empty());
        when(usersRepository.findByEmailAndDeletedAtIsNull("alice@example.com")).thenReturn(Optional.of(activeUser));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(jwtUtils.generateJwtToken(auth)).thenReturn("jwt-access-token");

        AuthResponse response = authService.login(request, "10.0.0.1", "Safari", "iPhone");

        assertThat(response.getAccessToken()).isEqualTo("jwt-access-token");
        assertThat(response.getUser().getEmail()).isEqualTo("alice@example.com");
        verify(refreshTokensRepository).save(any(RefreshTokens.class));
    }

    @Test
    void login_whenUserNotFound_throwsBadCredentialsException() {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("unknown");
        request.setPassword("secret123");

        when(usersRepository.findByUsernameAndDeletedAtIsNull("unknown")).thenReturn(Optional.empty());
        when(usersRepository.findByEmailAndDeletedAtIsNull("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request, "127.0.0.1", "UA", "Device"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Username or password is not correct");

        verifyNoInteractions(authenticationManager, jwtUtils, refreshTokensRepository);
    }

    @Test
    void login_whenUserDisabled_throwsUserDisabledException() {
        activeUser.setIsActive(false);
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("alice");
        request.setPassword("secret123");

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(activeUser));

        assertThatThrownBy(() -> authService.login(request, "127.0.0.1", "UA", "Device"))
                .isInstanceOf(UserDisabledException.class)
                .hasMessageContaining("disabled");

        verifyNoInteractions(authenticationManager, jwtUtils, refreshTokensRepository);
    }

    @Test
    void login_whenWrongPassword_throwsBadCredentialsException() {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("alice");
        request.setPassword("wrong-password");

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(activeUser));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request, "127.0.0.1", "UA", "Device"))
                .isInstanceOf(BadCredentialsException.class);

        verify(usersRepository, never()).save(any());
        verifyNoInteractions(jwtUtils, refreshTokensRepository);
    }

    // ==================== refreshToken ====================

    @Test
    void refreshToken_whenValid_rotatesTokenAndReturnsNewAuthResponse() {
        RefreshTokens existingToken = RefreshTokens.builder()
                .id(10L)
                .user(activeUser)
                .token("old-refresh-token")
                .expiresAt(LocalDateTime.now().plusHours(2))
                .isRevoked(false)
                .build();

        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("old-refresh-token");

        when(refreshTokensRepository.findByTokenAndIsRevokedFalse("old-refresh-token"))
                .thenReturn(Optional.of(existingToken));
        when(jwtUtils.generateJwtTokenFromUsername("alice")).thenReturn("new-jwt-access");

        AuthResponse response = authService.refreshToken(request, "192.168.1.10", "Chrome", "MacBook");

        assertThat(response.getAccessToken()).isEqualTo("new-jwt-access");
        assertThat(response.getRefreshToken()).isNotBlank().isNotEqualTo("old-refresh-token");
        assertThat(response.getUser().getUsername()).isEqualTo("alice");

        verify(refreshTokensRepository).delete(existingToken);

        ArgumentCaptor<RefreshTokens> newTokenCaptor = ArgumentCaptor.forClass(RefreshTokens.class);
        verify(refreshTokensRepository).save(newTokenCaptor.capture());
        RefreshTokens savedNew = newTokenCaptor.getValue();
        assertThat(savedNew.getToken()).isEqualTo(response.getRefreshToken());
        assertThat(savedNew.getIpAddress()).isEqualTo("192.168.1.10");
        assertThat(savedNew.getUserAgent()).isEqualTo("Chrome");
        assertThat(savedNew.getDeviceName()).isEqualTo("MacBook");
        assertThat(savedNew.getIsRevoked()).isFalse();
    }

    @Test
    void refreshToken_whenNotFoundOrRevoked_throwsTokenRefreshException() {
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("revoked-token");

        when(refreshTokensRepository.findByTokenAndIsRevokedFalse("revoked-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refreshToken(request, "127.0.0.1", "UA", "Device"))
                .isInstanceOf(TokenRefreshException.class)
                .hasMessageContaining("Refresh token not found or revoked");

        verify(refreshTokensRepository, never()).save(any());
        verifyNoInteractions(jwtUtils);
    }

    @Test
    void refreshToken_whenExpired_deletesTokenAndThrowsTokenRefreshException() {
        RefreshTokens expiredToken = RefreshTokens.builder()
                .id(11L)
                .user(activeUser)
                .token("expired-token")
                .expiresAt(LocalDateTime.now().minusMinutes(5))
                .isRevoked(false)
                .build();

        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("expired-token");

        when(refreshTokensRepository.findByTokenAndIsRevokedFalse("expired-token"))
                .thenReturn(Optional.of(expiredToken));

        assertThatThrownBy(() -> authService.refreshToken(request, "127.0.0.1", "UA", "Device"))
                .isInstanceOf(TokenRefreshException.class)
                .hasMessageContaining("expired");

        verify(refreshTokensRepository).delete(expiredToken);
        verify(refreshTokensRepository, never()).save(any());
        verifyNoInteractions(jwtUtils);
    }

    @Test
    void refreshToken_whenUserDisabled_deletesTokenAndThrowsUserDisabledException() {
        activeUser.setIsActive(false);
        RefreshTokens token = RefreshTokens.builder()
                .id(12L)
                .user(activeUser)
                .token("valid-token")
                .expiresAt(LocalDateTime.now().plusHours(1))
                .isRevoked(false)
                .build();

        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("valid-token");

        when(refreshTokensRepository.findByTokenAndIsRevokedFalse("valid-token")).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.refreshToken(request, "127.0.0.1", "UA", "Device"))
                .isInstanceOf(UserDisabledException.class);

        verify(refreshTokensRepository).delete(token);
        verify(refreshTokensRepository, never()).save(any());
    }

    @Test
    void refreshToken_whenUserSoftDeleted_deletesTokenAndThrowsUserDisabledException() {
        activeUser.setDeletedAt(LocalDateTime.now().minusDays(1));
        RefreshTokens token = RefreshTokens.builder()
                .id(13L)
                .user(activeUser)
                .token("valid-token")
                .expiresAt(LocalDateTime.now().plusHours(1))
                .isRevoked(false)
                .build();

        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("valid-token");

        when(refreshTokensRepository.findByTokenAndIsRevokedFalse("valid-token")).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.refreshToken(request, "127.0.0.1", "UA", "Device"))
                .isInstanceOf(UserDisabledException.class);

        verify(refreshTokensRepository).delete(token);
        verify(refreshTokensRepository, never()).save(any());
    }

    // ==================== logout ====================

    @Test
    void logout_whenTokenExists_deletesToken() {
        RefreshTokens token = RefreshTokens.builder().id(14L).token("some-token").build();
        when(refreshTokensRepository.findByToken("some-token")).thenReturn(Optional.of(token));

        authService.logout("some-token");

        verify(refreshTokensRepository).delete(token);
    }

    @Test
    void logout_whenTokenDoesNotExist_doesNothing() {
        when(refreshTokensRepository.findByToken("missing-token")).thenReturn(Optional.empty());

        authService.logout("missing-token");

        verify(refreshTokensRepository, never()).delete(any());
    }

    // ==================== getActiveSessions ====================

    @Test
    void getActiveSessions_whenUserExists_returnsMappedSessions() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 11, 20, 10, 0);
        LocalDateTime expiresAt = LocalDateTime.of(2026, 12, 20, 10, 0);
        RefreshTokens session = RefreshTokens.builder()
                .id(50L)
                .user(activeUser)
                .token("tok-1")
                .deviceName("Pixel 9")
                .userAgent("Android")
                .ipAddress("192.168.0.5")
                .createdAt(createdAt)
                .expiresAt(expiresAt)
                .isRevoked(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(activeUser));
        when(refreshTokensRepository.findByUserIdAndIsRevokedFalseAndExpiresAtAfter(eq(1L), any(LocalDateTime.class)))
                .thenReturn(List.of(session));

        List<SessionResponse> result = authService.getActiveSessions("alice");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(50L);
        assertThat(result.get(0).getDeviceName()).isEqualTo("Pixel 9");
        assertThat(result.get(0).getUserAgent()).isEqualTo("Android");
        assertThat(result.get(0).getIpAddress()).isEqualTo("192.168.0.5");
        assertThat(result.get(0).getCreatedAt()).isEqualTo(createdAt);
        assertThat(result.get(0).getExpiresAt()).isEqualTo(expiresAt);
    }

    @Test
    void getActiveSessions_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.getActiveSessions("missing"))
                .isInstanceOf(UsernameNotFoundException.class);

        verifyNoInteractions(refreshTokensRepository);
    }

    // ==================== revokeSession ====================

    @Test
    void revokeSession_whenOwnedByUser_deletesSession() {
        RefreshTokens session = RefreshTokens.builder()
                .id(50L)
                .user(activeUser)
                .token("tok-1")
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(activeUser));
        when(refreshTokensRepository.findById(50L)).thenReturn(Optional.of(session));

        authService.revokeSession("alice", 50L);

        verify(refreshTokensRepository).delete(session);
    }

    @Test
    void revokeSession_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.revokeSession("missing", 50L))
                .isInstanceOf(UsernameNotFoundException.class);

        verifyNoInteractions(refreshTokensRepository);
    }

    @Test
    void revokeSession_whenSessionNotFound_throwsResourceNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(activeUser));
        when(refreshTokensRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.revokeSession("alice", 999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Session not found with id: 999");

        verify(refreshTokensRepository, never()).delete(any());
    }

    @Test
    void revokeSession_whenSessionBelongsToAnotherUser_throwsResourceNotFoundException() {
        Users otherUser = Users.builder().id(2L).username("bob").build();
        RefreshTokens otherSession = RefreshTokens.builder()
                .id(60L)
                .user(otherUser)
                .token("bob-token")
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(activeUser));
        when(refreshTokensRepository.findById(60L)).thenReturn(Optional.of(otherSession));

        assertThatThrownBy(() -> authService.revokeSession("alice", 60L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Session not found with id: 60");

        verify(refreshTokensRepository, never()).delete(any());
    }
}
