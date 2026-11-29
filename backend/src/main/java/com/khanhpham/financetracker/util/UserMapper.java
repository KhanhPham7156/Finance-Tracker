package com.khanhpham.financetracker.util;

import com.khanhpham.financetracker.dto.response.UserResponse;
import com.khanhpham.financetracker.model.Users;

public class UserMapper {

    private UserMapper() {
        // Utility class, prevent instantiation
    }

    public static UserResponse mapToUserResponse(Users user) {
        if (user == null) {
            return null;
        }
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .avatarUrl(user.getAvatarUrl())
                .defaultCurrency(user.getDefaultCurrency())
                .language(user.getLanguage())
                .timezone(user.getTimezone())
                .role(user.getRole() != null ? user.getRole().name() : null)
                .emailVerified(user.getEmailVerified())
                .isActive(user.getIsActive())
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
