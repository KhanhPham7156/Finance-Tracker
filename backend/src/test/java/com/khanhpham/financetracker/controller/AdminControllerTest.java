package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.response.AccountResponse;
import com.khanhpham.financetracker.dto.response.UserResponse;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.model.enums.AccountType;
import com.khanhpham.financetracker.security.AuthEntryPointJwt;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.security.UserDetailsServiceImpl;
import com.khanhpham.financetracker.service.AdminService;
import com.khanhpham.financetracker.service.RateLimiterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminController.class)
@Import({
        SecurityConfig.class,
        AuthEntryPointJwt.class,
        JwtAuthenticationFilter.class,
        RateLimitingFilter.class,
        GlobalExceptionHandler.class
})
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminService adminService;

    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    @MockitoBean
    private JwtUtils jwtUtils;

    @MockitoBean
    private RateLimiterService rateLimiterService;

    @BeforeEach
    void setUp() {
        when(rateLimiterService.isEnabled()).thenReturn(false);
    }

    // ==================== GET /api/v1/admin/users ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void getAllUsers_asAdmin_returns200WithUserList() throws Exception {
        UserResponse user = UserResponse.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .role("USER")
                .isActive(true)
                .build();

        when(adminService.getAllUsers()).thenReturn(List.of(user));

        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].username").value("alice"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void getAllUsers_asRegularUser_returns403Forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(adminService);
    }

    @Test
    void getAllUsers_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(adminService);
    }

    // ==================== PUT /api/v1/admin/users/{id}/disable ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void disableUser_asAdmin_returns200() throws Exception {
        doNothing().when(adminService).disableUser(1L);

        mockMvc.perform(put("/api/v1/admin/users/1/disable"))
                .andExpect(status().isOk());

        verify(adminService).disableUser(1L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void disableUser_whenNotFound_returns404() throws Exception {
        doThrow(new UsernameNotFoundException("User not found with id: 99"))
                .when(adminService).disableUser(99L);

        mockMvc.perform(put("/api/v1/admin/users/99/disable"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void disableUser_asRegularUser_returns403() throws Exception {
        mockMvc.perform(put("/api/v1/admin/users/1/disable"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminService);
    }

    // ==================== PUT /api/v1/admin/users/{id}/enable ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void enableUser_asAdmin_returns200() throws Exception {
        doNothing().when(adminService).enableUser(1L);

        mockMvc.perform(put("/api/v1/admin/users/1/enable"))
                .andExpect(status().isOk());

        verify(adminService).enableUser(1L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void enableUser_whenNotFound_returns404() throws Exception {
        doThrow(new UsernameNotFoundException("User not found with id: 99"))
                .when(adminService).enableUser(99L);

        mockMvc.perform(put("/api/v1/admin/users/99/enable"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ==================== DELETE /api/v1/admin/users/{id} ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deleteUser_asAdmin_returns200() throws Exception {
        doNothing().when(adminService).deleteUser(1L);

        mockMvc.perform(delete("/api/v1/admin/users/1"))
                .andExpect(status().isOk());

        verify(adminService).deleteUser(1L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deleteUser_whenNotFound_returns404() throws Exception {
        doThrow(new UsernameNotFoundException("User not found with id: 99"))
                .when(adminService).deleteUser(99L);

        mockMvc.perform(delete("/api/v1/admin/users/99"))
                .andExpect(status().isNotFound());
    }

    // ==================== PUT /api/v1/admin/users/{id}/restore ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void restoreUser_asAdmin_returns200() throws Exception {
        doNothing().when(adminService).restoreUser(1L);

        mockMvc.perform(put("/api/v1/admin/users/1/restore"))
                .andExpect(status().isOk());

        verify(adminService).restoreUser(1L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void restoreUser_whenNotFound_returns404() throws Exception {
        doThrow(new UsernameNotFoundException("User not found with id: 99"))
                .when(adminService).restoreUser(99L);

        mockMvc.perform(put("/api/v1/admin/users/99/restore"))
                .andExpect(status().isNotFound());
    }

    // ==================== GET /api/v1/admin/accounts ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void getAllAccounts_asAdminWithFilters_returns200() throws Exception {
        AccountResponse account = AccountResponse.builder()
                .id(10L)
                .userId(1L)
                .name("Main Wallet")
                .type(AccountType.CASH)
                .currencyCode("VND")
                .currentBalance(new BigDecimal("1000.00"))
                .build();

        when(adminService.getAllAccounts(1L, true)).thenReturn(List.of(account));

        mockMvc.perform(get("/api/v1/admin/accounts")
                        .param("userId", "1")
                        .param("includeDeleted", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].name").value("Main Wallet"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void getAllAccounts_whenUserNotFound_returns404() throws Exception {
        when(adminService.getAllAccounts(99L, false))
                .thenThrow(new UsernameNotFoundException("User not found with id: 99"));

        mockMvc.perform(get("/api/v1/admin/accounts").param("userId", "99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void getAllAccounts_asRegularUser_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/accounts"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminService);
    }

    // ==================== PUT /api/v1/admin/accounts/{id}/restore ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void restoreAccount_asAdmin_returns200() throws Exception {
        doNothing().when(adminService).restoreAccount(10L);

        mockMvc.perform(put("/api/v1/admin/accounts/10/restore"))
                .andExpect(status().isOk());

        verify(adminService).restoreAccount(10L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void restoreAccount_whenNotFound_returns404() throws Exception {
        doThrow(new AccountNotFoundException("Account not found with id: 999"))
                .when(adminService).restoreAccount(999L);

        mockMvc.perform(put("/api/v1/admin/accounts/999/restore"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void restoreAccount_asRegularUser_returns403() throws Exception {
        mockMvc.perform(put("/api/v1/admin/accounts/10/restore"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminService);
    }
}
