package com.khanhpham.financetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.request.ChangePasswordRequest;
import com.khanhpham.financetracker.dto.request.UserUpdateRequest;
import com.khanhpham.financetracker.dto.response.UserResponse;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.security.AuthEntryPointJwt;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.security.UserDetailsServiceImpl;
import com.khanhpham.financetracker.service.RateLimiterService;
import com.khanhpham.financetracker.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UsersController.class)
@Import({
        SecurityConfig.class,
        AuthEntryPointJwt.class,
        JwtAuthenticationFilter.class,
        RateLimitingFilter.class,
        GlobalExceptionHandler.class
})
class UsersControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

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
                .phoneNumber("0901234567")
                .defaultCurrency("VND")
                .language("vi")
                .timezone("Asia/Ho_Chi_Minh")
                .role("USER")
                .isActive(true)
                .build();
    }

    // ==================== GET /api/v1/users/me ====================

    @Test
    @WithMockUser(username = "alice")
    void getCurrentUser_whenAuthenticated_returns200() throws Exception {
        when(userService.getCurrentUser("alice")).thenReturn(sampleUserResponse());

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.fullName").value("Alice Nguyen"));
    }

    @Test
    void getCurrentUser_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(username = "ghost")
    void getCurrentUser_whenUserNotFound_returns404() throws Exception {
        when(userService.getCurrentUser("ghost"))
                .thenThrow(new UsernameNotFoundException("User not found with username: ghost"));

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ==================== PATCH /api/v1/users/me ====================

    @Test
    @WithMockUser(username = "alice")
    void updateCurrentUser_whenValid_returns200() throws Exception {
        UserUpdateRequest request = UserUpdateRequest.builder()
                .fullName("Alice Updated")
                .defaultCurrency("USD")
                .language("en")
                .build();

        UserResponse updated = sampleUserResponse();
        updated.setFullName("Alice Updated");
        updated.setDefaultCurrency("USD");
        updated.setLanguage("en");

        when(userService.updateCurrentUser(eq("alice"), any(UserUpdateRequest.class))).thenReturn(updated);

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alice Updated"))
                .andExpect(jsonPath("$.defaultCurrency").value("USD"))
                .andExpect(jsonPath("$.language").value("en"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateCurrentUser_whenValidationFails_returns400() throws Exception {
        UserUpdateRequest request = UserUpdateRequest.builder()
                .phoneNumber("1".repeat(25))
                .defaultCurrency("TOOLONGCURRENCY")
                .build();

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.phoneNumber").exists())
                .andExpect(jsonPath("$.details.defaultCurrency").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void updateCurrentUser_whenUnauthenticated_returns401() throws Exception {
        UserUpdateRequest request = UserUpdateRequest.builder().fullName("Alice").build();

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(userService);
    }

    // ==================== PATCH /api/v1/users/me/change-password ====================

    @Test
    @WithMockUser(username = "alice")
    void changePassword_whenValid_returns200() throws Exception {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("oldPass123")
                .newPassword("newPass456")
                .confirmPassword("newPass456")
                .build();

        when(userService.changePassword(eq("alice"), any(ChangePasswordRequest.class)))
                .thenReturn(sampleUserResponse());

        mockMvc.perform(patch("/api/v1/users/me/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));
    }

    @Test
    @WithMockUser(username = "alice")
    void changePassword_whenValidationFails_returns400() throws Exception {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("")
                .newPassword("123")
                .confirmPassword("123")
                .build();

        mockMvc.perform(patch("/api/v1/users/me/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.currentPassword").exists())
                .andExpect(jsonPath("$.details.newPassword").exists());

        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(username = "alice")
    void changePassword_whenCurrentPasswordWrong_returns401() throws Exception {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("wrongPass123")
                .newPassword("newPass456")
                .confirmPassword("newPass456")
                .build();

        when(userService.changePassword(eq("alice"), any(ChangePasswordRequest.class)))
                .thenThrow(new BadCredentialsException("Current password is incorrect"));

        mockMvc.perform(patch("/api/v1/users/me/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(username = "alice")
    void changePassword_whenConfirmPasswordMismatch_returns400() throws Exception {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("oldPass123")
                .newPassword("newPass456")
                .confirmPassword("mismatch789")
                .build();

        when(userService.changePassword(eq("alice"), any(ChangePasswordRequest.class)))
                .thenThrow(new IllegalArgumentException("New password and confirm password do not match"));

        mockMvc.perform(patch("/api/v1/users/me/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("New password and confirm password do not match"));
    }

    @Test
    void changePassword_whenUnauthenticated_returns401() throws Exception {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("oldPass123")
                .newPassword("newPass456")
                .confirmPassword("newPass456")
                .build();

        mockMvc.perform(patch("/api/v1/users/me/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(userService);
    }
}
