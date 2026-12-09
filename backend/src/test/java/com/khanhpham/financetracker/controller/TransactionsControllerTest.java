package com.khanhpham.financetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.request.TransactionFilterRequest;
import com.khanhpham.financetracker.dto.request.UpdateTransactionRequest;
import com.khanhpham.financetracker.dto.response.TransactionResponse;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.exception.TransactionNotFoundException;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.model.enums.UserRole;
import com.khanhpham.financetracker.security.AuthEntryPointJwt;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.security.UserDetailsImpl;
import com.khanhpham.financetracker.security.UserDetailsServiceImpl;
import com.khanhpham.financetracker.service.RateLimiterService;
import com.khanhpham.financetracker.service.TransactionsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TransactionsController.class)
@Import({
        SecurityConfig.class,
        AuthEntryPointJwt.class,
        JwtAuthenticationFilter.class,
        RateLimitingFilter.class,
        GlobalExceptionHandler.class
})
class TransactionsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionsService transactionsService;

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

    private UpdateTransactionRequest validRequest() {
        return UpdateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .receiptId(30L)
                .amount(new BigDecimal("199.95"))
                .currencyCode("USD")
                .merchant("Coffee Shop")
                .location("District 1")
                .description("Morning coffee")
                .transactionDate(LocalDate.of(2026, 11, 25))
                .build();
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenValid_returns200WithTransactionResponse() throws Exception {
        TransactionResponse response = TransactionResponse.builder()
                .id(100L)
                .userId(1L)
                .accountId(10L)
                .accountName("Main Wallet")
                .categoryId(20L)
                .categoryName("Food")
                .categoryType(CategoryType.EXPENSE)
                .receiptId(30L)
                .amount(new BigDecimal("199.95"))
                .currencyCode("USD")
                .merchant("Coffee Shop")
                .location("District 1")
                .description("Morning coffee")
                .transactionDate(LocalDate.of(2026, 11, 25))
                .build();

        when(transactionsService.updateTransaction(eq("alice"), eq(100L), any(UpdateTransactionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.accountId").value(10))
                .andExpect(jsonPath("$.categoryId").value(20))
                .andExpect(jsonPath("$.categoryType").value("EXPENSE"))
                .andExpect(jsonPath("$.amount").value(199.95))
                .andExpect(jsonPath("$.currencyCode").value("USD"))
                .andExpect(jsonPath("$.merchant").value("Coffee Shop"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenMissingCategoryId_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setCategoryId(null);

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.categoryId").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenMissingAmount_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setAmount(null);

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.amount").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenAmountNotPositive_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setAmount(new BigDecimal("0.00"));

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.amount").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenInvalidCurrencyCode_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setCurrencyCode("US");

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.currencyCode").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenBlankCurrencyCode_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setCurrencyCode("   ");

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.currencyCode").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenWhitespacePaddedCurrencyCode_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setCurrencyCode(" us");

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.currencyCode").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenBothSidesSpacePaddedCurrencyCode_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setCurrencyCode(" v ");

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.currencyCode").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenNumericCurrencyCode_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setCurrencyCode("123");

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.currencyCode").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenTooLongCurrencyCode_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setCurrencyCode("USDD");

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.currencyCode").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenAmountHasMoreThanTwoDecimals_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setAmount(new BigDecimal("10.009"));

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.amount").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenAmountExceedsNumericPrecision_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setAmount(new BigDecimal("99999999999999999.99"));

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.amount").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenNullCurrencyCode_returns200() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setCurrencyCode(null);
        TransactionResponse response = TransactionResponse.builder()
                .id(100L)
                .userId(1L)
                .accountId(10L)
                .categoryId(20L)
                .categoryType(CategoryType.EXPENSE)
                .amount(new BigDecimal("199.95"))
                .currencyCode("VND")
                .transactionDate(LocalDate.of(2026, 11, 25))
                .build();
        when(transactionsService.updateTransaction(eq("alice"), eq(100L), any(UpdateTransactionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currencyCode").value("VND"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenOversizedMerchant_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setMerchant("M".repeat(256));

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.merchant").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenOversizedLocation_returns400() throws Exception {
        UpdateTransactionRequest request = validRequest();
        request.setLocation("L".repeat(256));

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.location").exists());

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenMalformedJson_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenMalformedIdPathVariable_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/transactions/abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenAccountIdChangeAttempt_returns400() throws Exception {
        when(transactionsService.updateTransaction(eq("alice"), eq(100L), any(UpdateTransactionRequest.class)))
                .thenThrow(new IllegalArgumentException("Cannot change account of an existing transaction"));

        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Cannot change account of an existing transaction"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenTransactionNotFound_returns404() throws Exception {
        when(transactionsService.updateTransaction(eq("alice"), eq(999L), any(UpdateTransactionRequest.class)))
                .thenThrow(new TransactionNotFoundException("Transaction not found with id: 999"));

        mockMvc.perform(put("/api/v1/transactions/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Transaction not found with id: 999"));
    }

    @Test
    void updateTransaction_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(put("/api/v1/transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(transactionsService);
    }

    @Test
    void updateTransaction_whenUserDisabled_returns403() throws Exception {
        Users disabledUser = Users.builder()
                .id(5L)
                .username("disabled")
                .email("disabled@example.com")
                .password("encoded")
                .role(UserRole.USER)
                .isActive(false)
                .build();
        when(jwtUtils.validateJwtToken("disabled-token")).thenReturn(true);
        when(jwtUtils.getUsernameFromJwtToken("disabled-token")).thenReturn("disabled");
        when(userDetailsService.loadUserByUsername("disabled")).thenReturn(UserDetailsImpl.build(disabledUser));

        mockMvc.perform(put("/api/v1/transactions/100")
                        .header("Authorization", "Bearer disabled-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteTransaction_whenValid_returns204NoContent() throws Exception {
        doNothing().when(transactionsService).deleteTransaction("alice", 100L);

        mockMvc.perform(delete("/api/v1/transactions/100"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(transactionsService).deleteTransaction("alice", 100L);
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteTransaction_whenMalformedIdPathVariable_returns400() throws Exception {
        mockMvc.perform(delete("/api/v1/transactions/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteTransaction_whenTransactionNotFound_returns404() throws Exception {
        doThrow(new TransactionNotFoundException("Transaction not found with id: 999"))
                .when(transactionsService).deleteTransaction("alice", 999L);

        mockMvc.perform(delete("/api/v1/transactions/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Transaction not found with id: 999"));
    }

    @Test
    void deleteTransaction_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(delete("/api/v1/transactions/100"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(transactionsService);
    }

    @Test
    void deleteTransaction_whenUserDisabled_returns403() throws Exception {
        Users disabledUser = Users.builder()
                .id(5L)
                .username("disabled")
                .email("disabled@example.com")
                .password("encoded")
                .role(UserRole.USER)
                .isActive(false)
                .build();
        when(jwtUtils.validateJwtToken("disabled-token")).thenReturn(true);
        when(jwtUtils.getUsernameFromJwtToken("disabled-token")).thenReturn("disabled");
        when(userDetailsService.loadUserByUsername("disabled")).thenReturn(UserDetailsImpl.build(disabledUser));

        mockMvc.perform(delete("/api/v1/transactions/100")
                        .header("Authorization", "Bearer disabled-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateTransaction_whenMissingIdPath_returns405() throws Exception {
        mockMvc.perform(put("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteTransaction_whenMissingIdPath_returns405() throws Exception {
        mockMvc.perform(delete("/api/v1/transactions"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        verifyNoInteractions(transactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void getTransactions_whenValidFilters_returns200WithPageResponse() throws Exception {
        TransactionResponse item = TransactionResponse.builder()
                .id(100L)
                .userId(1L)
                .accountId(10L)
                .accountName("Main Wallet")
                .categoryId(20L)
                .categoryName("Food & Dining")
                .categoryType(CategoryType.EXPENSE)
                .amount(new BigDecimal("199.95"))
                .currencyCode("USD")
                .merchant("Coffee Shop")
                .transactionDate(LocalDate.of(2026, 11, 25))
                .build();

        when(transactionsService.getTransactions(eq("alice"), any(TransactionFilterRequest.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/v1/transactions")
                        .param("startDate", "2026-11-01")
                        .param("endDate", "2026-11-30")
                        .param("accountId", "10")
                        .param("categoryId", "20")
                        .param("type", "EXPENSE")
                        .param("minAmount", "10.00")
                        .param("maxAmount", "500.00")
                        .param("search", "coffee")
                        .param("page", "0")
                        .param("size", "20")
                        .param("sortBy", "transactionDate")
                        .param("sortDir", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(100))
                .andExpect(jsonPath("$.content[0].merchant").value("Coffee Shop"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(transactionsService).getTransactions(eq("alice"), any(TransactionFilterRequest.class));
    }

    @Test
    @WithMockUser(username = "alice")
    void getTransactions_whenInvalidFilterThrowsIllegalArgument_returns400() throws Exception {
        when(transactionsService.getTransactions(eq("alice"), any(TransactionFilterRequest.class)))
                .thenThrow(new IllegalArgumentException("startDate must not be after endDate"));

        mockMvc.perform(get("/api/v1/transactions")
                        .param("startDate", "2026-12-10")
                        .param("endDate", "2026-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("startDate must not be after endDate"));
    }

    @Test
    void getTransactions_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/transactions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(transactionsService);
    }
}
