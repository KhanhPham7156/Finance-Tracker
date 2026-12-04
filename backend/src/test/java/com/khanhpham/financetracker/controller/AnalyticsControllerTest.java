package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.response.AnalyticsSummaryResponse;
import com.khanhpham.financetracker.dto.response.BalanceHistoryPoint;
import com.khanhpham.financetracker.dto.response.BalanceHistoryResponse;
import com.khanhpham.financetracker.dto.response.CategoryAnalyticsResponse;
import com.khanhpham.financetracker.dto.response.CategoryBreakdownItem;
import com.khanhpham.financetracker.dto.response.ComparisonMetricDelta;
import com.khanhpham.financetracker.dto.response.PeriodComparisonResponse;
import com.khanhpham.financetracker.dto.response.PeriodMetricsSummary;
import com.khanhpham.financetracker.dto.response.TopCategoriesResponse;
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

    @Test
    void getTopCategories_noQueryParams_returnsOkWithFullShape() throws Exception {
        TopCategoriesResponse response = TopCategoriesResponse.builder()
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .currencyCode("VND")
                .limit(5)
                .totalCategories(7)
                .totalExpense(new BigDecimal("10000000.00"))
                .topCategoriesTotal(new BigDecimal("8500000.00"))
                .categories(List.of(
                        CategoryBreakdownItem.builder()
                                .categoryId(5L)
                                .categoryName("Food")
                                .icon("utensils")
                                .color("#FF6B6B")
                                .amount(new BigDecimal("4000000.00"))
                                .percentage(new BigDecimal("40.00"))
                                .transactionCount(18L)
                                .build()
                ))
                .build();

        when(analyticsService.getTopCategories("khanhpham", null, null, null)).thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value("2026-12-01"))
                .andExpect(jsonPath("$.endDate").value("2026-12-31"))
                .andExpect(jsonPath("$.currencyCode").value("VND"))
                .andExpect(jsonPath("$.limit").value(5))
                .andExpect(jsonPath("$.totalCategories").value(7))
                .andExpect(jsonPath("$.totalExpense").value(10000000.00))
                .andExpect(jsonPath("$.topCategoriesTotal").value(8500000.00))
                .andExpect(jsonPath("$.categories.length()").value(1))
                .andExpect(jsonPath("$.categories[0].categoryId").value(5))
                .andExpect(jsonPath("$.categories[0].categoryName").value("Food"))
                .andExpect(jsonPath("$.categories[0].icon").value("utensils"))
                .andExpect(jsonPath("$.categories[0].color").value("#FF6B6B"))
                .andExpect(jsonPath("$.categories[0].amount").value(4000000.00))
                .andExpect(jsonPath("$.categories[0].percentage").value(40.00))
                .andExpect(jsonPath("$.categories[0].transactionCount").value(18));

        verify(analyticsService).getTopCategories("khanhpham", null, null, null);
    }

    @Test
    void getTopCategories_withLimitAndDates_forwardsParamsToService() throws Exception {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 31);
        TopCategoriesResponse response = TopCategoriesResponse.builder()
                .startDate(start)
                .endDate(end)
                .currencyCode("USD")
                .limit(3)
                .totalCategories(2)
                .totalExpense(new BigDecimal("500.00"))
                .topCategoriesTotal(new BigDecimal("500.00"))
                .categories(List.of())
                .build();

        when(analyticsService.getTopCategories("khanhpham", 3, start, end)).thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .param("limit", "3")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-01-31")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value("2026-01-01"))
                .andExpect(jsonPath("$.endDate").value("2026-01-31"))
                .andExpect(jsonPath("$.currencyCode").value("USD"))
                .andExpect(jsonPath("$.limit").value(3))
                .andExpect(jsonPath("$.totalCategories").value(2))
                .andExpect(jsonPath("$.totalExpense").value(500.00))
                .andExpect(jsonPath("$.topCategoriesTotal").value(500.00));

        verify(analyticsService).getTopCategories("khanhpham", 3, start, end);
    }

    @Test
    void getTopCategories_nonIntegerLimit_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .param("limit", "abc")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'limit'"));
    }

    @Test
    void getTopCategories_malformedStartDate_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .param("startDate", "bad-date")
                        .param("endDate", "2026-01-31")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'startDate'"));
    }

    @Test
    void getTopCategories_malformedEndDate_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "bad-date")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'endDate'"));
    }

    @Test
    void getTopCategories_serviceThrowsIllegalArgument_returnsBadRequest() throws Exception {
        when(analyticsService.getTopCategories("khanhpham", 0, null, null))
                .thenThrow(new IllegalArgumentException("Limit must be between 1 and 50"));

        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .param("limit", "0")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Limit must be between 1 and 50"));
    }

    @Test
    void getTopCategories_userNotFound_returnsNotFound() throws Exception {
        when(analyticsService.getTopCategories("missing", null, null, null))
                .thenThrow(new UsernameNotFoundException("User not found with username: missing"));

        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .principal(new UsernamePasswordAuthenticationToken("missing", null, List.of())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found with username: missing"));
    }

    @Test
    void getPeriodComparison_noQueryParams_returnsOkWithFullShape() throws Exception {
        PeriodComparisonResponse response = PeriodComparisonResponse.builder()
                .period(AnalyticsPeriod.MONTHLY)
                .referenceDate(LocalDate.of(2026, 3, 31))
                .currencyCode("VND")
                .currentPeriod(PeriodMetricsSummary.builder()
                        .startDate(LocalDate.of(2026, 3, 1))
                        .endDate(LocalDate.of(2026, 3, 31))
                        .totalIncome(new BigDecimal("15000000.00"))
                        .totalExpense(new BigDecimal("9000000.00"))
                        .netCashFlow(new BigDecimal("6000000.00"))
                        .savingsRate(new BigDecimal("40.00"))
                        .transactionCount(24L)
                        .build())
                .previousPeriod(PeriodMetricsSummary.builder()
                        .startDate(LocalDate.of(2026, 2, 1))
                        .endDate(LocalDate.of(2026, 2, 28))
                        .totalIncome(new BigDecimal("12000000.00"))
                        .totalExpense(new BigDecimal("8000000.00"))
                        .netCashFlow(new BigDecimal("4000000.00"))
                        .savingsRate(new BigDecimal("33.33"))
                        .transactionCount(20L)
                        .build())
                .income(ComparisonMetricDelta.builder()
                        .current(new BigDecimal("15000000.00"))
                        .previous(new BigDecimal("12000000.00"))
                        .change(new BigDecimal("3000000.00"))
                        .percentageChange(new BigDecimal("25.00"))
                        .build())
                .expense(ComparisonMetricDelta.builder()
                        .current(new BigDecimal("9000000.00"))
                        .previous(new BigDecimal("8000000.00"))
                        .change(new BigDecimal("1000000.00"))
                        .percentageChange(new BigDecimal("12.50"))
                        .build())
                .netCashFlow(ComparisonMetricDelta.builder()
                        .current(new BigDecimal("6000000.00"))
                        .previous(new BigDecimal("4000000.00"))
                        .change(new BigDecimal("2000000.00"))
                        .percentageChange(new BigDecimal("50.00"))
                        .build())
                .savingsRate(ComparisonMetricDelta.builder()
                        .current(new BigDecimal("40.00"))
                        .previous(new BigDecimal("33.33"))
                        .change(new BigDecimal("6.67"))
                        .percentageChange(new BigDecimal("20.01"))
                        .build())
                .transactionCountChange(4L)
                .build();

        when(analyticsService.getPeriodComparison("khanhpham", null, null)).thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/comparison")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("MONTHLY"))
                .andExpect(jsonPath("$.referenceDate").value("2026-03-31"))
                .andExpect(jsonPath("$.currencyCode").value("VND"))
                .andExpect(jsonPath("$.currentPeriod.startDate").value("2026-03-01"))
                .andExpect(jsonPath("$.currentPeriod.endDate").value("2026-03-31"))
                .andExpect(jsonPath("$.currentPeriod.totalIncome").value(15000000.00))
                .andExpect(jsonPath("$.currentPeriod.totalExpense").value(9000000.00))
                .andExpect(jsonPath("$.currentPeriod.netCashFlow").value(6000000.00))
                .andExpect(jsonPath("$.currentPeriod.savingsRate").value(40.00))
                .andExpect(jsonPath("$.currentPeriod.transactionCount").value(24))
                .andExpect(jsonPath("$.previousPeriod.startDate").value("2026-02-01"))
                .andExpect(jsonPath("$.previousPeriod.endDate").value("2026-02-28"))
                .andExpect(jsonPath("$.previousPeriod.totalIncome").value(12000000.00))
                .andExpect(jsonPath("$.previousPeriod.totalExpense").value(8000000.00))
                .andExpect(jsonPath("$.previousPeriod.netCashFlow").value(4000000.00))
                .andExpect(jsonPath("$.previousPeriod.savingsRate").value(33.33))
                .andExpect(jsonPath("$.previousPeriod.transactionCount").value(20))
                .andExpect(jsonPath("$.income.current").value(15000000.00))
                .andExpect(jsonPath("$.income.previous").value(12000000.00))
                .andExpect(jsonPath("$.income.change").value(3000000.00))
                .andExpect(jsonPath("$.income.percentageChange").value(25.00))
                .andExpect(jsonPath("$.expense.change").value(1000000.00))
                .andExpect(jsonPath("$.expense.percentageChange").value(12.50))
                .andExpect(jsonPath("$.netCashFlow.change").value(2000000.00))
                .andExpect(jsonPath("$.netCashFlow.percentageChange").value(50.00))
                .andExpect(jsonPath("$.savingsRate.change").value(6.67))
                .andExpect(jsonPath("$.savingsRate.percentageChange").value(20.01))
                .andExpect(jsonPath("$.transactionCountChange").value(4));

        verify(analyticsService).getPeriodComparison("khanhpham", null, null);
    }

    @Test
    void getPeriodComparison_withYearlyPeriodAndDate_forwardsParamsToService() throws Exception {
        LocalDate date = LocalDate.of(2026, 7, 15);
        PeriodComparisonResponse response = PeriodComparisonResponse.builder()
                .period(AnalyticsPeriod.YEARLY)
                .referenceDate(date)
                .currencyCode("USD")
                .currentPeriod(PeriodMetricsSummary.builder()
                        .startDate(LocalDate.of(2026, 1, 1))
                        .endDate(LocalDate.of(2026, 12, 31))
                        .totalIncome(new BigDecimal("24000.00"))
                        .totalExpense(new BigDecimal("18000.00"))
                        .netCashFlow(new BigDecimal("6000.00"))
                        .savingsRate(new BigDecimal("25.00"))
                        .transactionCount(120L)
                        .build())
                .previousPeriod(PeriodMetricsSummary.builder()
                        .startDate(LocalDate.of(2025, 1, 1))
                        .endDate(LocalDate.of(2025, 12, 31))
                        .totalIncome(new BigDecimal("20000.00"))
                        .totalExpense(new BigDecimal("16000.00"))
                        .netCashFlow(new BigDecimal("4000.00"))
                        .savingsRate(new BigDecimal("20.00"))
                        .transactionCount(100L)
                        .build())
                .income(ComparisonMetricDelta.builder()
                        .current(new BigDecimal("24000.00"))
                        .previous(new BigDecimal("20000.00"))
                        .change(new BigDecimal("4000.00"))
                        .percentageChange(new BigDecimal("20.00"))
                        .build())
                .expense(ComparisonMetricDelta.builder()
                        .current(new BigDecimal("18000.00"))
                        .previous(new BigDecimal("16000.00"))
                        .change(new BigDecimal("2000.00"))
                        .percentageChange(new BigDecimal("12.50"))
                        .build())
                .netCashFlow(ComparisonMetricDelta.builder()
                        .current(new BigDecimal("6000.00"))
                        .previous(new BigDecimal("4000.00"))
                        .change(new BigDecimal("2000.00"))
                        .percentageChange(new BigDecimal("50.00"))
                        .build())
                .savingsRate(ComparisonMetricDelta.builder()
                        .current(new BigDecimal("25.00"))
                        .previous(new BigDecimal("20.00"))
                        .change(new BigDecimal("5.00"))
                        .percentageChange(new BigDecimal("25.00"))
                        .build())
                .transactionCountChange(20L)
                .build();

        when(analyticsService.getPeriodComparison("khanhpham", AnalyticsPeriod.YEARLY, date)).thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/comparison")
                        .param("period", "YEARLY")
                        .param("date", "2026-07-15")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("YEARLY"))
                .andExpect(jsonPath("$.referenceDate").value("2026-07-15"))
                .andExpect(jsonPath("$.currencyCode").value("USD"))
                .andExpect(jsonPath("$.transactionCountChange").value(20));

        verify(analyticsService).getPeriodComparison("khanhpham", AnalyticsPeriod.YEARLY, date);
    }

    @Test
    void getPeriodComparison_invalidPeriod_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/comparison")
                        .param("period", "INVALID")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'period'"));
    }

    @Test
    void getPeriodComparison_malformedDate_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/comparison")
                        .param("date", "bad-date")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'date'"));
    }

    @Test
    void getPeriodComparison_serviceThrowsIllegalArgument_returnsBadRequest() throws Exception {
        when(analyticsService.getPeriodComparison("khanhpham", AnalyticsPeriod.DAILY, null))
                .thenThrow(new IllegalArgumentException("Comparison period must be MONTHLY or YEARLY"));

        mockMvc.perform(get("/api/v1/analytics/comparison")
                        .param("period", "DAILY")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Comparison period must be MONTHLY or YEARLY"));
    }

    @Test
    void getPeriodComparison_userNotFound_returnsNotFound() throws Exception {
        when(analyticsService.getPeriodComparison("missing", null, null))
                .thenThrow(new UsernameNotFoundException("User not found with username: missing"));

        mockMvc.perform(get("/api/v1/analytics/comparison")
                        .principal(new UsernamePasswordAuthenticationToken("missing", null, List.of())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found with username: missing"));
    }

    @Test
    void getTopCategories_boundaryLimitsAndSingleDateValidation_behavePerContract() throws Exception {
        TopCategoriesResponse limitOneResponse = TopCategoriesResponse.builder()
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .currencyCode("VND")
                .limit(1)
                .totalCategories(0)
                .totalExpense(new BigDecimal("0.00"))
                .topCategoriesTotal(new BigDecimal("0.00"))
                .categories(List.of())
                .build();
        TopCategoriesResponse limitFiftyResponse = TopCategoriesResponse.builder()
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .currencyCode("VND")
                .limit(50)
                .totalCategories(0)
                .totalExpense(new BigDecimal("0.00"))
                .topCategoriesTotal(new BigDecimal("0.00"))
                .categories(List.of())
                .build();

        when(analyticsService.getTopCategories("khanhpham", 1, null, null)).thenReturn(limitOneResponse);
        when(analyticsService.getTopCategories("khanhpham", 50, null, null)).thenReturn(limitFiftyResponse);
        when(analyticsService.getTopCategories("khanhpham", 51, null, null))
                .thenThrow(new IllegalArgumentException("Limit must be between 1 and 50"));
        when(analyticsService.getTopCategories("khanhpham", null, LocalDate.of(2026, 1, 1), null))
                .thenThrow(new IllegalArgumentException("Both startDate and endDate must be provided together"));

        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .param("limit", "1")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limit").value(1));

        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .param("limit", "50")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limit").value(50));

        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .param("limit", "51")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Limit must be between 1 and 50"));

        mockMvc.perform(get("/api/v1/analytics/top-categories")
                        .param("startDate", "2026-01-01")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Both startDate and endDate must be provided together"));
    }

    @Test
    void getPeriodComparison_weeklyPeriod_returnsBadRequest() throws Exception {
        when(analyticsService.getPeriodComparison("khanhpham", AnalyticsPeriod.WEEKLY, null))
                .thenThrow(new IllegalArgumentException("Comparison period must be MONTHLY or YEARLY"));

        mockMvc.perform(get("/api/v1/analytics/comparison")
                        .param("period", "WEEKLY")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Comparison period must be MONTHLY or YEARLY"));
    }
}
