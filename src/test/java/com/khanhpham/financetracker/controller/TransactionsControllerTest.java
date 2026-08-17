package com.khanhpham.financetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.khanhpham.financetracker.dto.request.CreateTransactionRequest;
import com.khanhpham.financetracker.dto.response.TransactionResponse;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.service.TransactionsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TransactionsControllerTest {

    @Mock
    private TransactionsService transactionsService;

    @InjectMocks
    private TransactionsController transactionsController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(transactionsController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        authentication = new UsernamePasswordAuthenticationToken("khanhpham", null);
    }

    @Test
    @DisplayName("POST /api/v1/transactions - Success returns 201 Created")
    void createTransaction_Success_Returns201() throws Exception {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("150000.00"))
                .currencyCode("VND")
                .merchant("Highlands Coffee")
                .location("Hanoi, VN")
                .description("Coffee with team")
                .transactionDate(LocalDate.of(2026, 8, 16))
                .build();

        TransactionResponse response = TransactionResponse.builder()
                .id(1L)
                .userId(1L)
                .accountId(10L)
                .accountName("Techcombank")
                .categoryId(20L)
                .categoryName("Food & Dining")
                .categoryType(CategoryType.EXPENSE)
                .amount(new BigDecimal("150000.00"))
                .currencyCode("VND")
                .merchant("Highlands Coffee")
                .location("Hanoi, VN")
                .description("Coffee with team")
                .transactionDate(LocalDate.of(2026, 8, 16))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(transactionsService.createTransaction(eq("khanhpham"), any(CreateTransactionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/transactions")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.accountId").value(10))
                .andExpect(jsonPath("$.accountName").value("Techcombank"))
                .andExpect(jsonPath("$.categoryId").value(20))
                .andExpect(jsonPath("$.categoryName").value("Food & Dining"))
                .andExpect(jsonPath("$.categoryType").value("EXPENSE"))
                .andExpect(jsonPath("$.amount").value(150000.00))
                .andExpect(jsonPath("$.currencyCode").value("VND"))
                .andExpect(jsonPath("$.merchant").value("Highlands Coffee"))
                .andExpect(jsonPath("$.location").value("Hanoi, VN"));
    }

    @Test
    @DisplayName("POST /api/v1/transactions - Missing required fields returns 400 Bad Request")
    void createTransaction_MissingFields_Returns400() throws Exception {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .amount(null) // Missing amount
                .accountId(null) // Missing accountId
                .build();

        mockMvc.perform(post("/api/v1/transactions")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/v1/transactions - Negative or zero amount returns 400 Bad Request")
    void createTransaction_InvalidAmount_Returns400() throws Exception {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("0.00")) // Invalid amount <= 0
                .build();

        mockMvc.perform(post("/api/v1/transactions")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
