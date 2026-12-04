package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.response.AnalyticsSummaryResponse;
import com.khanhpham.financetracker.dto.response.BalanceHistoryPoint;
import com.khanhpham.financetracker.dto.response.BalanceHistoryResponse;
import com.khanhpham.financetracker.dto.response.CategoryAnalyticsResponse;
import com.khanhpham.financetracker.dto.response.CategoryBreakdownItem;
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
