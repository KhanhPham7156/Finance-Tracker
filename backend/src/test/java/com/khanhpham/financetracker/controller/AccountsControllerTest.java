package com.khanhpham.financetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.request.CreateAccountRequest;
import com.khanhpham.financetracker.dto.request.UpdateAccountRequest;
import com.khanhpham.financetracker.dto.response.AccountResponse;
import com.khanhpham.financetracker.exception.AccountAlreadyExistsException;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.model.enums.AccountType;
import com.khanhpham.financetracker.security.AuthEntryPointJwt;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.security.UserDetailsServiceImpl;
import com.khanhpham.financetracker.service.AccountsService;
import com.khanhpham.financetracker.service.RateLimiterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AccountsController.class)
@Import({
        SecurityConfig.class,
        AuthEntryPointJwt.class,
        JwtAuthenticationFilter.class,
        RateLimitingFilter.class,
        GlobalExceptionHandler.class
})
class AccountsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountsService accountsService;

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

    private AccountResponse sampleAccount() {
        return AccountResponse.builder()
                .id(10L)
                .userId(1L)
                .name("Main Wallet")
                .type(AccountType.CASH)
                .currencyCode("VND")
                .initialBalance(new BigDecimal("1000000.00"))
                .currentBalance(new BigDecimal("1250000.00"))
                .icon("wallet")
                .color("#00FF00")
                .isActive(true)
                .build();
    }

    // ==================== POST /api/v1/accounts ====================

    @Test
    @WithMockUser(username = "alice")
    void createAccount_whenValid_returns201Created() throws Exception {
        CreateAccountRequest request = CreateAccountRequest.builder()
                .name("Main Wallet")
                .type(AccountType.CASH)
                .currencyCode("VND")
                .initialBalance(new BigDecimal("1000000.00"))
                .build();

        when(accountsService.createAccount(eq("alice"), any(CreateAccountRequest.class)))
                .thenReturn(sampleAccount());

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Main Wallet"))
                .andExpect(jsonPath("$.type").value("CASH"))
                .andExpect(jsonPath("$.initialBalance").value(1000000.00))
                .andExpect(jsonPath("$.currentBalance").value(1250000.00));
    }

    @Test
    @WithMockUser(username = "alice")
    void createAccount_whenNegativeBalanceAndMissingFields_returns400() throws Exception {
        CreateAccountRequest request = CreateAccountRequest.builder()
                .name("")
                .type(null)
                .currencyCode("US")
                .initialBalance(new BigDecimal("-50.00"))
                .build();

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.type").exists())
                .andExpect(jsonPath("$.details.currencyCode").exists())
                .andExpect(jsonPath("$.details.initialBalance").exists());

        verifyNoInteractions(accountsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void createAccount_whenInvalidAccountTypeEnum_returns400() throws Exception {
        String body = """
                {
                  "name": "Crypto",
                  "type": "INVALID_TYPE",
                  "initialBalance": 100.00
                }
                """;

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(accountsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void createAccount_whenDuplicateName_returns409() throws Exception {
        CreateAccountRequest request = CreateAccountRequest.builder()
                .name("Main Wallet")
                .type(AccountType.CASH)
                .initialBalance(BigDecimal.ZERO)
                .build();

        when(accountsService.createAccount(eq("alice"), any(CreateAccountRequest.class)))
                .thenThrow(new AccountAlreadyExistsException("Account with name 'Main Wallet' already exists"));

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Account with name 'Main Wallet' already exists"));
    }

    @Test
    void createAccount_whenUnauthenticated_returns401() throws Exception {
        CreateAccountRequest request = CreateAccountRequest.builder()
                .name("Cash")
                .type(AccountType.CASH)
                .initialBalance(BigDecimal.ZERO)
                .build();

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(accountsService);
    }

    // ==================== GET /api/v1/accounts ====================

    @Test
    @WithMockUser(username = "alice")
    void getAllAccounts_whenAuthenticated_returns200WithList() throws Exception {
        when(accountsService.getAllAccounts("alice")).thenReturn(List.of(sampleAccount()));

        mockMvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].name").value("Main Wallet"))
                .andExpect(jsonPath("$[0].type").value("CASH"));
    }

    @Test
    void getAllAccounts_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(accountsService);
    }

    // ==================== GET /api/v1/accounts/{id} ====================

    @Test
    @WithMockUser(username = "alice")
    void getAccountById_whenExists_returns200() throws Exception {
        when(accountsService.getAccountById("alice", 10L)).thenReturn(sampleAccount());

        mockMvc.perform(get("/api/v1/accounts/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Main Wallet"));
    }

    @Test
    @WithMockUser(username = "alice")
    void getAccountById_whenNotFoundOrOtherUser_returns404() throws Exception {
        when(accountsService.getAccountById("alice", 999L))
                .thenThrow(new AccountNotFoundException("Account not found with id: 999"));

        mockMvc.perform(get("/api/v1/accounts/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Account not found with id: 999"));
    }

    @Test
    @WithMockUser(username = "alice")
    void getAccountById_whenInvalidId_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(accountsService);
    }

    // ==================== PATCH /api/v1/accounts/{id} ====================

    @Test
    @WithMockUser(username = "alice")
    void updateAccount_whenValid_returns200() throws Exception {
        UpdateAccountRequest request = UpdateAccountRequest.builder()
                .name("Updated Wallet")
                .type(AccountType.BANK)
                .currencyCode("USD")
                .build();

        AccountResponse updated = sampleAccount();
        updated.setName("Updated Wallet");
        updated.setType(AccountType.BANK);
        updated.setCurrencyCode("USD");

        when(accountsService.updateAccount(eq("alice"), eq(10L), any(UpdateAccountRequest.class)))
                .thenReturn(updated);

        mockMvc.perform(patch("/api/v1/accounts/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Wallet"))
                .andExpect(jsonPath("$.type").value("BANK"))
                .andExpect(jsonPath("$.currencyCode").value("USD"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateAccount_whenInvalidCurrencyCode_returns400() throws Exception {
        UpdateAccountRequest request = UpdateAccountRequest.builder()
                .currencyCode("INVALID")
                .build();

        mockMvc.perform(patch("/api/v1/accounts/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.currencyCode").exists());

        verifyNoInteractions(accountsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateAccount_whenDuplicateName_returns409() throws Exception {
        UpdateAccountRequest request = UpdateAccountRequest.builder().name("Existing").build();

        when(accountsService.updateAccount(eq("alice"), eq(10L), any(UpdateAccountRequest.class)))
                .thenThrow(new AccountAlreadyExistsException("Account with name 'Existing' already exists"));

        mockMvc.perform(patch("/api/v1/accounts/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateAccount_whenNotFound_returns404() throws Exception {
        UpdateAccountRequest request = UpdateAccountRequest.builder().name("Updated").build();

        when(accountsService.updateAccount(eq("alice"), eq(999L), any(UpdateAccountRequest.class)))
                .thenThrow(new AccountNotFoundException("Account not found with id: 999"));

        mockMvc.perform(patch("/api/v1/accounts/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ==================== DELETE /api/v1/accounts/{id} ====================

    @Test
    @WithMockUser(username = "alice")
    void deleteAccount_whenExists_returns204NoContent() throws Exception {
        doNothing().when(accountsService).deleteAccount("alice", 10L);

        mockMvc.perform(delete("/api/v1/accounts/10"))
                .andExpect(status().isNoContent());

        verify(accountsService).deleteAccount("alice", 10L);
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteAccount_whenNotFound_returns404() throws Exception {
        doThrow(new AccountNotFoundException("Account not found with id: 999"))
                .when(accountsService).deleteAccount("alice", 999L);

        mockMvc.perform(delete("/api/v1/accounts/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteAccount_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(delete("/api/v1/accounts/10"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(accountsService);
    }
}
