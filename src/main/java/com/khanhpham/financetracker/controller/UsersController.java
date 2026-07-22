package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.response.UserResponse;
import com.khanhpham.financetracker.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UsersController {

    private final UserService userService;

    @Autowired
    public UsersController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(Authentication authentication) {
        String username = (authentication != null) ? authentication.getName() 
                : SecurityContextHolder.getContext().getAuthentication().getName();
        UserResponse response = userService.getCurrentUser(username);
        return ResponseEntity.ok(response);
    }
}
