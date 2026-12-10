package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.model.enums.RecurringFrequency;
import com.khanhpham.financetracker.model.enums.UserRole;
import com.khanhpham.financetracker.security.AuthEntryPointJwt;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.security.UserDetailsImpl;
import com.khanhpham.financetracker.security.UserDetailsServiceImpl;
import com.khanhpham.financetracker.service.RateLimiterService;
import com.khanhpham.financetracker.service.RecurringTransactionsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RecurringTransactionsController.class)
@Import({
        SecurityConfig.class,
        AuthEntryPointJwt.class,
        JwtAuthenticationFilter.class,
        RateLimitingFilter.class,
        GlobalExceptionHandler.class
})
class RecurringTransactionsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecurringTransactionsService recurringTransactionsService;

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

    private RecurringTransactionResponse sampleResponse(Long id, boolean isActive) {
        return RecurringTransactionResponse.builder()
                .id(id)
                .userId(1L)
                .accountId(10L)
                .accountName("Main Bank")
                .categoryId(20L)
                .categoryName("Utilities")
                .categoryType(CategoryType.EXPENSE)
                .amount(new BigDecimal("1500000.00"))
                .currencyCode("VND")
                .merchant("EVN")
                .location("HCMC")
                .description("Monthly electricity")
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .nextExecutionDate(LocalDate.of(2026, 12, 1))
                .isActive(isActive)
                .build();
    }

    @Test
    @WithMockUser(username = "alice")
    void getRecurringTransactions_whenIsActiveOmitted_returns200WithSchedules() throws Exception {
        List<RecurringTransactionResponse> responses = List.of(
                sampleResponse(100L, true),
                sampleResponse(101L, false)
        );
        when(recurringTransactionsService.getRecurringTransactions("alice", null)).thenReturn(responses);

        mockMvc.perform(get("/api/v1/recurring-transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].userId").value(1))
                .andExpect(jsonPath("$[0].accountId").value(10))
                .andExpect(jsonPath("$[0].accountName").value("Main Bank"))
                .andExpect(jsonPath("$[0].categoryId").value(20))
                .andExpect(jsonPath("$[0].categoryName").value("Utilities"))
                .andExpect(jsonPath("$[0].categoryType").value("EXPENSE"))
                .andExpect(jsonPath("$[0].amount").value(1500000.00))
                .andExpect(jsonPath("$[0].currencyCode").value("VND"))
                .andExpect(jsonPath("$[0].merchant").value("EVN"))
                .andExpect(jsonPath("$[0].frequency").value("MONTHLY"))
                .andExpect(jsonPath("$[0].startDate").value("2026-12-01"))
                .andExpect(jsonPath("$[0].nextExecutionDate").value("2026-12-01"))
                .andExpect(jsonPath("$[0].isActive").value(true))
                .andExpect(jsonPath("$[1].id").value(101))
                .andExpect(jsonPath("$[1].isActive").value(false));

        verify(recurringTransactionsService).getRecurringTransactions("alice", null);
    }

    @Test
    @WithMockUser(username = "alice")
    void getRecurringTransactions_whenIsActiveTrue_returns200AndPassesFilterToService() throws Exception {
        when(recurringTransactionsService.getRecurringTransactions("alice", true))
                .thenReturn(List.of(sampleResponse(100L, true)));

        mockMvc.perform(get("/api/v1/recurring-transactions")
                        .param("isActive", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].isActive").value(true));

        verify(recurringTransactionsService).getRecurringTransactions("alice", true);
    }

    @Test
    @WithMockUser(username = "alice")
    void getRecurringTransactions_whenIsActiveFalse_returns200AndPassesFilterToService() throws Exception {
        when(recurringTransactionsService.getRecurringTransactions("alice", false))
                .thenReturn(List.of(sampleResponse(101L, false)));

        mockMvc.perform(get("/api/v1/recurring-transactions")
                        .param("isActive", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(101))
                .andExpect(jsonPath("$[0].isActive").value(false));

        verify(recurringTransactionsService).getRecurringTransactions("alice", false);
    }

    @Test
    @WithMockUser(username = "alice")
    void getRecurringTransactions_whenInvalidIsActiveParam_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/recurring-transactions")
                        .param("isActive", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    void getRecurringTransactions_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/recurring-transactions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    void getRecurringTransactions_whenUserDisabled_returns403() throws Exception {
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

        mockMvc.perform(get("/api/v1/recurring-transactions")
                        .header("Authorization", "Bearer disabled-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(recurringTransactionsService);
    }
}
