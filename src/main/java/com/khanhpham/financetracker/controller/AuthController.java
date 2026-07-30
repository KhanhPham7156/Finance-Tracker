package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.request.LoginRequest;
import com.khanhpham.financetracker.dto.request.RegisterRequest;
import com.khanhpham.financetracker.dto.request.TokenRefreshRequest;
import com.khanhpham.financetracker.dto.response.AuthResponse;
import com.khanhpham.financetracker.dto.response.SessionResponse;
import com.khanhpham.financetracker.dto.response.UserResponse;
import com.khanhpham.financetracker.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    @Autowired
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse response = authService.register(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        String ipAddress = httpRequest.getRemoteAddr();
        String userAgent = httpRequest.getHeader("User-Agent");
        String deviceName = httpRequest.getHeader("X-Device-Name");
        if (deviceName == null) {
            deviceName = "Unknown Device";
        }

        AuthResponse response = authService.login(request, ipAddress, userAgent, deviceName);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refreshToken(@Valid @RequestBody TokenRefreshRequest request,
            HttpServletRequest httpRequest) {
        String ipAddress = httpRequest.getRemoteAddr();
        String userAgent = httpRequest.getHeader("User-Agent");
        String deviceName = httpRequest.getHeader("X-Device-Name");
        if (deviceName == null) {
            deviceName = "Unknown Device";
        }

        AuthResponse response = authService.refreshToken(request, ipAddress, userAgent, deviceName);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody TokenRefreshRequest request) {
        authService.logout(request.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<SessionResponse>> getActiveSessions(Authentication authentication) {
        String username = (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
        List<SessionResponse> sessions = authService.getActiveSessions(username);
        return ResponseEntity.ok(sessions);
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<Void> revokeSession(@PathVariable("id") Long id, Authentication authentication) {
        String username = (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
        authService.revokeSession(username, id);
        return ResponseEntity.noContent().build();
    }
}
