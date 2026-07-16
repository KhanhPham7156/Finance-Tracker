package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.request.LoginRequest;
import com.khanhpham.financetracker.dto.request.RegisterRequest;
import com.khanhpham.financetracker.dto.request.TokenRefreshRequest;
import com.khanhpham.financetracker.dto.response.AuthResponse;
import com.khanhpham.financetracker.dto.response.UserResponse;

public interface AuthService {
    UserResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request, String ipAddress, String userAgent, String deviceName);
    AuthResponse refreshToken(TokenRefreshRequest request, String ipAddress, String userAgent, String deviceName);
    void logout(String refreshToken);
}
