package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.LoginRequest;
import com.khanhpham.financetracker.dto.request.RegisterRequest;
import com.khanhpham.financetracker.dto.request.TokenRefreshRequest;
import com.khanhpham.financetracker.dto.response.AuthResponse;
import com.khanhpham.financetracker.dto.response.SessionResponse;
import com.khanhpham.financetracker.dto.response.UserResponse;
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
import com.khanhpham.financetracker.service.AuthService;
import com.khanhpham.financetracker.util.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthServiceImpl implements AuthService {

        private final UsersRepository usersRepository;
        private final RefreshTokensRepository refreshTokensRepository;
        private final PasswordEncoder passwordEncoder;
        private final AuthenticationManager authenticationManager;
        private final JwtUtils jwtUtils;

        @Value("${app.jwt.refresh-expiration-ms}")
        private Long refreshExpirationMs;

        @Autowired
        public AuthServiceImpl(UsersRepository usersRepository,
                        RefreshTokensRepository refreshTokensRepository,
                        PasswordEncoder passwordEncoder,
                        AuthenticationManager authenticationManager,
                        JwtUtils jwtUtils) {
                this.usersRepository = usersRepository;
                this.refreshTokensRepository = refreshTokensRepository;
                this.passwordEncoder = passwordEncoder;
                this.authenticationManager = authenticationManager;
                this.jwtUtils = jwtUtils;
        }

        @Override
        @Transactional
        public UserResponse register(RegisterRequest request) {
                if (usersRepository.existsByUsernameAndDeletedAtIsNull(request.getUsername())) {
                        throw new UserAlreadyExistsException("Username already exists");
                }

                if (usersRepository.existsByEmailAndDeletedAtIsNull(request.getEmail())) {
                        throw new UserAlreadyExistsException("Email already exists");
                }

                Users user = Users.builder()
                                .username(request.getUsername())
                                .email(request.getEmail())
                                .password(passwordEncoder.encode(request.getPassword()))
                                .fullName(request.getFullName())
                                .phoneNumber(request.getPhoneNumber())
                                .defaultCurrency(request.getDefaultCurrency() != null ? request.getDefaultCurrency()
                                                : "VND")
                                .language(request.getLanguage() != null ? request.getLanguage() : "vi")
                                .timezone(request.getTimezone() != null ? request.getTimezone() : "Asia/Ho_Chi_Minh")
                                .role(UserRole.USER)
                                .emailVerified(false)
                                .isActive(true)
                                .build();

                Users savedUser = usersRepository.save(user);
                return UserMapper.mapToUserResponse(savedUser);
        }

        @Override
        @Transactional
        public AuthResponse login(LoginRequest request, String ipAddress, String userAgent, String deviceName) {
                Users user = usersRepository.findByUsernameAndDeletedAtIsNull(request.getUsernameOrEmail())
                                .or(() -> usersRepository.findByEmailAndDeletedAtIsNull(request.getUsernameOrEmail()))
                                .orElseThrow(() -> new BadCredentialsException("Username or password is not correct"));

                if (!Boolean.TRUE.equals(user.getIsActive())) {
                        throw new UserDisabledException(
                                        "Your account is disabled. Please contact admin for more information.");
                }

                Authentication authentication = authenticationManager.authenticate(
                                new UsernamePasswordAuthenticationToken(request.getUsernameOrEmail(),
                                                request.getPassword()));

                SecurityContextHolder.getContext().setAuthentication(authentication);

                user.setLastLoginAt(LocalDateTime.now());
                usersRepository.save(user);

                String accessToken = jwtUtils.generateJwtToken(authentication);

                String refreshTokenString = UUID.randomUUID().toString();
                RefreshTokens refreshToken = RefreshTokens.builder()
                                .user(user)
                                .token(refreshTokenString)
                                .ipAddress(ipAddress)
                                .userAgent(userAgent)
                                .deviceName(deviceName)
                                .expiresAt(LocalDateTime.now().plus(refreshExpirationMs, ChronoUnit.MILLIS))
                                .isRevoked(false)
                                .build();

                refreshTokensRepository.save(refreshToken);

                return AuthResponse.builder()
                                .accessToken(accessToken)
                                .refreshToken(refreshTokenString)
                                .user(UserMapper.mapToUserResponse(user))
                                .build();
        }

        @Override
        @Transactional
        public AuthResponse refreshToken(TokenRefreshRequest request, String ipAddress, String userAgent,
                        String deviceName) {
                String requestRefreshToken = request.getRefreshToken();

                RefreshTokens token = refreshTokensRepository.findByTokenAndIsRevokedFalse(requestRefreshToken)
                                .orElseThrow(() -> new TokenRefreshException(requestRefreshToken,
                                                "Refresh token not found or revoked"));

                if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
                        refreshTokensRepository.delete(token);
                        throw new TokenRefreshException(requestRefreshToken,
                                        "Refresh token expired. Please login again.");
                }

                Users user = token.getUser();
                if (!Boolean.TRUE.equals(user.getIsActive()) || user.getDeletedAt() != null) {
                        refreshTokensRepository.delete(token);
                        throw new UserDisabledException(
                                        "Your account is disabled. Please contact admin for more information.");
                }

                // Generate new tokens
                String accessToken = jwtUtils.generateJwtTokenFromUsername(user.getUsername());
                String newRefreshTokenString = UUID.randomUUID().toString();

                RefreshTokens newRefreshToken = RefreshTokens.builder()
                                .user(user)
                                .token(newRefreshTokenString)
                                .ipAddress(ipAddress)
                                .userAgent(userAgent)
                                .deviceName(deviceName)
                                .expiresAt(LocalDateTime.now().plus(refreshExpirationMs, ChronoUnit.MILLIS))
                                .isRevoked(false)
                                .build();

                // Delete old token and save new token
                refreshTokensRepository.delete(token);
                refreshTokensRepository.save(newRefreshToken);

                return AuthResponse.builder()
                                .accessToken(accessToken)
                                .refreshToken(newRefreshTokenString)
                                .user(UserMapper.mapToUserResponse(user))
                                .build();
        }

        @Override
        @Transactional
        public void logout(String refreshTokenString) {
                refreshTokensRepository.findByToken(refreshTokenString)
                                .ifPresent(refreshTokensRepository::delete);
        }

        @Override
        @Transactional(readOnly = true)
        public List<SessionResponse> getActiveSessions(String username) {
                Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

                List<RefreshTokens> activeTokens = refreshTokensRepository
                                .findByUserIdAndIsRevokedFalseAndExpiresAtAfter(user.getId(), LocalDateTime.now());

                return activeTokens.stream()
                                .map(token -> SessionResponse.builder()
                                                .id(token.getId())
                                                .deviceName(token.getDeviceName())
                                                .userAgent(token.getUserAgent())
                                                .ipAddress(token.getIpAddress())
                                                .createdAt(token.getCreatedAt())
                                                .expiresAt(token.getExpiresAt())
                                                .build())
                                .collect(Collectors.toList());
        }
}
