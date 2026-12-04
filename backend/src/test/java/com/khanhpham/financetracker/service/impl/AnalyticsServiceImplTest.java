package com.khanhpham.financetracker.service.impl;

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
import com.khanhpham.financetracker.model.Accounts;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.TransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceImplTest {

    @Mock
    private UsersRepository usersRepository;

    @Mock
    private TransactionsRepository transactionsRepository;

    @Mock
    private AccountsRepository accountsRepository;

    @InjectMocks
    private AnalyticsServiceImpl analyticsService;

    private Users user;

    @BeforeEach
    void setUp() {
        user = Users.builder()
                .id(1L)
                .username("khanhpham")
                .defaultCurrency("VND")
                .build();
    }

    @Test
    void getSummary_whenNoParamsProvided_defaultsToMonthlyBoundsForReferenceDate() {
        LocalDate referenceDate = LocalDate.of(2026, 12, 4);
        LocalDate expectedStart = LocalDate.of(2026, 12, 1);
        LocalDate expectedEnd = LocalDate.of(2026, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, expectedStart, expectedEnd))
                .thenReturn(new BigDecimal("1000.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, expectedStart, expectedEnd))
                .thenReturn(new BigDecimal("400.00"));
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                1L, expectedStart, expectedEnd))
                .thenReturn(5L);

        AnalyticsSummaryResponse response = analyticsService.getSummary(
                "khanhpham", null, null, null, referenceDate);

        assertThat(response.getPeriod()).isEqualTo(AnalyticsPeriod.MONTHLY);
        assertThat(response.getStartDate()).isEqualTo(expectedStart);
        assertThat(response.getEndDate()).isEqualTo(expectedEnd);
        assertThat(response.getCurrencyCode()).isEqualTo("VND");
        assertThat(response.getTotalIncome()).isEqualByComparingTo("1000.00");
        assertThat(response.getTotalExpense()).isEqualByComparingTo("400.00");
        assertThat(response.getNetCashFlow()).isEqualByComparingTo("600.00");
        assertThat(response.getSavingsRate()).isEqualByComparingTo("60.00");
        assertThat(response.getTransactionCount()).isEqualTo(5L);
    }

    @Test
    void getSummary_dailyPeriod_usesSingleReferenceDay() {
        LocalDate referenceDate = LocalDate.of(2026, 12, 4);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, referenceDate, referenceDate))
                .thenReturn(new BigDecimal("200.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, referenceDate, referenceDate))
                .thenReturn(new BigDecimal("50.00"));
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                1L, referenceDate, referenceDate))
                .thenReturn(2L);

        AnalyticsSummaryResponse response = analyticsService.getSummary(
                "khanhpham", AnalyticsPeriod.DAILY, null, null, referenceDate);

        assertThat(response.getPeriod()).isEqualTo(AnalyticsPeriod.DAILY);
        assertThat(response.getStartDate()).isEqualTo(referenceDate);
        assertThat(response.getEndDate()).isEqualTo(referenceDate);
        assertThat(response.getNetCashFlow()).isEqualByComparingTo("150.00");
        assertThat(response.getSavingsRate()).isEqualByComparingTo("75.00");
    }

    @Test
    void getSummary_weeklyPeriod_usesMondayToSundayOfReferenceDate() {
        // 2026-12-04 is a Friday; Monday is 2026-11-30, Sunday is 2026-12-06
        LocalDate referenceDate = LocalDate.of(2026, 12, 4);
        LocalDate expectedStart = LocalDate.of(2026, 11, 30);
        LocalDate expectedEnd = LocalDate.of(2026, 12, 6);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, expectedStart, expectedEnd))
                .thenReturn(new BigDecimal("500.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, expectedStart, expectedEnd))
                .thenReturn(new BigDecimal("100.00"));
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                1L, expectedStart, expectedEnd))
                .thenReturn(3L);

        AnalyticsSummaryResponse response = analyticsService.getSummary(
                "khanhpham", AnalyticsPeriod.WEEKLY, null, null, referenceDate);

        assertThat(response.getPeriod()).isEqualTo(AnalyticsPeriod.WEEKLY);
        assertThat(response.getStartDate()).isEqualTo(expectedStart);
        assertThat(response.getEndDate()).isEqualTo(expectedEnd);
    }

    @Test
    void getSummary_monthlyPeriodInLeapYearFebruary_uses29Days() {
        LocalDate referenceDate = LocalDate.of(2024, 2, 15);
        LocalDate expectedStart = LocalDate.of(2024, 2, 1);
        LocalDate expectedEnd = LocalDate.of(2024, 2, 29);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, expectedStart, expectedEnd))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, expectedStart, expectedEnd))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                1L, expectedStart, expectedEnd))
                .thenReturn(0L);

        AnalyticsSummaryResponse response = analyticsService.getSummary(
                "khanhpham", AnalyticsPeriod.MONTHLY, null, null, referenceDate);

        assertThat(response.getStartDate()).isEqualTo(expectedStart);
        assertThat(response.getEndDate()).isEqualTo(expectedEnd);
    }

    @Test
    void getSummary_yearlyPeriod_usesJan1ToDec31() {
        LocalDate referenceDate = LocalDate.of(2026, 7, 20);
        LocalDate expectedStart = LocalDate.of(2026, 1, 1);
        LocalDate expectedEnd = LocalDate.of(2026, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, expectedStart, expectedEnd))
                .thenReturn(new BigDecimal("12000.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, expectedStart, expectedEnd))
                .thenReturn(new BigDecimal("3000.00"));
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                1L, expectedStart, expectedEnd))
                .thenReturn(40L);

        AnalyticsSummaryResponse response = analyticsService.getSummary(
                "khanhpham", AnalyticsPeriod.YEARLY, null, null, referenceDate);

        assertThat(response.getPeriod()).isEqualTo(AnalyticsPeriod.YEARLY);
        assertThat(response.getStartDate()).isEqualTo(expectedStart);
        assertThat(response.getEndDate()).isEqualTo(expectedEnd);
        assertThat(response.getNetCashFlow()).isEqualByComparingTo("9000.00");
        assertThat(response.getSavingsRate()).isEqualByComparingTo("75.00");
    }

    @Test
    void getSummary_explicitDateRangeWithNullPeriod_usesGivenDatesAndNullPeriod() {
        LocalDate start = LocalDate.of(2026, 3, 10);
        LocalDate end = LocalDate.of(2026, 4, 15);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, start, end))
                .thenReturn(new BigDecimal("300.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, start, end))
                .thenReturn(new BigDecimal("100.00"));
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(1L, start, end))
                .thenReturn(4L);

        AnalyticsSummaryResponse response = analyticsService.getSummary("khanhpham", null, start, end);

        assertThat(response.getPeriod()).isNull();
        assertThat(response.getStartDate()).isEqualTo(start);
        assertThat(response.getEndDate()).isEqualTo(end);
        // (300 - 100) * 100 / 300 = 66.666... -> 66.67 HALF_UP
        assertThat(response.getSavingsRate()).isEqualByComparingTo("66.67");
    }

    @Test
    void getSummary_explicitSingleDayDateRangeWithPeriod_echoesPeriodAndQueriesSingleDay() {
        LocalDate singleDay = LocalDate.of(2026, 5, 1);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, singleDay, singleDay))
                .thenReturn(new BigDecimal("500.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, singleDay, singleDay))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                1L, singleDay, singleDay))
                .thenReturn(1L);

        AnalyticsSummaryResponse response = analyticsService.getSummary(
                "khanhpham", AnalyticsPeriod.MONTHLY, singleDay, singleDay, LocalDate.of(2026, 12, 4));

        assertThat(response.getPeriod()).isEqualTo(AnalyticsPeriod.MONTHLY);
        assertThat(response.getStartDate()).isEqualTo(singleDay);
        assertThat(response.getEndDate()).isEqualTo(singleDay);
        assertThat(response.getSavingsRate()).isEqualByComparingTo("100.00");
    }

    @Test
    void getSummary_endDateBeforeStartDate_throwsIllegalArgumentException() {
        LocalDate start = LocalDate.of(2026, 5, 10);
        LocalDate end = LocalDate.of(2026, 5, 9);

        assertThatThrownBy(() -> analyticsService.getSummary("khanhpham", null, start, end))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("End date must not be before start date");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getSummary_onlyStartDateProvided_throwsIllegalArgumentException() {
        LocalDate start = LocalDate.of(2026, 5, 10);

        assertThatThrownBy(() -> analyticsService.getSummary("khanhpham", AnalyticsPeriod.MONTHLY, start, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Both startDate and endDate must be provided together");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getSummary_onlyEndDateProvided_throwsIllegalArgumentException() {
        LocalDate end = LocalDate.of(2026, 5, 10);

        assertThatThrownBy(() -> analyticsService.getSummary("khanhpham", null, null, end))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Both startDate and endDate must be provided together");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getSummary_zeroIncomeWithExpense_returnsNegativeNetCashFlowAndZeroSavingsRate() {
        LocalDate ref = LocalDate.of(2026, 12, 4);
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, start, end))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, start, end))
                .thenReturn(new BigDecimal("250.00"));
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(1L, start, end))
                .thenReturn(2L);

        AnalyticsSummaryResponse response = analyticsService.getSummary("khanhpham", AnalyticsPeriod.MONTHLY, null, null, ref);

        assertThat(response.getTotalIncome()).isEqualByComparingTo("0.00");
        assertThat(response.getTotalExpense()).isEqualByComparingTo("250.00");
        assertThat(response.getNetCashFlow()).isEqualByComparingTo("-250.00");
        assertThat(response.getSavingsRate()).isEqualByComparingTo("0.00");
    }

    @Test
    void getSummary_zeroIncomeAndZeroExpense_returnsAllZeros() {
        LocalDate ref = LocalDate.of(2026, 12, 4);
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, start, end))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, start, end))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(1L, start, end))
                .thenReturn(0L);

        AnalyticsSummaryResponse response = analyticsService.getSummary("khanhpham", AnalyticsPeriod.MONTHLY, null, null, ref);

        assertThat(response.getTotalIncome()).isEqualByComparingTo("0.00");
        assertThat(response.getTotalExpense()).isEqualByComparingTo("0.00");
        assertThat(response.getNetCashFlow()).isEqualByComparingTo("0.00");
        assertThat(response.getSavingsRate()).isEqualByComparingTo("0.00");
        assertThat(response.getTransactionCount()).isZero();
    }

    @Test
    void getSummary_expenseGreaterThanIncome_returnsNegativeNetCashFlowAndNegativeSavingsRate() {
        LocalDate ref = LocalDate.of(2026, 12, 4);
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, start, end))
                .thenReturn(new BigDecimal("1000.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, start, end))
                .thenReturn(new BigDecimal("1250.00"));
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(1L, start, end))
                .thenReturn(8L);

        AnalyticsSummaryResponse response = analyticsService.getSummary("khanhpham", AnalyticsPeriod.MONTHLY, null, null, ref);

        assertThat(response.getNetCashFlow()).isEqualByComparingTo("-250.00");
        assertThat(response.getSavingsRate()).isEqualByComparingTo("-25.00");
    }

    @Test
    void getSummary_nullSumsFromRepository_normalizedToZeroWithScale2() {
        LocalDate ref = LocalDate.of(2026, 12, 4);
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, start, end))
                .thenReturn(null);
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, start, end))
                .thenReturn(null);
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(1L, start, end))
                .thenReturn(0L);

        AnalyticsSummaryResponse response = analyticsService.getSummary("khanhpham", AnalyticsPeriod.MONTHLY, null, null, ref);

        assertThat(response.getTotalIncome()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.getTotalExpense()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.getNetCashFlow()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.getSavingsRate()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void getSummary_currencyResolution_trimsUppercasesValidCodeAndFallsBackToVnd() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 31);

        Users usdUser = Users.builder().id(2L).username("usduser").defaultCurrency(" usd ").build();
        when(usersRepository.findByUsernameAndDeletedAtIsNull("usduser")).thenReturn(Optional.of(usdUser));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                2L, null, CategoryType.INCOME, start, end)).thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                2L, null, CategoryType.EXPENSE, start, end)).thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(2L, start, end)).thenReturn(0L);

        AnalyticsSummaryResponse usdResponse = analyticsService.getSummary("usduser", null, start, end);
        assertThat(usdResponse.getCurrencyCode()).isEqualTo("USD");

        Users invalidCurrencyUser = Users.builder().id(3L).username("badcur").defaultCurrency("DOLLAR").build();
        when(usersRepository.findByUsernameAndDeletedAtIsNull("badcur")).thenReturn(Optional.of(invalidCurrencyUser));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                3L, null, CategoryType.INCOME, start, end)).thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                3L, null, CategoryType.EXPENSE, start, end)).thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(3L, start, end)).thenReturn(0L);

        AnalyticsSummaryResponse fallbackResponse = analyticsService.getSummary("badcur", null, start, end);
        assertThat(fallbackResponse.getCurrencyCode()).isEqualTo("VND");
    }

    @Test
    void getSummary_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyticsService.getSummary(
                "missing", AnalyticsPeriod.MONTHLY, null, null, LocalDate.of(2026, 12, 4)))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("User not found with username: missing");

        verify(usersRepository).findByUsernameAndDeletedAtIsNull("missing");
        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getCategoryBreakdown_whenNoParamsProvided_defaultsToExpenseAndCurrentMonth() {
        LocalDate referenceDate = LocalDate.of(2026, 12, 4);
        LocalDate expectedStart = LocalDate.of(2026, 12, 1);
        LocalDate expectedEnd = LocalDate.of(2026, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, expectedStart, expectedEnd))
                .thenReturn(List.of(
                        new TestCategoryProjection(5L, "Food", "utensils", "#FF6B6B", new BigDecimal("600.00"), 6L),
                        new TestCategoryProjection(8L, "Transport", "car", "#4ECDC4", new BigDecimal("400.00"), 4L)
                ));

        CategoryAnalyticsResponse response = analyticsService.getCategoryBreakdown(
                "khanhpham", null, null, null, referenceDate);

        assertThat(response.getType()).isEqualTo(CategoryType.EXPENSE);
        assertThat(response.getStartDate()).isEqualTo(expectedStart);
        assertThat(response.getEndDate()).isEqualTo(expectedEnd);
        assertThat(response.getCurrencyCode()).isEqualTo("VND");
        assertThat(response.getTotalAmount()).isEqualByComparingTo("1000.00");
        assertThat(response.getCategories()).hasSize(2);

        CategoryBreakdownItem first = response.getCategories().get(0);
        assertThat(first.getCategoryId()).isEqualTo(5L);
        assertThat(first.getCategoryName()).isEqualTo("Food");
        assertThat(first.getIcon()).isEqualTo("utensils");
        assertThat(first.getColor()).isEqualTo("#FF6B6B");
        assertThat(first.getAmount()).isEqualByComparingTo("600.00");
        assertThat(first.getPercentage()).isEqualByComparingTo("60.00");
        assertThat(first.getTransactionCount()).isEqualTo(6L);

        CategoryBreakdownItem second = response.getCategories().get(1);
        assertThat(second.getCategoryId()).isEqualTo(8L);
        assertThat(second.getAmount()).isEqualByComparingTo("400.00");
        assertThat(second.getPercentage()).isEqualByComparingTo("40.00");
    }

    @Test
    void getCategoryBreakdown_incomeWithCustomRange_calculatesHalfUpPercentagesAndSortsDescending() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 31);
        Users usdUser = Users.builder().id(2L).username("usduser").defaultCurrency(" usd ").build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("usduser")).thenReturn(Optional.of(usdUser));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                2L, CategoryType.INCOME, start, end))
                .thenReturn(List.of(
                        new TestCategoryProjection(11L, "Freelance", "laptop", "#111111", new BigDecimal("100.00"), 1L),
                        new TestCategoryProjection(10L, "Salary", "briefcase", "#222222", new BigDecimal("200.00"), 2L)
                ));

        CategoryAnalyticsResponse response = analyticsService.getCategoryBreakdown(
                "usduser", CategoryType.INCOME, start, end);

        assertThat(response.getType()).isEqualTo(CategoryType.INCOME);
        assertThat(response.getStartDate()).isEqualTo(start);
        assertThat(response.getEndDate()).isEqualTo(end);
        assertThat(response.getCurrencyCode()).isEqualTo("USD");
        assertThat(response.getTotalAmount()).isEqualByComparingTo("300.00");
        assertThat(response.getCategories()).hasSize(2);
        assertThat(response.getCategories().get(0).getCategoryName()).isEqualTo("Salary");
        assertThat(response.getCategories().get(0).getPercentage()).isEqualByComparingTo("66.67");
        assertThat(response.getCategories().get(1).getCategoryName()).isEqualTo("Freelance");
        assertThat(response.getCategories().get(1).getPercentage()).isEqualByComparingTo("33.33");
    }

    @Test
    void getCategoryBreakdown_noTransactions_returnsZeroTotalAndEmptyList() {
        LocalDate start = LocalDate.of(2026, 6, 1);
        LocalDate end = LocalDate.of(2026, 6, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, start, end))
                .thenReturn(List.of());

        CategoryAnalyticsResponse response = analyticsService.getCategoryBreakdown(
                "khanhpham", CategoryType.EXPENSE, start, end);

        assertThat(response.getTotalAmount()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.getCategories()).isEmpty();
    }

    @Test
    void getCategoryBreakdown_zeroTotalAmountWithProjection_avoidsDivisionByZero() {
        LocalDate start = LocalDate.of(2026, 6, 1);
        LocalDate end = LocalDate.of(2026, 6, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, start, end))
                .thenReturn(List.of(
                        new TestCategoryProjection(5L, "Food", null, null, null, null)
                ));

        CategoryAnalyticsResponse response = analyticsService.getCategoryBreakdown(
                "khanhpham", CategoryType.EXPENSE, start, end);

        assertThat(response.getTotalAmount()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.getCategories()).hasSize(1);
        assertThat(response.getCategories().get(0).getAmount()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.getCategories().get(0).getPercentage()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.getCategories().get(0).getTransactionCount()).isZero();
    }

    @Test
    void getCategoryBreakdown_onlyStartDateProvided_throwsIllegalArgumentException() {
        LocalDate start = LocalDate.of(2026, 5, 10);

        assertThatThrownBy(() -> analyticsService.getCategoryBreakdown("khanhpham", CategoryType.EXPENSE, start, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Both startDate and endDate must be provided together");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getCategoryBreakdown_endDateBeforeStartDate_throwsIllegalArgumentException() {
        LocalDate start = LocalDate.of(2026, 5, 10);
        LocalDate end = LocalDate.of(2026, 5, 9);

        assertThatThrownBy(() -> analyticsService.getCategoryBreakdown("khanhpham", CategoryType.EXPENSE, start, end))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("End date must not be before start date");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getCategoryBreakdown_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyticsService.getCategoryBreakdown(
                "missing", CategoryType.EXPENSE, null, null, LocalDate.of(2026, 12, 4)))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("User not found with username: missing");

        verify(usersRepository).findByUsernameAndDeletedAtIsNull("missing");
        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getBalanceHistory_netWorthDaily_aggregatesAllAccountsAndAccumulatesBalance() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 3);

        Accounts cash = Accounts.builder().id(10L).name("Cash").currencyCode("VND")
                .initialBalance(new BigDecimal("1000.00")).build();
        Accounts bank = Accounts.builder().id(11L).name("Bank").currencyCode("VND")
                .initialBalance(new BigDecimal("4000.00")).build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(accountsRepository.findByUserIdAndDeletedAtIsNull(1L)).thenReturn(List.of(cash, bank));
        when(transactionsRepository.sumSignedNetAmountByUserAndOptionalAccountBeforeDate(1L, null, start))
                .thenReturn(new BigDecimal("500.00"));
        when(transactionsRepository.findDailyCashFlowByUserAndOptionalAccountAndDateBetween(1L, null, start, end))
                .thenReturn(List.of(
                        new TestDailyCashFlowProjection(LocalDate.of(2026, 12, 1), new BigDecimal("200.00"), new BigDecimal("50.00")),
                        new TestDailyCashFlowProjection(LocalDate.of(2026, 12, 3), BigDecimal.ZERO, new BigDecimal("100.00"))
                ));

        BalanceHistoryResponse response = analyticsService.getBalanceHistory(
                "khanhpham", null, start, end, AnalyticsPeriod.DAILY, LocalDate.of(2026, 12, 4));

        assertThat(response.getAccountId()).isNull();
        assertThat(response.getAccountName()).isNull();
        assertThat(response.getInterval()).isEqualTo(AnalyticsPeriod.DAILY);
        assertThat(response.getStartDate()).isEqualTo(start);
        assertThat(response.getEndDate()).isEqualTo(end);
        assertThat(response.getCurrencyCode()).isEqualTo("VND");
        assertThat(response.getOpeningBalance()).isEqualByComparingTo("5500.00");
        assertThat(response.getClosingBalance()).isEqualByComparingTo("5550.00");
        assertThat(response.getNetChange()).isEqualByComparingTo("50.00");
        assertThat(response.getPoints()).hasSize(3);

        BalanceHistoryPoint day1 = response.getPoints().get(0);
        assertThat(day1.getDate()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(day1.getIncome()).isEqualByComparingTo("200.00");
        assertThat(day1.getExpense()).isEqualByComparingTo("50.00");
        assertThat(day1.getNetChange()).isEqualByComparingTo("150.00");
        assertThat(day1.getBalance()).isEqualByComparingTo("5650.00");

        BalanceHistoryPoint day2 = response.getPoints().get(1);
        assertThat(day2.getDate()).isEqualTo(LocalDate.of(2026, 12, 2));
        assertThat(day2.getNetChange()).isEqualByComparingTo("0.00");
        assertThat(day2.getBalance()).isEqualByComparingTo("5650.00");

        BalanceHistoryPoint day3 = response.getPoints().get(2);
        assertThat(day3.getDate()).isEqualTo(LocalDate.of(2026, 12, 3));
        assertThat(day3.getExpense()).isEqualByComparingTo("100.00");
        assertThat(day3.getBalance()).isEqualByComparingTo("5550.00");
    }

    @Test
    void getBalanceHistory_singleAccountWeekly_bucketsByCalendarWeekAndUsesAccountCurrency() {
        // 2026-12-04 is Friday; 2026-12-06 is Sunday; 2026-12-07..2026-12-10 is next week
        LocalDate start = LocalDate.of(2026, 12, 4);
        LocalDate end = LocalDate.of(2026, 12, 10);

        Accounts usdAccount = Accounts.builder().id(10L).name("USD Checking").currencyCode("USD")
                .initialBalance(new BigDecimal("1000.00")).build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(usdAccount));
        when(transactionsRepository.sumSignedNetAmountByUserAndOptionalAccountBeforeDate(1L, 10L, start))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.findDailyCashFlowByUserAndOptionalAccountAndDateBetween(1L, 10L, start, end))
                .thenReturn(List.of(
                        new TestDailyCashFlowProjection(LocalDate.of(2026, 12, 5), new BigDecimal("300.00"), BigDecimal.ZERO),
                        new TestDailyCashFlowProjection(LocalDate.of(2026, 12, 8), BigDecimal.ZERO, new BigDecimal("120.00"))
                ));

        BalanceHistoryResponse response = analyticsService.getBalanceHistory(
                "khanhpham", 10L, start, end, AnalyticsPeriod.WEEKLY, LocalDate.of(2026, 12, 4));

        assertThat(response.getAccountId()).isEqualTo(10L);
        assertThat(response.getAccountName()).isEqualTo("USD Checking");
        assertThat(response.getCurrencyCode()).isEqualTo("USD");
        assertThat(response.getInterval()).isEqualTo(AnalyticsPeriod.WEEKLY);
        assertThat(response.getPoints()).hasSize(2);

        BalanceHistoryPoint week1 = response.getPoints().get(0);
        assertThat(week1.getPeriodStart()).isEqualTo(LocalDate.of(2026, 12, 4));
        assertThat(week1.getPeriodEnd()).isEqualTo(LocalDate.of(2026, 12, 6));
        assertThat(week1.getDate()).isEqualTo(LocalDate.of(2026, 12, 6));
        assertThat(week1.getBalance()).isEqualByComparingTo("1300.00");

        BalanceHistoryPoint week2 = response.getPoints().get(1);
        assertThat(week2.getPeriodStart()).isEqualTo(LocalDate.of(2026, 12, 7));
        assertThat(week2.getPeriodEnd()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(week2.getBalance()).isEqualByComparingTo("1180.00");
        assertThat(response.getClosingBalance()).isEqualByComparingTo("1180.00");
    }

    @Test
    void getBalanceHistory_monthlyAndYearlyIntervals_bucketCorrectly() {
        LocalDate start = LocalDate.of(2025, 12, 15);
        LocalDate end = LocalDate.of(2026, 2, 10);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(accountsRepository.findByUserIdAndDeletedAtIsNull(1L)).thenReturn(List.of());
        when(transactionsRepository.sumSignedNetAmountByUserAndOptionalAccountBeforeDate(1L, null, start))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.findDailyCashFlowByUserAndOptionalAccountAndDateBetween(1L, null, start, end))
                .thenReturn(List.of(
                        new TestDailyCashFlowProjection(LocalDate.of(2025, 12, 20), new BigDecimal("100.00"), BigDecimal.ZERO),
                        new TestDailyCashFlowProjection(LocalDate.of(2026, 1, 15), new BigDecimal("200.00"), BigDecimal.ZERO)
                ));

        BalanceHistoryResponse monthly = analyticsService.getBalanceHistory(
                "khanhpham", null, start, end, AnalyticsPeriod.MONTHLY, LocalDate.of(2026, 2, 10));
        assertThat(monthly.getPoints()).hasSize(3);
        assertThat(monthly.getPoints().get(0).getPeriodEnd()).isEqualTo(LocalDate.of(2025, 12, 31));
        assertThat(monthly.getPoints().get(1).getPeriodEnd()).isEqualTo(LocalDate.of(2026, 1, 31));
        assertThat(monthly.getPoints().get(2).getPeriodEnd()).isEqualTo(LocalDate.of(2026, 2, 10));

        BalanceHistoryResponse yearly = analyticsService.getBalanceHistory(
                "khanhpham", null, start, end, AnalyticsPeriod.YEARLY, LocalDate.of(2026, 2, 10));
        assertThat(yearly.getPoints()).hasSize(2);
        assertThat(yearly.getPoints().get(0).getPeriodEnd()).isEqualTo(LocalDate.of(2025, 12, 31));
        assertThat(yearly.getPoints().get(0).getBalance()).isEqualByComparingTo("100.00");
        assertThat(yearly.getPoints().get(1).getPeriodEnd()).isEqualTo(LocalDate.of(2026, 2, 10));
        assertThat(yearly.getPoints().get(1).getBalance()).isEqualByComparingTo("300.00");
    }

    @Test
    void getBalanceHistory_whenNoDatesOrIntervalProvided_defaultsToCurrentMonthAndDaily() {
        LocalDate referenceDate = LocalDate.of(2026, 2, 15);
        LocalDate expectedStart = LocalDate.of(2026, 2, 1);
        LocalDate expectedEnd = LocalDate.of(2026, 2, 28);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(accountsRepository.findByUserIdAndDeletedAtIsNull(1L)).thenReturn(List.of());
        when(transactionsRepository.sumSignedNetAmountByUserAndOptionalAccountBeforeDate(1L, null, expectedStart))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.findDailyCashFlowByUserAndOptionalAccountAndDateBetween(1L, null, expectedStart, expectedEnd))
                .thenReturn(List.of());

        BalanceHistoryResponse response = analyticsService.getBalanceHistory(
                "khanhpham", null, null, null, null, referenceDate);

        assertThat(response.getInterval()).isEqualTo(AnalyticsPeriod.DAILY);
        assertThat(response.getStartDate()).isEqualTo(expectedStart);
        assertThat(response.getEndDate()).isEqualTo(expectedEnd);
        assertThat(response.getPoints()).hasSize(28);
        assertThat(response.getOpeningBalance()).isEqualByComparingTo("0.00");
        assertThat(response.getClosingBalance()).isEqualByComparingTo("0.00");
    }

    @Test
    void getBalanceHistory_whenAccountNotFound_throwsAccountNotFoundException() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyticsService.getBalanceHistory(
                "khanhpham", 99L, start, end, AnalyticsPeriod.DAILY, LocalDate.of(2026, 12, 4)))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessage("Account not found with id: 99");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getBalanceHistory_onlyStartDateProvided_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> analyticsService.getBalanceHistory(
                "khanhpham", null, LocalDate.of(2026, 12, 1), null, AnalyticsPeriod.DAILY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Both startDate and endDate must be provided together");

        verifyNoInteractions(usersRepository, accountsRepository, transactionsRepository);
    }

    @Test
    void getBalanceHistory_endDateBeforeStartDate_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> analyticsService.getBalanceHistory(
                "khanhpham", null, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1), AnalyticsPeriod.DAILY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("End date must not be before start date");

        verifyNoInteractions(usersRepository, accountsRepository, transactionsRepository);
    }

    @Test
    void getTopCategories_whenNoParamsProvided_defaultsToLimitFiveCurrentMonthAndExpense() {
        LocalDate referenceDate = LocalDate.of(2026, 12, 4);
        LocalDate expectedStart = LocalDate.of(2026, 12, 1);
        LocalDate expectedEnd = LocalDate.of(2026, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, expectedStart, expectedEnd))
                .thenReturn(List.of(
                        new TestCategoryProjection(5L, "Food", "utensils", "#FF6B6B", new BigDecimal("600.00"), 6L),
                        new TestCategoryProjection(8L, "Transport", "car", "#4ECDC4", new BigDecimal("400.00"), 4L)
                ));

        TopCategoriesResponse response = analyticsService.getTopCategories(
                "khanhpham", null, null, null, referenceDate);

        assertThat(response.getStartDate()).isEqualTo(expectedStart);
        assertThat(response.getEndDate()).isEqualTo(expectedEnd);
        assertThat(response.getCurrencyCode()).isEqualTo("VND");
        assertThat(response.getLimit()).isEqualTo(5);
        assertThat(response.getTotalCategories()).isEqualTo(2);
        assertThat(response.getTotalExpense()).isEqualByComparingTo("1000.00");
        assertThat(response.getTopCategoriesTotal()).isEqualByComparingTo("1000.00");
        assertThat(response.getCategories()).hasSize(2);
        assertThat(response.getCategories().get(0).getCategoryName()).isEqualTo("Food");
        assertThat(response.getCategories().get(0).getPercentage()).isEqualByComparingTo("60.00");
        assertThat(response.getCategories().get(1).getCategoryName()).isEqualTo("Transport");
        assertThat(response.getCategories().get(1).getPercentage()).isEqualByComparingTo("40.00");
        verify(transactionsRepository).findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, expectedStart, expectedEnd);
    }

    @Test
    void getTopCategories_whenFewerCategoriesThanLimit_returnsAllAndTopTotalEqualsTotalExpense() {
        LocalDate start = LocalDate.of(2026, 5, 1);
        LocalDate end = LocalDate.of(2026, 5, 31);
        Users usdUser = Users.builder().id(2L).username("usduser").defaultCurrency(" usd ").build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("usduser")).thenReturn(Optional.of(usdUser));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                2L, CategoryType.EXPENSE, start, end))
                .thenReturn(List.of(
                        new TestCategoryProjection(3L, "Utilities", "bolt", "#AAAAAA", new BigDecimal("100.00"), 1L),
                        new TestCategoryProjection(1L, "Food", "utensils", "#BBBBBB", new BigDecimal("200.00"), 2L)
                ));

        TopCategoriesResponse response = analyticsService.getTopCategories("usduser", 5, start, end);

        assertThat(response.getCurrencyCode()).isEqualTo("USD");
        assertThat(response.getLimit()).isEqualTo(5);
        assertThat(response.getTotalCategories()).isEqualTo(2);
        assertThat(response.getTotalExpense()).isEqualByComparingTo("300.00");
        assertThat(response.getTopCategoriesTotal()).isEqualByComparingTo(response.getTotalExpense());
        assertThat(response.getCategories()).hasSize(2);
        assertThat(response.getCategories().get(0).getCategoryId()).isEqualTo(1L);
        assertThat(response.getCategories().get(0).getPercentage()).isEqualByComparingTo("66.67");
        assertThat(response.getCategories().get(1).getCategoryId()).isEqualTo(3L);
        assertThat(response.getCategories().get(1).getPercentage()).isEqualByComparingTo("33.33");
    }

    @Test
    void getTopCategories_whenMoreCategoriesThanLimit_truncatesToLimitAndComputesPercentageAgainstTotalExpense() {
        LocalDate start = LocalDate.of(2026, 4, 1);
        LocalDate end = LocalDate.of(2026, 4, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, start, end))
                .thenReturn(List.of(
                        new TestCategoryProjection(1L, "Utilities", "bolt", "#111111", new BigDecimal("100.00"), 2L),
                        new TestCategoryProjection(2L, "Food", "utensils", "#222222", new BigDecimal("400.00"), 10L),
                        new TestCategoryProjection(3L, "Transport", "car", "#333333", new BigDecimal("200.00"), 5L),
                        new TestCategoryProjection(4L, "Rent", "home", "#444444", new BigDecimal("300.00"), 1L)
                ));

        TopCategoriesResponse response = analyticsService.getTopCategories("khanhpham", 2, start, end);

        assertThat(response.getLimit()).isEqualTo(2);
        assertThat(response.getTotalCategories()).isEqualTo(4);
        assertThat(response.getTotalExpense()).isEqualByComparingTo("1000.00");
        assertThat(response.getTopCategoriesTotal()).isEqualByComparingTo("700.00");
        assertThat(response.getCategories()).hasSize(2);

        CategoryBreakdownItem first = response.getCategories().get(0);
        assertThat(first.getCategoryId()).isEqualTo(2L);
        assertThat(first.getCategoryName()).isEqualTo("Food");
        assertThat(first.getAmount()).isEqualByComparingTo("400.00");
        assertThat(first.getPercentage()).isEqualByComparingTo("40.00");

        CategoryBreakdownItem second = response.getCategories().get(1);
        assertThat(second.getCategoryId()).isEqualTo(4L);
        assertThat(second.getCategoryName()).isEqualTo("Rent");
        assertThat(second.getAmount()).isEqualByComparingTo("300.00");
        assertThat(second.getPercentage()).isEqualByComparingTo("30.00");
    }

    @Test
    void getTopCategories_equalAmounts_breaksTiesByNameIgnoreCaseThenCategoryId() {
        LocalDate start = LocalDate.of(2026, 4, 1);
        LocalDate end = LocalDate.of(2026, 4, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, start, end))
                .thenReturn(List.of(
                        new TestCategoryProjection(30L, "utilities", "bolt", "#111111", new BigDecimal("250.00"), 1L),
                        new TestCategoryProjection(20L, "Dining", "utensils", "#222222", new BigDecimal("250.00"), 2L),
                        new TestCategoryProjection(5L, "Entertainment", "film", "#333333", new BigDecimal("250.00"), 3L),
                        new TestCategoryProjection(10L, "dining", "utensils", "#444444", new BigDecimal("250.00"), 4L)
                ));

        TopCategoriesResponse response = analyticsService.getTopCategories("khanhpham", 5, start, end);

        assertThat(response.getCategories())
                .extracting(CategoryBreakdownItem::getCategoryId)
                .containsExactly(10L, 20L, 5L, 30L);
    }

    @Test
    void getTopCategories_boundaryLimitsOneAndFifty_succeed() {
        LocalDate start = LocalDate.of(2026, 4, 1);
        LocalDate end = LocalDate.of(2026, 4, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, start, end))
                .thenReturn(List.of(
                        new TestCategoryProjection(1L, "Food", "utensils", "#111111", new BigDecimal("300.00"), 3L),
                        new TestCategoryProjection(2L, "Transport", "car", "#222222", new BigDecimal("100.00"), 1L)
                ));

        TopCategoriesResponse limitOne = analyticsService.getTopCategories("khanhpham", 1, start, end);
        assertThat(limitOne.getLimit()).isEqualTo(1);
        assertThat(limitOne.getTotalCategories()).isEqualTo(2);
        assertThat(limitOne.getTotalExpense()).isEqualByComparingTo("400.00");
        assertThat(limitOne.getTopCategoriesTotal()).isEqualByComparingTo("300.00");
        assertThat(limitOne.getCategories()).hasSize(1);

        TopCategoriesResponse limitFifty = analyticsService.getTopCategories("khanhpham", 50, start, end);
        assertThat(limitFifty.getLimit()).isEqualTo(50);
        assertThat(limitFifty.getTotalCategories()).isEqualTo(2);
        assertThat(limitFifty.getTopCategoriesTotal()).isEqualByComparingTo("400.00");
        assertThat(limitFifty.getCategories()).hasSize(2);
    }

    @Test
    void getTopCategories_emptyAndZeroAmountTransactions_avoidsDivisionByZero() {
        LocalDate start = LocalDate.of(2026, 6, 1);
        LocalDate end = LocalDate.of(2026, 6, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, start, end))
                .thenReturn(List.of());

        TopCategoriesResponse emptyResponse = analyticsService.getTopCategories("khanhpham", 5, start, end);
        assertThat(emptyResponse.getTotalCategories()).isZero();
        assertThat(emptyResponse.getTotalExpense()).isEqualTo(new BigDecimal("0.00"));
        assertThat(emptyResponse.getTopCategoriesTotal()).isEqualTo(new BigDecimal("0.00"));
        assertThat(emptyResponse.getCategories()).isEmpty();

        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, start, end))
                .thenReturn(List.of(
                        new TestCategoryProjection(5L, "Food", null, null, null, null),
                        new TestCategoryProjection(6L, "Misc", null, null, BigDecimal.ZERO, 0L)
                ));

        TopCategoriesResponse zeroResponse = analyticsService.getTopCategories("khanhpham", 5, start, end);
        assertThat(zeroResponse.getTotalCategories()).isEqualTo(2);
        assertThat(zeroResponse.getTotalExpense()).isEqualTo(new BigDecimal("0.00"));
        assertThat(zeroResponse.getTopCategoriesTotal()).isEqualTo(new BigDecimal("0.00"));
        assertThat(zeroResponse.getCategories()).hasSize(2);
        assertThat(zeroResponse.getCategories().get(0).getAmount()).isEqualTo(new BigDecimal("0.00"));
        assertThat(zeroResponse.getCategories().get(0).getPercentage()).isEqualTo(new BigDecimal("0.00"));
        assertThat(zeroResponse.getCategories().get(0).getTransactionCount()).isZero();
    }

    @Test
    void getTopCategories_invalidLimits_throwsIllegalArgumentExceptionWithoutRepoInteractions() {
        LocalDate start = LocalDate.of(2026, 6, 1);
        LocalDate end = LocalDate.of(2026, 6, 30);

        assertThatThrownBy(() -> analyticsService.getTopCategories("khanhpham", 0, start, end))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Limit must be between 1 and 50");

        assertThatThrownBy(() -> analyticsService.getTopCategories("khanhpham", -1, start, end))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Limit must be between 1 and 50");

        assertThatThrownBy(() -> analyticsService.getTopCategories("khanhpham", 51, start, end))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Limit must be between 1 and 50");

        verifyNoInteractions(usersRepository, transactionsRepository);
    }

    @Test
    void getTopCategories_onlyStartDateOrOnlyEndDateProvided_throwsIllegalArgumentExceptionWithoutRepoInteractions() {
        LocalDate date = LocalDate.of(2026, 5, 10);

        assertThatThrownBy(() -> analyticsService.getTopCategories("khanhpham", 5, date, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Both startDate and endDate must be provided together");

        assertThatThrownBy(() -> analyticsService.getTopCategories("khanhpham", 5, null, date))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Both startDate and endDate must be provided together");

        verifyNoInteractions(usersRepository, transactionsRepository);
    }

    @Test
    void getTopCategories_endDateBeforeStartDate_throwsIllegalArgumentExceptionWithoutRepoInteractions() {
        LocalDate start = LocalDate.of(2026, 5, 10);
        LocalDate end = LocalDate.of(2026, 5, 9);

        assertThatThrownBy(() -> analyticsService.getTopCategories("khanhpham", 5, start, end))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("End date must not be before start date");

        verifyNoInteractions(usersRepository, transactionsRepository);
    }

    @Test
    void getTopCategories_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyticsService.getTopCategories(
                "missing", null, null, null, LocalDate.of(2026, 12, 4)))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("User not found with username: missing");

        verify(usersRepository).findByUsernameAndDeletedAtIsNull("missing");
        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getPeriodComparison_whenNoParamsProvided_defaultsToMonthlyUsingReferenceDate() {
        LocalDate referenceDate = LocalDate.of(2026, 12, 4);
        LocalDate currentStart = LocalDate.of(2026, 12, 1);
        LocalDate currentEnd = LocalDate.of(2026, 12, 31);
        LocalDate previousStart = LocalDate.of(2026, 11, 1);
        LocalDate previousEnd = LocalDate.of(2026, 11, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        stubPeriodMetrics(1L, currentStart, currentEnd, "1500.00", "900.00", 12L);
        stubPeriodMetrics(1L, previousStart, previousEnd, "1000.00", "700.00", 10L);

        PeriodComparisonResponse response = analyticsService.getPeriodComparison(
                "khanhpham", null, null, referenceDate);

        assertThat(response.getPeriod()).isEqualTo(AnalyticsPeriod.MONTHLY);
        assertThat(response.getReferenceDate()).isEqualTo(referenceDate);
        assertThat(response.getCurrencyCode()).isEqualTo("VND");

        PeriodMetricsSummary current = response.getCurrentPeriod();
        assertThat(current.getStartDate()).isEqualTo(currentStart);
        assertThat(current.getEndDate()).isEqualTo(currentEnd);
        assertThat(current.getTotalIncome()).isEqualByComparingTo("1500.00");
        assertThat(current.getTotalExpense()).isEqualByComparingTo("900.00");
        assertThat(current.getNetCashFlow()).isEqualByComparingTo("600.00");
        assertThat(current.getSavingsRate()).isEqualByComparingTo("40.00");
        assertThat(current.getTransactionCount()).isEqualTo(12L);

        PeriodMetricsSummary previous = response.getPreviousPeriod();
        assertThat(previous.getStartDate()).isEqualTo(previousStart);
        assertThat(previous.getEndDate()).isEqualTo(previousEnd);
        assertThat(previous.getNetCashFlow()).isEqualByComparingTo("300.00");
        assertThat(previous.getSavingsRate()).isEqualByComparingTo("30.00");
        assertThat(previous.getTransactionCount()).isEqualTo(10L);

        assertDelta(response.getIncome(), "1500.00", "1000.00", "500.00", "50.00");
        assertDelta(response.getExpense(), "900.00", "700.00", "200.00", "28.57");
        assertDelta(response.getNetCashFlow(), "600.00", "300.00", "300.00", "100.00");
        assertDelta(response.getSavingsRate(), "40.00", "30.00", "10.00", "33.33");
        assertThat(response.getTransactionCountChange()).isEqualTo(2L);
    }

    @Test
    void getPeriodComparison_monthlyNonLeapFebruaryBoundary_computesExactMonthBounds() {
        LocalDate date = LocalDate.of(2026, 3, 31);
        LocalDate currentStart = LocalDate.of(2026, 3, 1);
        LocalDate currentEnd = LocalDate.of(2026, 3, 31);
        LocalDate previousStart = LocalDate.of(2026, 2, 1);
        LocalDate previousEnd = LocalDate.of(2026, 2, 28);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        stubPeriodMetrics(1L, currentStart, currentEnd, "15000000.00", "9000000.00", 24L);
        stubPeriodMetrics(1L, previousStart, previousEnd, "12000000.00", "8000000.00", 20L);

        PeriodComparisonResponse response = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, date);

        assertThat(response.getPeriod()).isEqualTo(AnalyticsPeriod.MONTHLY);
        assertThat(response.getReferenceDate()).isEqualTo(date);
        assertThat(response.getCurrentPeriod().getStartDate()).isEqualTo(currentStart);
        assertThat(response.getCurrentPeriod().getEndDate()).isEqualTo(currentEnd);
        assertThat(response.getPreviousPeriod().getStartDate()).isEqualTo(previousStart);
        assertThat(response.getPreviousPeriod().getEndDate()).isEqualTo(previousEnd);
        assertDelta(response.getIncome(), "15000000.00", "12000000.00", "3000000.00", "25.00");
        assertDelta(response.getExpense(), "9000000.00", "8000000.00", "1000000.00", "12.50");
        assertDelta(response.getNetCashFlow(), "6000000.00", "4000000.00", "2000000.00", "50.00");
        assertDelta(response.getSavingsRate(), "40.00", "33.33", "6.67", "20.01");
        assertThat(response.getTransactionCountChange()).isEqualTo(4L);
    }

    @Test
    void getPeriodComparison_monthlyLeapYearFebruaryBoundary_uses29Days() {
        LocalDate date = LocalDate.of(2024, 3, 31);
        LocalDate currentStart = LocalDate.of(2024, 3, 1);
        LocalDate currentEnd = LocalDate.of(2024, 3, 31);
        LocalDate previousStart = LocalDate.of(2024, 2, 1);
        LocalDate previousEnd = LocalDate.of(2024, 2, 29);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        stubPeriodMetrics(1L, currentStart, currentEnd, "1000.00", "500.00", 4L);
        stubPeriodMetrics(1L, previousStart, previousEnd, "800.00", "400.00", 3L);

        PeriodComparisonResponse response = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, date);

        assertThat(response.getCurrentPeriod().getStartDate()).isEqualTo(currentStart);
        assertThat(response.getCurrentPeriod().getEndDate()).isEqualTo(currentEnd);
        assertThat(response.getPreviousPeriod().getStartDate()).isEqualTo(previousStart);
        assertThat(response.getPreviousPeriod().getEndDate()).isEqualTo(previousEnd);
        assertThat(response.getTransactionCountChange()).isEqualTo(1L);
    }

    @Test
    void getPeriodComparison_monthlyJanuaryYearRollover_comparesAgainstPreviousDecember() {
        LocalDate date = LocalDate.of(2026, 1, 15);
        LocalDate currentStart = LocalDate.of(2026, 1, 1);
        LocalDate currentEnd = LocalDate.of(2026, 1, 31);
        LocalDate previousStart = LocalDate.of(2025, 12, 1);
        LocalDate previousEnd = LocalDate.of(2025, 12, 31);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        stubPeriodMetrics(1L, currentStart, currentEnd, "2000.00", "1500.00", 10L);
        stubPeriodMetrics(1L, previousStart, previousEnd, "2500.00", "1000.00", 15L);

        PeriodComparisonResponse response = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, date);

        assertThat(response.getCurrentPeriod().getStartDate()).isEqualTo(currentStart);
        assertThat(response.getCurrentPeriod().getEndDate()).isEqualTo(currentEnd);
        assertThat(response.getPreviousPeriod().getStartDate()).isEqualTo(previousStart);
        assertThat(response.getPreviousPeriod().getEndDate()).isEqualTo(previousEnd);
        assertDelta(response.getIncome(), "2000.00", "2500.00", "-500.00", "-20.00");
        assertDelta(response.getExpense(), "1500.00", "1000.00", "500.00", "50.00");
        assertDelta(response.getNetCashFlow(), "500.00", "1500.00", "-1000.00", "-66.67");
        assertDelta(response.getSavingsRate(), "25.00", "60.00", "-35.00", "-58.33");
        assertThat(response.getTransactionCountChange()).isEqualTo(-5L);
    }

    @Test
    void getPeriodComparison_yearlyOnLeapDay_comparesFullCalendarYears() {
        LocalDate date = LocalDate.of(2024, 2, 29);
        LocalDate currentStart = LocalDate.of(2024, 1, 1);
        LocalDate currentEnd = LocalDate.of(2024, 12, 31);
        LocalDate previousStart = LocalDate.of(2023, 1, 1);
        LocalDate previousEnd = LocalDate.of(2023, 12, 31);
        Users usdUser = Users.builder().id(2L).username("usduser").defaultCurrency(" usd ").build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("usduser")).thenReturn(Optional.of(usdUser));
        stubPeriodMetrics(2L, currentStart, currentEnd, "24000.00", "18000.00", 120L);
        stubPeriodMetrics(2L, previousStart, previousEnd, "20000.00", "16000.00", 100L);

        PeriodComparisonResponse response = analyticsService.getPeriodComparison(
                "usduser", AnalyticsPeriod.YEARLY, date);

        assertThat(response.getPeriod()).isEqualTo(AnalyticsPeriod.YEARLY);
        assertThat(response.getReferenceDate()).isEqualTo(date);
        assertThat(response.getCurrencyCode()).isEqualTo("USD");
        assertThat(response.getCurrentPeriod().getStartDate()).isEqualTo(currentStart);
        assertThat(response.getCurrentPeriod().getEndDate()).isEqualTo(currentEnd);
        assertThat(response.getPreviousPeriod().getStartDate()).isEqualTo(previousStart);
        assertThat(response.getPreviousPeriod().getEndDate()).isEqualTo(previousEnd);
        assertDelta(response.getIncome(), "24000.00", "20000.00", "4000.00", "20.00");
        assertDelta(response.getExpense(), "18000.00", "16000.00", "2000.00", "12.50");
        assertDelta(response.getNetCashFlow(), "6000.00", "4000.00", "2000.00", "50.00");
        assertDelta(response.getSavingsRate(), "25.00", "20.00", "5.00", "25.00");
        assertThat(response.getTransactionCountChange()).isEqualTo(20L);
    }

    @Test
    void getPeriodComparison_negativeToPositiveFlip_usesAbsolutePreviousDenominatorForPositivePercentageChange() {
        LocalDate date = LocalDate.of(2026, 5, 10);
        LocalDate currentStart = LocalDate.of(2026, 5, 1);
        LocalDate currentEnd = LocalDate.of(2026, 5, 31);
        LocalDate previousStart = LocalDate.of(2026, 4, 1);
        LocalDate previousEnd = LocalDate.of(2026, 4, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        // Current: netCashFlow = +50.00, savingsRate = +25.00
        stubPeriodMetrics(1L, currentStart, currentEnd, "200.00", "150.00", 8L);
        // Previous: netCashFlow = -100.00, savingsRate = -100.00
        stubPeriodMetrics(1L, previousStart, previousEnd, "100.00", "200.00", 5L);

        PeriodComparisonResponse response = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, date);

        assertDelta(response.getNetCashFlow(), "50.00", "-100.00", "150.00", "150.00");
        assertDelta(response.getSavingsRate(), "25.00", "-100.00", "125.00", "125.00");
        assertThat(response.getTransactionCountChange()).isEqualTo(3L);
    }

    @Test
    void getPeriodComparison_negativeToDeeperNegative_yieldsNegativeChangeAndNegativePercentageChange() {
        LocalDate date = LocalDate.of(2026, 5, 10);
        LocalDate currentStart = LocalDate.of(2026, 5, 1);
        LocalDate currentEnd = LocalDate.of(2026, 5, 31);
        LocalDate previousStart = LocalDate.of(2026, 4, 1);
        LocalDate previousEnd = LocalDate.of(2026, 4, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        // Current: netCashFlow = -200.00, savingsRate = -200.00
        stubPeriodMetrics(1L, currentStart, currentEnd, "100.00", "300.00", 4L);
        // Previous: netCashFlow = -100.00, savingsRate = -100.00
        stubPeriodMetrics(1L, previousStart, previousEnd, "100.00", "200.00", 6L);

        PeriodComparisonResponse response = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, date);

        assertDelta(response.getNetCashFlow(), "-200.00", "-100.00", "-100.00", "-100.00");
        assertDelta(response.getSavingsRate(), "-200.00", "-100.00", "-100.00", "-100.00");
        assertThat(response.getTransactionCountChange()).isEqualTo(-2L);
    }

    @Test
    void getPeriodComparison_zeroPreviousBaseline_returnsZeroPercentageChangeWithoutDivisionByZero() {
        LocalDate date = LocalDate.of(2026, 5, 10);
        LocalDate currentStart = LocalDate.of(2026, 5, 1);
        LocalDate currentEnd = LocalDate.of(2026, 5, 31);
        LocalDate previousStart = LocalDate.of(2026, 4, 1);
        LocalDate previousEnd = LocalDate.of(2026, 4, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        stubPeriodMetrics(1L, currentStart, currentEnd, "500.00", "200.00", 3L);
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.INCOME, previousStart, previousEnd)).thenReturn(null);
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, previousStart, previousEnd)).thenReturn(null);
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                1L, previousStart, previousEnd)).thenReturn(0L);

        PeriodComparisonResponse response = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, date);

        assertDelta(response.getIncome(), "500.00", "0.00", "500.00", "0.00");
        assertDelta(response.getExpense(), "200.00", "0.00", "200.00", "0.00");
        assertDelta(response.getNetCashFlow(), "300.00", "0.00", "300.00", "0.00");
        assertDelta(response.getSavingsRate(), "60.00", "0.00", "60.00", "0.00");
        assertThat(response.getTransactionCountChange()).isEqualTo(3L);
    }

    @Test
    void getPeriodComparison_unsupportedPeriod_throwsIllegalArgumentExceptionWithoutRepoInteractions() {
        LocalDate date = LocalDate.of(2026, 5, 10);

        assertThatThrownBy(() -> analyticsService.getPeriodComparison("khanhpham", AnalyticsPeriod.DAILY, date))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Comparison period must be MONTHLY or YEARLY");

        assertThatThrownBy(() -> analyticsService.getPeriodComparison("khanhpham", AnalyticsPeriod.WEEKLY, date))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Comparison period must be MONTHLY or YEARLY");

        verifyNoInteractions(usersRepository, transactionsRepository);
    }

    @Test
    void getPeriodComparison_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyticsService.getPeriodComparison(
                "missing", AnalyticsPeriod.MONTHLY, LocalDate.of(2026, 12, 4)))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("User not found with username: missing");

        verify(usersRepository).findByUsernameAndDeletedAtIsNull("missing");
        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void transactionsRepository_balanceHistoryQueries_filterOutSoftDeletedAccounts() throws NoSuchMethodException {
        Method beforeDateMethod = TransactionsRepository.class.getMethod(
                "sumSignedNetAmountByUserAndOptionalAccountBeforeDate", Long.class, Long.class, LocalDate.class);
        Method betweenDatesMethod = TransactionsRepository.class.getMethod(
                "findDailyCashFlowByUserAndOptionalAccountAndDateBetween", Long.class, Long.class, LocalDate.class, LocalDate.class);

        Query beforeQuery = beforeDateMethod.getAnnotation(Query.class);
        Query betweenQuery = betweenDatesMethod.getAnnotation(Query.class);

        assertThat(beforeQuery).isNotNull();
        assertThat(beforeQuery.value()).contains("t.deletedAt IS NULL").contains("t.account.deletedAt IS NULL");
        assertThat(betweenQuery).isNotNull();
        assertThat(betweenQuery.value()).contains("t.deletedAt IS NULL").contains("t.account.deletedAt IS NULL");
    }

    @Test
    void getBalanceHistory_singleDayRangeAndNullAccountFields_handlesClampingAndCurrencyFallback() {
        LocalDate singleDay = LocalDate.of(2026, 5, 15);
        Users eurUser = Users.builder().id(2L).username("euruser").defaultCurrency("eur").build();
        Accounts blankCurrencyAccount = Accounts.builder()
                .id(10L)
                .name("Cash")
                .currencyCode("   ")
                .initialBalance(null)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("euruser")).thenReturn(Optional.of(eurUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 2L)).thenReturn(Optional.of(blankCurrencyAccount));
        when(transactionsRepository.sumSignedNetAmountByUserAndOptionalAccountBeforeDate(2L, 10L, singleDay))
                .thenReturn(null);
        when(transactionsRepository.findDailyCashFlowByUserAndOptionalAccountAndDateBetween(2L, 10L, singleDay, singleDay))
                .thenReturn(List.of(
                        new TestDailyCashFlowProjection(singleDay, new BigDecimal("100.004"), new BigDecimal("25.005"))
                ));

        for (AnalyticsPeriod interval : List.of(AnalyticsPeriod.WEEKLY, AnalyticsPeriod.MONTHLY)) {
            BalanceHistoryResponse response = analyticsService.getBalanceHistory(
                    "euruser", 10L, singleDay, singleDay, interval, singleDay);

            assertThat(response.getCurrencyCode()).isEqualTo("EUR");
            assertThat(response.getOpeningBalance()).isEqualByComparingTo("0.00");
            assertThat(response.getClosingBalance()).isEqualByComparingTo("74.99");
            assertThat(response.getNetChange()).isEqualByComparingTo("74.99");
            assertThat(response.getPoints()).hasSize(1);
            BalanceHistoryPoint point = response.getPoints().get(0);
            assertThat(point.getDate()).isEqualTo(singleDay);
            assertThat(point.getPeriodStart()).isEqualTo(singleDay);
            assertThat(point.getPeriodEnd()).isEqualTo(singleDay);
            assertThat(point.getIncome()).isEqualByComparingTo("100.00");
            assertThat(point.getExpense()).isEqualByComparingTo("25.01");
            assertThat(point.getNetChange()).isEqualByComparingTo("74.99");
            assertThat(point.getBalance()).isEqualByComparingTo("74.99");
        }
    }

    @Test
    void getTopCategories_nullNameOrIdInTiesAndSubCentRounding_handlesNullsLastAndExactTotals() {
        LocalDate singleDay = LocalDate.of(2026, 5, 15);
        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, singleDay, singleDay))
                .thenReturn(List.of(
                        new TestCategoryProjection(20L, "Food", null, null, new BigDecimal("250.00"), 1L),
                        new TestCategoryProjection(5L, null, null, null, new BigDecimal("250.00"), 1L),
                        new TestCategoryProjection(null, "food", null, null, new BigDecimal("250.00"), 1L),
                        new TestCategoryProjection(10L, "food", null, null, new BigDecimal("250.00"), 1L)
                ));

        TopCategoriesResponse tiedResponse = analyticsService.getTopCategories(
                "khanhpham", 4, singleDay, singleDay);

        assertThat(tiedResponse.getTotalCategories()).isEqualTo(4);
        assertThat(tiedResponse.getTotalExpense()).isEqualByComparingTo("1000.00");
        assertThat(tiedResponse.getTopCategoriesTotal()).isEqualByComparingTo("1000.00");
        assertThat(tiedResponse.getCategories())
                .extracting(CategoryBreakdownItem::getCategoryId)
                .containsExactly(10L, 20L, null, 5L);

        when(transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                1L, CategoryType.EXPENSE, singleDay, singleDay))
                .thenReturn(List.of(
                        new TestCategoryProjection(1L, "A", null, null, new BigDecimal("100.005"), 1L),
                        new TestCategoryProjection(2L, "B", null, null, new BigDecimal("100.004"), 1L)
                ));

        TopCategoriesResponse roundedResponse = analyticsService.getTopCategories(
                "khanhpham", 2, singleDay, singleDay);

        assertThat(roundedResponse.getTotalExpense()).isEqualTo(new BigDecimal("200.01"));
        assertThat(roundedResponse.getTopCategoriesTotal()).isEqualTo(new BigDecimal("200.01"));
        assertThat(roundedResponse.getCategories().get(0).getAmount()).isEqualTo(new BigDecimal("100.01"));
        assertThat(roundedResponse.getCategories().get(0).getPercentage()).isEqualTo(new BigDecimal("50.00"));
        assertThat(roundedResponse.getCategories().get(1).getAmount()).isEqualTo(new BigDecimal("100.00"));
        assertThat(roundedResponse.getCategories().get(1).getPercentage()).isEqualTo(new BigDecimal("50.00"));
    }

    @Test
    void getPeriodComparison_positiveToNegativeFlipZeroIncomeNegativeCashFlowAndLargePrecision() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));

        // Positive-to-negative flip & zero tx count change on 31-to-30 month boundary
        LocalDate may31 = LocalDate.of(2026, 5, 31);
        stubPeriodMetrics(1L, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31), "100.00", "150.00", 5L);
        stubPeriodMetrics(1L, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30), "200.00", "100.00", 5L);

        PeriodComparisonResponse flipResponse = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, may31);
        assertDelta(flipResponse.getNetCashFlow(), "-50.00", "100.00", "-150.00", "-150.00");
        assertDelta(flipResponse.getSavingsRate(), "-50.00", "50.00", "-100.00", "-200.00");
        assertThat(flipResponse.getTransactionCountChange()).isZero();

        // Leap-day MONTHLY with 0 income / negative cash flow in previous period
        LocalDate leapDay = LocalDate.of(2024, 2, 29);
        stubPeriodMetrics(1L, LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 29), "200.00", "100.00", 4L);
        stubPeriodMetrics(1L, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31), "0.00", "100.00", 2L);

        PeriodComparisonResponse zeroIncomePrev = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, leapDay);
        assertThat(zeroIncomePrev.getPreviousPeriod().getStartDate()).isEqualTo(LocalDate.of(2024, 1, 1));
        assertThat(zeroIncomePrev.getPreviousPeriod().getEndDate()).isEqualTo(LocalDate.of(2024, 1, 31));
        assertDelta(zeroIncomePrev.getNetCashFlow(), "100.00", "-100.00", "200.00", "200.00");
        assertDelta(zeroIncomePrev.getSavingsRate(), "50.00", "0.00", "50.00", "0.00");

        // Sub-cent previous normalization (-0.004 -> 0.00) & large NUMERIC(18,2) precision without overflow
        LocalDate feb10 = LocalDate.of(2026, 2, 10);
        stubPeriodMetrics(1L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), "9999999999999999.99", "0.00", 1L);
        stubPeriodMetrics(1L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), "0.01", "-0.004", 1L);

        PeriodComparisonResponse precisionResponse = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, feb10);
        assertDelta(precisionResponse.getExpense(), "0.00", "0.00", "0.00", "0.00");
        assertDelta(
                precisionResponse.getIncome(),
                "9999999999999999.99",
                "0.01",
                "9999999999999999.98",
                "99999999999999999800.00");
    }

    @Test
    void getPeriodComparison_yearBoundsGuard_rejectsOverflowAndAcceptsEarliestValidPeriods() {
        String expectedMessage = "Comparison date must keep current and previous periods within years 0001 to 9999";

        assertThatThrownBy(() -> analyticsService.getPeriodComparison("khanhpham", AnalyticsPeriod.MONTHLY, LocalDate.MIN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        assertThatThrownBy(() -> analyticsService.getPeriodComparison("khanhpham", AnalyticsPeriod.YEARLY, LocalDate.MIN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        assertThatThrownBy(() -> analyticsService.getPeriodComparison("khanhpham", AnalyticsPeriod.MONTHLY, LocalDate.MAX))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        assertThatThrownBy(() -> analyticsService.getPeriodComparison("khanhpham", AnalyticsPeriod.YEARLY, LocalDate.MAX))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        assertThatThrownBy(() -> analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, LocalDate.of(1, 1, 15)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        assertThatThrownBy(() -> analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.YEARLY, LocalDate.of(1, 6, 1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);

        verifyNoInteractions(usersRepository, transactionsRepository);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        stubPeriodMetrics(1L, LocalDate.of(1, 2, 1), LocalDate.of(1, 2, 28), "100.00", "50.00", 1L);
        stubPeriodMetrics(1L, LocalDate.of(1, 1, 1), LocalDate.of(1, 1, 31), "80.00", "40.00", 1L);

        PeriodComparisonResponse earliestMonthly = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.MONTHLY, LocalDate.of(1, 2, 1));
        assertThat(earliestMonthly.getCurrentPeriod().getStartDate()).isEqualTo(LocalDate.of(1, 2, 1));
        assertThat(earliestMonthly.getCurrentPeriod().getEndDate()).isEqualTo(LocalDate.of(1, 2, 28));
        assertThat(earliestMonthly.getPreviousPeriod().getStartDate()).isEqualTo(LocalDate.of(1, 1, 1));
        assertThat(earliestMonthly.getPreviousPeriod().getEndDate()).isEqualTo(LocalDate.of(1, 1, 31));

        stubPeriodMetrics(1L, LocalDate.of(2, 1, 1), LocalDate.of(2, 12, 31), "500.00", "200.00", 3L);
        stubPeriodMetrics(1L, LocalDate.of(1, 1, 1), LocalDate.of(1, 12, 31), "400.00", "150.00", 2L);

        PeriodComparisonResponse earliestYearly = analyticsService.getPeriodComparison(
                "khanhpham", AnalyticsPeriod.YEARLY, LocalDate.of(2, 1, 1));
        assertThat(earliestYearly.getCurrentPeriod().getStartDate()).isEqualTo(LocalDate.of(2, 1, 1));
        assertThat(earliestYearly.getCurrentPeriod().getEndDate()).isEqualTo(LocalDate.of(2, 12, 31));
        assertThat(earliestYearly.getPreviousPeriod().getStartDate()).isEqualTo(LocalDate.of(1, 1, 1));
        assertThat(earliestYearly.getPreviousPeriod().getEndDate()).isEqualTo(LocalDate.of(1, 12, 31));
    }

    private void stubPeriodMetrics(
            Long userId,
            LocalDate start,
            LocalDate end,
            String income,
            String expense,
            long transactionCount) {
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                userId, null, CategoryType.INCOME, start, end))
                .thenReturn(new BigDecimal(income));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                userId, null, CategoryType.EXPENSE, start, end))
                .thenReturn(new BigDecimal(expense));
        when(transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                userId, start, end))
                .thenReturn(transactionCount);
    }

    private void assertDelta(
            ComparisonMetricDelta delta,
            String expectedCurrent,
            String expectedPrevious,
            String expectedChange,
            String expectedPercentageChange) {
        assertThat(delta.getCurrent()).isEqualTo(new BigDecimal(expectedCurrent));
        assertThat(delta.getPrevious()).isEqualTo(new BigDecimal(expectedPrevious));
        assertThat(delta.getChange()).isEqualTo(new BigDecimal(expectedChange));
        assertThat(delta.getPercentageChange()).isEqualTo(new BigDecimal(expectedPercentageChange));
    }

    private record TestDailyCashFlowProjection(
            LocalDate transactionDate,
            BigDecimal totalIncome,
            BigDecimal totalExpense) implements TransactionsRepository.DailyCashFlowProjection {

        @Override
        public LocalDate getTransactionDate() {
            return transactionDate;
        }

        @Override
        public BigDecimal getTotalIncome() {
            return totalIncome;
        }

        @Override
        public BigDecimal getTotalExpense() {
            return totalExpense;
        }
    }

    private record TestCategoryProjection(
            Long categoryId,
            String categoryName,
            String icon,
            String color,
            BigDecimal totalAmount,
            Long transactionCount) implements TransactionsRepository.CategoryBreakdownProjection {

        @Override
        public Long getCategoryId() {
            return categoryId;
        }

        @Override
        public String getCategoryName() {
            return categoryName;
        }

        @Override
        public String getIcon() {
            return icon;
        }

        @Override
        public String getColor() {
            return color;
        }

        @Override
        public BigDecimal getTotalAmount() {
            return totalAmount;
        }

        @Override
        public Long getTransactionCount() {
            return transactionCount;
        }
    }
}
