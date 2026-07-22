package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.response.UserResponse;

public interface UserService {
    UserResponse getCurrentUser(String username);
}
