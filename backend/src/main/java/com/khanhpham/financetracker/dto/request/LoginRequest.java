package com.khanhpham.financetracker.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank(message = "Username or Email can not be blank")
    private String usernameOrEmail;

    @NotBlank(message = "Password can not be blank")
    private String password;
}
