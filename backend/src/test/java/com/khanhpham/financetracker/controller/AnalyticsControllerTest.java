package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.response.AnalyticsSummaryResponse;
import com.khanhpham.financetracker.dto.response.BalanceHistoryPoint;
import com.khanhpham.financetracker.dto.response.BalanceHistoryResponse;
import com.khanhpham.financetracker.dto.response.CategoryAnalyticsResponse;
import com.khanhpham.financetracker.dto.response.CategoryBreakdownItem;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.service.AnalyticsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = AnalyticsController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class, RateLimitingFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalyticsService analyticsService;

    @Test
    void getSummary_noQueryParams_returnsOkWithDefaultMonthlySummary() throws Exception {
        AnalyticsSummaryResponse summary = AnalyticsSummaryResponse.builder()
                .period(AnalyticsPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .currencyCode("VND")
                .totalIncome(new BigDecimal("15000000.00"))
                .totalExpense(new BigDecimal("9000000.00"))
                .netCashFlow(new BigDecimal("6000000.00"))
                .savingsRate(new BigDecimal("40.00"))
                .transactionCount(24L)
                .build();

        when(analyticsService.getSummary("khanhpham", null, null, null)).thenReturn(summary);

        mockMvc.perform(get("/api/v1/analytics/summary")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("MONTHLY"))
                .andExpect(jsonPath("$.startDate").value("2026-12-01"))
                .andExpect(jsonPath("$.endDate").value("2026-12-31"))
                .andExpect(jsonPath("$.currencyCode").value("VND"))
                .andExpect(jsonPath("$.totalIncome").value(15000000.00))
                .andExpect(jsonPath("$.totalExpense").value(9000000.00))
                .andExpect(jsonPath("$.netCashFlow").value(6000000.00))
                .andExpect(jsonPath("$.savingsRate").value(40.00))
                .andExpect(jsonPath("$.transactionCount").value(24));

        verify(analyticsService).getSummary("khanhpham", null, null, null);
    }

    @Test
    void getSummary_withPeriodParam_passesPeriodToService() throws Exception {
        AnalyticsSummaryResponse summary = AnalyticsSummaryResponse.builder()
                .period(AnalyticsPeriod.WEEKLY)
                .startDate(LocalDate.of(2026, 11, 30))
                .endDate(LocalDate.of(2026, 12, 6))
                .currencyCode("VND")
                .totalIncome(new BigDecimal("2000000.00"))
                .totalExpense(new BigDecimal("500000.00"))
                .netCashFlow(new BigDecimal("1500000.00"))
                .savingsRate(new BigDecimal("75.00"))
                .transactionCount(6L)
                .build();

        when(analyticsService.getSummary("khanhpham", AnalyticsPeriod.WEEKLY, null, null)).thenReturn(summary);

        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("period", "WEEKLY")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("WEEKLY"))
                .andExpect(jsonPath("$.startDate").value("2026-11-30"))
                .andExpect(jsonPath("$.endDate").value("2026-12-06"))
                .andExpect(jsonPath("$.savingsRate").value(75.00));

        verify(analyticsService).getSummary("khanhpham", AnalyticsPeriod.WEEKLY, null, null);
    }

    @Test
    void getSummary_withCustomDateRange_passesStartAndEndDatesToService() throws Exception {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 31);

        AnalyticsSummaryResponse summary = AnalyticsSummaryResponse.builder()
                .period(null)
                .startDate(start)
                .endDate(end)
                .currencyCode("USD")
                .totalIncome(new BigDecimal("5000.00"))
                .totalExpense(new BigDecimal("3000.00"))
                .netCashFlow(new BigDecimal("2000.00"))
                .savingsRate(new BigDecimal("40.00"))
                .transactionCount(12L)
                .build();

        when(analyticsService.getSummary("khanhpham", null, start, end)).thenReturn(summary);

        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-01-31")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").doesNotExist())
                .andExpect(jsonPath("$.startDate").value("2026-01-01"))
                .andExpect(jsonPath("$.endDate").value("2026-01-31"))
                .andExpect(jsonPath("$.currencyCode").value("USD"))
                .andExpect(jsonPath("$.netCashFlow").value(2000.00));

        verify(analyticsService).getSummary("khanhpham", null, start, end);
    }

    @Test
    void getSummary_invalidPeriod_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("period", "INVALID")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'period'"));
    }

    @Test
    void getSummary_malformedDate_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("startDate", "not-a-date")
                        .param("endDate", "2026-01-31")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'startDate'"));
    }

    @Test
    void getSummary_serviceThrowsIllegalArgument_returnsBadRequest() throws Exception {
        LocalDate start = LocalDate.of(2026, 2, 10);
        LocalDate end = LocalDate.of(2026, 2, 1);

        when(analyticsService.getSummary("khanhpham", null, start, end))
                .thenThrow(new IllegalArgumentException("End date must not be before start date"));

        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("startDate", "2026-02-10")
                        .param("endDate", "2026-02-01")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("End date must not be before start date"));
    }

    @Test
    void getSummary_userNotFound_returnsNotFound() throws Exception {
        when(analyticsService.getSummary("missing", null, null, null))
                .thenThrow(new UsernameNotFoundException("User not found with username: missing"));

        mockMvc.perform(get("/api/v1/analytics/summary")
                        .principal(new UsernamePasswordAuthenticationToken("missing", null, List.of())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found with username: missing"));
    }

    @Test
    void getCategoryBreakdown_noQueryParams_returnsOkWithExpenseBreakdown() throws Exception {
        CategoryAnalyticsResponse response = CategoryAnalyticsResponse.builder()
                .type(CategoryType.EXPENSE)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .currencyCode("VND")
                .totalAmount(new BigDecimal("1000.00"))
                .categories(List.of(
                        CategoryBreakdownItem.builder()
                                .categoryId(5L)
                                .categoryName("Food")
                                .icon("utensils")
                                .color("#FF6B6B")
                                .amount(new BigDecimal("600.00"))
                                .percentage(new BigDecimal("60.00"))
                                .transactionCount(6L)
                                .build(),
                        CategoryBreakdownItem.builder()
                                .categoryId(8L)
                                .categoryName("Transport")
                                .icon("car")
                                .color("#4ECDC4")
                                .amount(new BigDecimal("400.00"))
                                .percentage(new BigDecimal("40.00"))
                                .transactionCount(4L)
                                .build()
                ))
                .build();

        when(analyticsService.getCategoryBreakdown("khanhpham", null, null, null)).thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/categories")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("EXPENSE"))
                .andExpect(jsonPath("$.startDate").value("2026-12-01"))
                .andExpect(jsonPath("$.endDate").value("2026-12-31"))
                .andExpect(jsonPath("$.currencyCode").value("VND"))
                .andExpect(jsonPath("$.totalAmount").value(1000.00))
                .andExpect(jsonPath("$.categories.length()").value(2))
                .andExpect(jsonPath("$.categories[0].categoryId").value(5))
                .andExpect(jsonPath("$.categories[0].categoryName").value("Food"))
                .andExpect(jsonPath("$.categories[0].icon").value("utensils"))
                .andExpect(jsonPath("$.categories[0].color").value("#FF6B6B"))
                .andExpect(jsonPath("$.categories[0].amount").value(600.00))
                .andExpect(jsonPath("$.categories[0].percentage").value(60.00))
                .andExpect(jsonPath("$.categories[0].transactionCount").value(6));

        verify(analyticsService).getCategoryBreakdown("khanhpham", null, null, null);
    }

    @Test
    void getCategoryBreakdown_withTypeAndCustomDates_passesParamsToService() throws Exception {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 31);

        CategoryAnalyticsResponse response = CategoryAnalyticsResponse.builder()
                .type(CategoryType.INCOME)
                .startDate(start)
                .endDate(end)
                .currencyCode("USD")
                .totalAmount(new BigDecimal("5000.00"))
                .categories(List.of())
                .build();

        when(analyticsService.getCategoryBreakdown("khanhpham", CategoryType.INCOME, start, end))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/categories")
                        .param("type", "INCOME")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-01-31")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("INCOME"))
                .andExpect(jsonPath("$.startDate").value("2026-01-01"))
                .andExpect(jsonPath("$.endDate").value("2026-01-31"))
                .andExpect(jsonPath("$.currencyCode").value("USD"))
                .andExpect(jsonPath("$.totalAmount").value(5000.00));

        verify(analyticsService).getCategoryBreakdown("khanhpham", CategoryType.INCOME, start, end);
    }

    @Test
    void getCategoryBreakdown_invalidType_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/categories")
                        .param("type", "INVALID")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'type'"));
    }

    @Test
    void getCategoryBreakdown_malformedEndDate_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/categories")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "bad-date")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'endDate'"));
    }

    @Test
    void getCategoryBreakdown_serviceThrowsIllegalArgument_returnsBadRequest() throws Exception {
        LocalDate start = LocalDate.of(2026, 2, 10);
        LocalDate end = LocalDate.of(2026, 2, 1);

        when(analyticsService.getCategoryBreakdown("khanhpham", CategoryType.EXPENSE, start, end))
                .thenThrow(new IllegalArgumentException("End date must not be before start date"));

        mockMvc.perform(get("/api/v1/analytics/categories")
                        .param("type", "EXPENSE")
                        .param("startDate", "2026-02-10")
                        .param("endDate", "2026-02-01")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("End date must not be before start date"));
    }

    @Test
    void getCategoryBreakdown_userNotFound_returnsNotFound() throws Exception {
        when(analyticsService.getCategoryBreakdown("missing", null, null, null))
                .thenThrow(new UsernameNotFoundException("User not found with username: missing"));

        mockMvc.perform(get("/api/v1/analytics/categories")
                        .principal(new UsernamePasswordAuthenticationToken("missing", null, List.of())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found with username: missing"));
    }

    @Test
    void getBalanceHistory_noQueryParams_returnsOkWithDefaults() throws Exception {
        BalanceHistoryResponse response = BalanceHistoryResponse.builder()
                .accountId(null)
                .accountName(null)
                .interval(AnalyticsPeriod.DAILY)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .currencyCode("VND")
                .openingBalance(new BigDecimal("10000000.00"))
                .closingBalance(new BigDecimal("12000000.00"))
                .netChange(new BigDecimal("2000000.00"))
                .points(List.of(
                        BalanceHistoryPoint.builder()
                                .date(LocalDate.of(2026, 12, 1))
                                .periodStart(LocalDate.of(2026, 12, 1))
                                .periodEnd(LocalDate.of(2026, 12, 1))
                                .balance(new BigDecimal("10500000.00"))
                                .income(new BigDecimal("500000.00"))
                                .expense(new BigDecimal("0.00"))
                                .netChange(new BigDecimal("500000.00"))
                                .build()
                ))
                .build();

        when(analyticsService.getBalanceHistory("khanhpham", null, null, null, null))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/balance-history")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interval").value("DAILY"))
                .andExpect(jsonPath("$.currencyCode").value("VND"))
                .andExpect(jsonPath("$.openingBalance").value(10000000.00))
                .andExpect(jsonPath("$.closingBalance").value(12000000.00))
                .andExpect(jsonPath("$.netChange").value(2000000.00))
                .andExpect(jsonPath("$.points[0].date").value("2026-12-01"))
                .andExpect(jsonPath("$.points[0].balance").value(10500000.00));

        verify(analyticsService).getBalanceHistory("khanhpham", null, null, null, null);
    }

    @Test
    void getBalanceHistory_withAllParams_forwardsParamsToService() throws Exception {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 3, 31);
        BalanceHistoryResponse response = BalanceHistoryResponse.builder()
                .accountId(5L)
                .accountName("Main Bank")
                .interval(AnalyticsPeriod.MONTHLY)
                .startDate(start)
                .endDate(end)
                .currencyCode("USD")
                .openingBalance(new BigDecimal("1000.00"))
                .closingBalance(new BigDecimal("1500.00"))
                .netChange(new BigDecimal("500.00"))
                .points(List.of())
                .build();

        when(analyticsService.getBalanceHistory("khanhpham", 5L, start, end, AnalyticsPeriod.MONTHLY))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/balance-history")
                        .param("accountId", "5")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-03-31")
                        .param("interval", "MONTHLY")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(5))
                .andExpect(jsonPath("$.accountName").value("Main Bank"))
                .andExpect(jsonPath("$.interval").value("MONTHLY"))
                .andExpect(jsonPath("$.currencyCode").value("USD"));

        verify(analyticsService).getBalanceHistory("khanhpham", 5L, start, end, AnalyticsPeriod.MONTHLY);
    }

    @Test
    void getBalanceHistory_invalidInterval_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/balance-history")
                        .param("interval", "HOURLY")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'interval'"));
    }

    @Test
    void getBalanceHistory_accountNotFound_returnsNotFound() throws Exception {
        when(analyticsService.getBalanceHistory("khanhpham", 99L, null, null, null))
                .thenThrow(new AccountNotFoundException("Account not found with id: 99"));

        mockMvc.perform(get("/api/v1/analytics/balance-history")
                        .param("accountId", "99")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Account not found with id: 99"));
    }
}
