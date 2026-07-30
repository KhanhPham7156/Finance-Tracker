package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.response.SessionResponse;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.RefreshTokens;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.repository.RefreshTokensRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

    private Users testUser;
    private RefreshTokens testToken;

    @BeforeEach
    void setUp() {
        testUser = Users.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .isActive(true)
                .build();

        testToken = RefreshTokens.builder()
                .id(100L)
                .user(testUser)
                .token("sample-refresh-token")
                .deviceName("Chrome / Windows")
                .ipAddress("192.168.1.1")
                .userAgent("Mozilla/5.0")
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusDays(7))
                .isRevoked(false)
                .build();
    }

    @Test
    void getActiveSessions_Success() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(refreshTokensRepository.findByUserIdAndIsRevokedFalseAndExpiresAtAfter(eq(1L), any(LocalDateTime.class)))
                .thenReturn(List.of(testToken));

        List<SessionResponse> sessions = authService.getActiveSessions("testuser");

        assertNotNull(sessions);
        assertEquals(1, sessions.size());
        assertEquals(100L, sessions.get(0).getId());
        assertEquals("Chrome / Windows", sessions.get(0).getDeviceName());
        assertEquals("192.168.1.1", sessions.get(0).getIpAddress());
        assertEquals("Mozilla/5.0", sessions.get(0).getUserAgent());
    }

    @Test
    void getActiveSessions_UserNotFound() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> authService.getActiveSessions("unknown"));
    }
}
