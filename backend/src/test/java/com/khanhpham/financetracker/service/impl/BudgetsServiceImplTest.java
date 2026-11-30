package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateBudgetRequest;
import com.khanhpham.financetracker.dto.request.UpdateBudgetRequest;
import com.khanhpham.financetracker.dto.response.BudgetAlertResponse;
import com.khanhpham.financetracker.dto.response.BudgetProgressResponse;
import com.khanhpham.financetracker.dto.response.BudgetResponse;
import com.khanhpham.financetracker.exception.BudgetAlreadyExistsException;
import com.khanhpham.financetracker.exception.BudgetNotFoundException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.CategoryTypeMismatchException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Budgets;
import com.khanhpham.financetracker.model.Categories;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.BudgetAlertLevel;
import com.khanhpham.financetracker.model.enums.BudgetPeriod;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.BudgetsRepository;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.TransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetsServiceImplTest {

    @Mock
    private BudgetsRepository budgetsRepository;

    @Mock
    private UsersRepository usersRepository;

    @Mock
    private CategoriesRepository categoriesRepository;

    @Mock
    private TransactionsRepository transactionsRepository;

    @InjectMocks
    private BudgetsServiceImpl budgetsService;

    private Users user;
    private Categories foodCategory;

    @BeforeEach
    void setUp() {
        user = Users.builder()
                .id(1L)
                .username("khanhpham")
                .build();

        foodCategory = Categories.builder()
                .id(10L)
                .name("Food")
                .type(CategoryType.EXPENSE)
                .build();
    }

    @Test
    void getActiveBudgets_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetsService.getActiveBudgets("missing"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void getActiveBudgets_monthlyBudget_calculatesMonthPeriodAndSpending() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets monthlyBudget = Budgets.builder()
                .id(100L)
                .user(user)
                .category(foodCategory)
                .name("Monthly Food")
                .limitAmount(new BigDecimal("1000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .isActive(true)
                .build();

        LocalDate expectedPeriodStart = LocalDate.of(2026, 11, 1);
        LocalDate expectedPeriodEnd = LocalDate.of(2026, 11, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findActiveBudgetsForDate(1L, referenceDate)).thenReturn(List.of(monthlyBudget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, 10L, CategoryType.EXPENSE, expectedPeriodStart, expectedPeriodEnd))
                .thenReturn(new BigDecimal("250.00"));

        List<BudgetResponse> result = budgetsService.getActiveBudgets("khanhpham", referenceDate);

        assertThat(result).hasSize(1);
        BudgetResponse response = result.get(0);
        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getCategoryId()).isEqualTo(10L);
        assertThat(response.getCategoryName()).isEqualTo("Food");
        assertThat(response.getCurrentPeriodStart()).isEqualTo(expectedPeriodStart);
        assertThat(response.getCurrentPeriodEnd()).isEqualTo(expectedPeriodEnd);
        assertThat(response.getDaysRemaining()).isEqualTo(5L);
        assertThat(response.getSpentAmount()).isEqualByComparingTo("250.00");
        assertThat(response.getRemainingAmount()).isEqualByComparingTo("750.00");
        assertThat(response.getSpentPercentage()).isEqualByComparingTo("25.00");
    }

    @Test
    void getActiveBudgets_weeklyBudgetClampedToStartAndEndDates_calculatesClampedWindow() {
        // 2026-11-25 is Wednesday; ISO week is 2026-11-23 (Mon) to 2026-11-29 (Sun)
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets weeklyBudget = Budgets.builder()
                .id(101L)
                .user(user)
                .category(null) // overall budget
                .name("Short Weekly")
                .limitAmount(new BigDecimal("500.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.WEEKLY)
                .startDate(LocalDate.of(2026, 11, 24))
                .endDate(LocalDate.of(2026, 11, 27))
                .isActive(true)
                .build();

        LocalDate expectedPeriodStart = LocalDate.of(2026, 11, 24);
        LocalDate expectedPeriodEnd = LocalDate.of(2026, 11, 27);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findActiveBudgetsForDate(1L, referenceDate)).thenReturn(List.of(weeklyBudget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, expectedPeriodStart, expectedPeriodEnd))
                .thenReturn(new BigDecimal("600.00"));

        List<BudgetResponse> result = budgetsService.getActiveBudgets("khanhpham", referenceDate);

        assertThat(result).hasSize(1);
        BudgetResponse response = result.get(0);
        assertThat(response.getCategoryId()).isNull();
        assertThat(response.getCategoryName()).isNull();
        assertThat(response.getCurrentPeriodStart()).isEqualTo(expectedPeriodStart);
        assertThat(response.getCurrentPeriodEnd()).isEqualTo(expectedPeriodEnd);
        assertThat(response.getDaysRemaining()).isEqualTo(2L);
        assertThat(response.getSpentAmount()).isEqualByComparingTo("600.00");
        assertThat(response.getRemainingAmount()).isEqualByComparingTo("-100.00");
        assertThat(response.getSpentPercentage()).isEqualByComparingTo("120.00");
    }

    @Test
    void getActiveBudgets_dailyAndYearlyPeriods_calculatesCorrectWindows() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets dailyBudget = Budgets.builder()
                .id(102L)
                .user(user)
                .name("Daily Coffee")
                .limitAmount(BigDecimal.ZERO)
                .currencyCode("VND")
                .period(BudgetPeriod.DAILY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();
        Budgets yearlyBudget = Budgets.builder()
                .id(103L)
                .user(user)
                .name("Yearly Travel")
                .limitAmount(new BigDecimal("12000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.YEARLY)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findActiveBudgetsForDate(1L, referenceDate)).thenReturn(List.of(dailyBudget, yearlyBudget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, referenceDate, referenceDate))
                .thenReturn(BigDecimal.ZERO);
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(new BigDecimal("3000.00"));

        List<BudgetResponse> result = budgetsService.getActiveBudgets("khanhpham", referenceDate);

        assertThat(result).hasSize(2);
        BudgetResponse daily = result.get(0);
        assertThat(daily.getCurrentPeriodStart()).isEqualTo(referenceDate);
        assertThat(daily.getCurrentPeriodEnd()).isEqualTo(referenceDate);
        assertThat(daily.getDaysRemaining()).isZero();
        assertThat(daily.getSpentPercentage()).isEqualByComparingTo("0");

        BudgetResponse yearly = result.get(1);
        assertThat(yearly.getCurrentPeriodStart()).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(yearly.getCurrentPeriodEnd()).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(yearly.getDaysRemaining()).isEqualTo(36L);
        assertThat(yearly.getSpentPercentage()).isEqualByComparingTo("25.00");

        verify(budgetsRepository).findActiveBudgetsForDate(1L, referenceDate);
    }

    @Test
    void createBudget_validMonthlyCategoryBudget_savesAndReturnsBudgetResponse() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 27);
        foodCategory.setUser(user);
        CreateBudgetRequest request = CreateBudgetRequest.builder()
                .categoryId(10L)
                .name("  Monthly Food  ")
                .limitAmount(new BigDecimal("3000000.00"))
                .currencyCode("vnd")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(10L)).thenReturn(Optional.of(foodCategory));
        when(budgetsRepository.existsOverlappingActiveBudget(
                1L, 10L, BudgetPeriod.MONTHLY, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(false);
        when(budgetsRepository.save(any(Budgets.class))).thenAnswer(invocation -> {
            Budgets toSave = invocation.getArgument(0);
            toSave.setId(200L);
            return toSave;
        });
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, 10L, CategoryType.EXPENSE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("500000.00"));

        BudgetResponse response = budgetsService.createBudget("khanhpham", request, referenceDate);

        ArgumentCaptor<Budgets> captor = ArgumentCaptor.forClass(Budgets.class);
        verify(budgetsRepository).save(captor.capture());
        Budgets saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("Monthly Food");
        assertThat(saved.getCurrencyCode()).isEqualTo("VND");
        assertThat(saved.getIsActive()).isTrue();

        assertThat(response.getId()).isEqualTo(200L);
        assertThat(response.getCategoryId()).isEqualTo(10L);
        assertThat(response.getCategoryName()).isEqualTo("Food");
        assertThat(response.getLimitAmount()).isEqualByComparingTo("3000000.00");
        assertThat(response.getSpentAmount()).isEqualByComparingTo("500000.00");
        assertThat(response.getRemainingAmount()).isEqualByComparingTo("2500000.00");
        assertThat(response.getDaysRemaining()).isEqualTo(3L);
    }

    @Test
    void createBudget_overallBudgetWithDefaultDatesAndCurrency_derivesEndDatePerPeriod() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 27);
        user.setDefaultCurrency("USD");
        CreateBudgetRequest request = CreateBudgetRequest.builder()
                .name("Weekly Overall")
                .limitAmount(new BigDecimal("200.00"))
                .period(BudgetPeriod.WEEKLY)
                .build();

        LocalDate expectedEnd = LocalDate.of(2026, 12, 3); // 2026-11-27 + 1 week - 1 day
        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.existsOverlappingActiveBudget(1L, null, BudgetPeriod.WEEKLY, referenceDate, expectedEnd))
                .thenReturn(false);
        when(budgetsRepository.save(any(Budgets.class))).thenAnswer(invocation -> {
            Budgets toSave = invocation.getArgument(0);
            toSave.setId(201L);
            return toSave;
        });
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, LocalDate.of(2026, 11, 27), LocalDate.of(2026, 11, 29)))
                .thenReturn(BigDecimal.ZERO);

        BudgetResponse response = budgetsService.createBudget("khanhpham", request, referenceDate);

        assertThat(response.getCategoryId()).isNull();
        assertThat(response.getCurrencyCode()).isEqualTo("USD");
        assertThat(response.getStartDate()).isEqualTo(referenceDate);
        assertThat(response.getEndDate()).isEqualTo(expectedEnd);
        assertThat(response.getIsActive()).isTrue();
    }

    @Test
    void createBudget_futureBudget_clampsReferenceDateSoPeriodStartNotAfterPeriodEnd() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 27);
        CreateBudgetRequest request = CreateBudgetRequest.builder()
                .name("Next Month Budget")
                .limitAmount(new BigDecimal("1000.00"))
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.existsOverlappingActiveBudget(
                1L, null, BudgetPeriod.MONTHLY, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(false);
        when(budgetsRepository.save(any(Budgets.class))).thenAnswer(invocation -> {
            Budgets toSave = invocation.getArgument(0);
            toSave.setId(202L);
            return toSave;
        });
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(BigDecimal.ZERO);

        BudgetResponse response = budgetsService.createBudget("khanhpham", request, referenceDate);

        assertThat(response.getCurrentPeriodStart()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(response.getCurrentPeriodEnd()).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(response.getCurrentPeriodStart()).isBeforeOrEqualTo(response.getCurrentPeriodEnd());
    }

    @Test
    void createBudget_whenUserNotFound_throwsUsernameNotFoundException() {
        CreateBudgetRequest request = CreateBudgetRequest.builder()
                .name("Daily")
                .limitAmount(new BigDecimal("50.00"))
                .period(BudgetPeriod.DAILY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetsService.createBudget("missing", request))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void createBudget_whenCategoryOwnedByAnotherUser_throwsCategoryNotFoundException() {
        Users otherUser = Users.builder().id(99L).username("other").build();
        Categories privateCategory = Categories.builder()
                .id(20L)
                .name("Private")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .user(otherUser)
                .build();
        CreateBudgetRequest request = CreateBudgetRequest.builder()
                .categoryId(20L)
                .name("Other's Food")
                .limitAmount(new BigDecimal("100.00"))
                .period(BudgetPeriod.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(privateCategory));

        assertThatThrownBy(() -> budgetsService.createBudget("khanhpham", request))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void createBudget_whenCategoryIsIncome_throwsCategoryTypeMismatchException() {
        Categories salaryCategory = Categories.builder()
                .id(30L)
                .name("Salary")
                .type(CategoryType.INCOME)
                .isDefault(true)
                .build();
        CreateBudgetRequest request = CreateBudgetRequest.builder()
                .categoryId(30L)
                .name("Income Budget")
                .limitAmount(new BigDecimal("1000.00"))
                .period(BudgetPeriod.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(30L)).thenReturn(Optional.of(salaryCategory));

        assertThatThrownBy(() -> budgetsService.createBudget("khanhpham", request))
                .isInstanceOf(CategoryTypeMismatchException.class);
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void createBudget_whenEndDateBeforeStartDate_throwsIllegalArgumentException() {
        CreateBudgetRequest request = CreateBudgetRequest.builder()
                .name("Invalid Dates")
                .limitAmount(new BigDecimal("100.00"))
                .period(BudgetPeriod.DAILY)
                .startDate(LocalDate.of(2026, 11, 20))
                .endDate(LocalDate.of(2026, 11, 10))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> budgetsService.createBudget("khanhpham", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("End date");
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void createBudget_whenOverlappingActiveBudgetExists_throwsBudgetAlreadyExistsException() {
        LocalDate start = LocalDate.of(2026, 11, 1);
        LocalDate end = LocalDate.of(2026, 11, 30);
        foodCategory.setIsDefault(true);
        CreateBudgetRequest request = CreateBudgetRequest.builder()
                .categoryId(10L)
                .name("Duplicate Food")
                .limitAmount(new BigDecimal("500.00"))
                .period(BudgetPeriod.MONTHLY)
                .startDate(start)
                .endDate(end)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(10L)).thenReturn(Optional.of(foodCategory));
        when(budgetsRepository.existsOverlappingActiveBudget(1L, 10L, BudgetPeriod.MONTHLY, start, end))
                .thenReturn(true);

        assertThatThrownBy(() -> budgetsService.createBudget("khanhpham", request))
                .isInstanceOf(BudgetAlreadyExistsException.class);
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void createBudget_whenInactiveBudget_skipsOverlapCheckAndSaves() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 27);
        CreateBudgetRequest request = CreateBudgetRequest.builder()
                .name("Draft Yearly")
                .limitAmount(new BigDecimal("12000.00"))
                .period(BudgetPeriod.YEARLY)
                .isActive(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.save(any(Budgets.class))).thenAnswer(invocation -> {
            Budgets toSave = invocation.getArgument(0);
            toSave.setId(203L);
            return toSave;
        });
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, LocalDate.of(2026, 11, 27), LocalDate.of(2026, 12, 31)))
                .thenReturn(BigDecimal.ZERO);

        BudgetResponse response = budgetsService.createBudget("khanhpham", request, referenceDate);

        assertThat(response.getIsActive()).isFalse();
        assertThat(response.getEndDate()).isEqualTo(LocalDate.of(2027, 11, 26));
        verify(budgetsRepository, never()).existsOverlappingActiveBudget(any(), any(), any(), any(), any());
    }

    @Test
    void getBudgetProgress_activeCategoryBudget_calculatesProgressAndPercentage() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets budget = Budgets.builder()
                .id(100L)
                .user(user)
                .category(foodCategory)
                .name("Monthly Food")
                .limitAmount(new BigDecimal("1000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .isActive(true)
                .build();

        LocalDate expectedStart = LocalDate.of(2026, 11, 1);
        LocalDate expectedEnd = LocalDate.of(2026, 11, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L)).thenReturn(Optional.of(budget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, 10L, CategoryType.EXPENSE, expectedStart, expectedEnd))
                .thenReturn(new BigDecimal("333.33"));

        BudgetProgressResponse progress = budgetsService.getBudgetProgress("khanhpham", 100L, referenceDate);

        assertThat(progress.getBudgetId()).isEqualTo(100L);
        assertThat(progress.getName()).isEqualTo("Monthly Food");
        assertThat(progress.getCategoryId()).isEqualTo(10L);
        assertThat(progress.getCategoryName()).isEqualTo("Food");
        assertThat(progress.getPeriod()).isEqualTo(BudgetPeriod.MONTHLY);
        assertThat(progress.getCurrencyCode()).isEqualTo("VND");
        assertThat(progress.getLimitAmount()).isEqualByComparingTo("1000.00");
        assertThat(progress.getSpentAmount()).isEqualByComparingTo("333.33");
        assertThat(progress.getRemainingAmount()).isEqualByComparingTo("666.67");
        assertThat(progress.getSpentPercentage()).isEqualByComparingTo("33.33");
        assertThat(progress.getIsOverBudget()).isFalse();
        assertThat(progress.getIsActive()).isTrue();
        assertThat(progress.getCurrentPeriodStart()).isEqualTo(expectedStart);
        assertThat(progress.getCurrentPeriodEnd()).isEqualTo(expectedEnd);
        assertThat(progress.getDaysRemaining()).isEqualTo(5L);
    }

    @Test
    void getBudgetProgress_overallBudgetOverLimit_setsIsOverBudgetTrueAndNegativeRemaining() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets overallBudget = Budgets.builder()
                .id(101L)
                .user(user)
                .category(null)
                .name("Weekly Overall")
                .limitAmount(new BigDecimal("500.00"))
                .currencyCode("USD")
                .period(BudgetPeriod.WEEKLY)
                .startDate(LocalDate.of(2026, 11, 24))
                .endDate(LocalDate.of(2026, 11, 27))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(101L, 1L)).thenReturn(Optional.of(overallBudget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 27)))
                .thenReturn(new BigDecimal("600.00"));

        BudgetProgressResponse progress = budgetsService.getBudgetProgress("khanhpham", 101L, referenceDate);

        assertThat(progress.getCategoryId()).isNull();
        assertThat(progress.getCategoryName()).isNull();
        assertThat(progress.getSpentAmount()).isEqualByComparingTo("600.00");
        assertThat(progress.getRemainingAmount()).isEqualByComparingTo("-100.00");
        assertThat(progress.getSpentPercentage()).isEqualByComparingTo("120.00");
        assertThat(progress.getIsOverBudget()).isTrue();
        assertThat(progress.getDaysRemaining()).isEqualTo(2L);
    }

    @Test
    void getBudgetProgress_exactLimitSpent_isNotOverBudget() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets budget = Budgets.builder()
                .id(102L)
                .user(user)
                .name("Daily Cap")
                .limitAmount(new BigDecimal("100.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.DAILY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(102L, 1L)).thenReturn(Optional.of(budget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, referenceDate, referenceDate))
                .thenReturn(new BigDecimal("100.00"));

        BudgetProgressResponse progress = budgetsService.getBudgetProgress("khanhpham", 102L, referenceDate);

        assertThat(progress.getRemainingAmount()).isEqualByComparingTo("0.00");
        assertThat(progress.getSpentPercentage()).isEqualByComparingTo("100.00");
        assertThat(progress.getIsOverBudget()).isFalse();
    }

    @Test
    void getBudgetProgress_expiredBudget_clampsToEndDateWithZeroDaysRemaining() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 27);
        Budgets expiredBudget = Budgets.builder()
                .id(103L)
                .user(user)
                .name("October Budget")
                .limitAmount(new BigDecimal("2000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 10, 1))
                .endDate(LocalDate.of(2026, 10, 31))
                .isActive(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(103L, 1L)).thenReturn(Optional.of(expiredBudget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)))
                .thenReturn(new BigDecimal("500.00"));

        BudgetProgressResponse progress = budgetsService.getBudgetProgress("khanhpham", 103L, referenceDate);

        assertThat(progress.getCurrentPeriodStart()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(progress.getCurrentPeriodEnd()).isEqualTo(LocalDate.of(2026, 10, 31));
        assertThat(progress.getDaysRemaining()).isZero();
        assertThat(progress.getSpentPercentage()).isEqualByComparingTo("25.00");
        assertThat(progress.getIsActive()).isFalse();
    }

    @Test
    void getBudgetProgress_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetsService.getBudgetProgress("missing", 100L))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void getBudgetProgress_whenBudgetNotFoundOrNotOwned_throwsBudgetNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetsService.getBudgetProgress("khanhpham", 999L))
                .isInstanceOf(BudgetNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void updateBudget_validRequest_updatesFieldsAndReturnsRecalculatedResponse() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        foodCategory.setUser(user);
        Budgets existing = Budgets.builder()
                .id(100L)
                .user(user)
                .category(foodCategory)
                .name("Old Food")
                .limitAmount(new BigDecimal("1000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        UpdateBudgetRequest request = UpdateBudgetRequest.builder()
                .categoryId(10L)
                .name("  Updated Food  ")
                .limitAmount(new BigDecimal("2500.00"))
                .currencyCode("usd")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L)).thenReturn(Optional.of(existing));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(10L)).thenReturn(Optional.of(foodCategory));
        when(budgetsRepository.existsOverlappingActiveBudgetExcludingId(
                1L, 100L, 10L, BudgetPeriod.MONTHLY, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(false);
        when(budgetsRepository.save(any(Budgets.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, 10L, CategoryType.EXPENSE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("500.00"));

        BudgetResponse response = budgetsService.updateBudget("khanhpham", 100L, request, referenceDate);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getName()).isEqualTo("Updated Food");
        assertThat(response.getLimitAmount()).isEqualByComparingTo("2500.00");
        assertThat(response.getCurrencyCode()).isEqualTo("USD");
        assertThat(response.getSpentAmount()).isEqualByComparingTo("500.00");
        assertThat(response.getRemainingAmount()).isEqualByComparingTo("2000.00");
        assertThat(response.getSpentPercentage()).isEqualByComparingTo("20.00");
        verify(budgetsRepository).save(existing);
    }

    @Test
    void updateBudget_optionalFieldsOmitted_preservesExistingCurrencyDatesAndActiveStatus() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets existing = Budgets.builder()
                .id(101L)
                .user(user)
                .category(foodCategory)
                .name("Old Overall")
                .limitAmount(new BigDecimal("1000.00"))
                .currencyCode("EUR")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        UpdateBudgetRequest request = UpdateBudgetRequest.builder()
                .categoryId(null)
                .name("Overall Budget")
                .limitAmount(new BigDecimal("1500.00"))
                .period(BudgetPeriod.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(101L, 1L)).thenReturn(Optional.of(existing));
        when(budgetsRepository.existsOverlappingActiveBudgetExcludingId(
                1L, 101L, null, BudgetPeriod.MONTHLY, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(false);
        when(budgetsRepository.save(any(Budgets.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(BigDecimal.ZERO);

        BudgetResponse response = budgetsService.updateBudget("khanhpham", 101L, request, referenceDate);

        assertThat(response.getCategoryId()).isNull();
        assertThat(response.getCurrencyCode()).isEqualTo("EUR");
        assertThat(response.getStartDate()).isEqualTo(LocalDate.of(2026, 11, 1));
        assertThat(response.getEndDate()).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(response.getIsActive()).isTrue();
    }

    @Test
    void updateBudget_deactivatingBudget_skipsOverlapCheck() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets existing = Budgets.builder()
                .id(102L)
                .user(user)
                .name("Active Budget")
                .limitAmount(new BigDecimal("1000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        UpdateBudgetRequest request = UpdateBudgetRequest.builder()
                .name("Paused Budget")
                .limitAmount(new BigDecimal("800.00"))
                .period(BudgetPeriod.MONTHLY)
                .isActive(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(102L, 1L)).thenReturn(Optional.of(existing));
        when(budgetsRepository.save(any(Budgets.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(BigDecimal.ZERO);

        BudgetResponse response = budgetsService.updateBudget("khanhpham", 102L, request, referenceDate);

        assertThat(response.getIsActive()).isFalse();
        verify(budgetsRepository, never()).existsOverlappingActiveBudgetExcludingId(any(), any(), any(), any(), any(), any());
    }

    @Test
    void updateBudget_whenBudgetNotFound_throwsBudgetNotFoundException() {
        UpdateBudgetRequest request = UpdateBudgetRequest.builder()
                .name("Updated")
                .limitAmount(new BigDecimal("500.00"))
                .period(BudgetPeriod.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetsService.updateBudget("khanhpham", 999L, request))
                .isInstanceOf(BudgetNotFoundException.class);
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void updateBudget_whenEndDateBeforeStartDate_throwsIllegalArgumentException() {
        Budgets existing = Budgets.builder()
                .id(103L)
                .user(user)
                .name("Budget")
                .limitAmount(new BigDecimal("500.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();
        UpdateBudgetRequest request = UpdateBudgetRequest.builder()
                .name("Invalid Dates")
                .limitAmount(new BigDecimal("500.00"))
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 20))
                .endDate(LocalDate.of(2026, 11, 10))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(103L, 1L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> budgetsService.updateBudget("khanhpham", 103L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("End date");
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void updateBudget_whenOverlappingOtherActiveBudgetExists_throwsBudgetAlreadyExistsException() {
        Budgets existing = Budgets.builder()
                .id(104L)
                .user(user)
                .name("Budget")
                .limitAmount(new BigDecimal("500.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();
        foodCategory.setIsDefault(true);
        UpdateBudgetRequest request = UpdateBudgetRequest.builder()
                .categoryId(10L)
                .name("Colliding Food")
                .limitAmount(new BigDecimal("600.00"))
                .period(BudgetPeriod.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(104L, 1L)).thenReturn(Optional.of(existing));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(10L)).thenReturn(Optional.of(foodCategory));
        when(budgetsRepository.existsOverlappingActiveBudgetExcludingId(
                1L, 104L, 10L, BudgetPeriod.MONTHLY, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(true);

        assertThatThrownBy(() -> budgetsService.updateBudget("khanhpham", 104L, request))
                .isInstanceOf(BudgetAlreadyExistsException.class);
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void updateBudget_whenCategoryIsIncome_throwsCategoryTypeMismatchException() {
        Budgets existing = Budgets.builder()
                .id(105L)
                .user(user)
                .name("Budget")
                .limitAmount(new BigDecimal("500.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();
        Categories salaryCategory = Categories.builder()
                .id(30L)
                .name("Salary")
                .type(CategoryType.INCOME)
                .isDefault(true)
                .build();
        UpdateBudgetRequest request = UpdateBudgetRequest.builder()
                .categoryId(30L)
                .name("Income Budget")
                .limitAmount(new BigDecimal("600.00"))
                .period(BudgetPeriod.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(105L, 1L)).thenReturn(Optional.of(existing));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(30L)).thenReturn(Optional.of(salaryCategory));

        assertThatThrownBy(() -> budgetsService.updateBudget("khanhpham", 105L, request))
                .isInstanceOf(CategoryTypeMismatchException.class);
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void deleteBudget_existingOwnedBudget_softDeletesAndDeactivates() {
        Budgets existing = Budgets.builder()
                .id(106L)
                .user(user)
                .name("Monthly Food")
                .limitAmount(new BigDecimal("1000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(106L, 1L)).thenReturn(Optional.of(existing));

        budgetsService.deleteBudget("khanhpham", 106L);

        assertThat(existing.getDeletedAt()).isNotNull();
        assertThat(existing.getIsActive()).isFalse();
        verify(budgetsRepository).save(existing);
    }

    @Test
    void deleteBudget_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetsService.deleteBudget("missing", 106L))
                .isInstanceOf(UsernameNotFoundException.class);
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void deleteBudget_whenBudgetNotFoundOrNotOwned_throwsBudgetNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetsService.deleteBudget("khanhpham", 999L))
                .isInstanceOf(BudgetNotFoundException.class)
                .hasMessageContaining("999");
        verify(budgetsRepository, never()).save(any());
    }

    @Test
    void getBudgetAlerts_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetsService.getBudgetAlerts("missing"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void getBudgetAlerts_whenSpendingBelow80Percent_returnsEmptyList() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets budget = Budgets.builder()
                .id(200L)
                .user(user)
                .category(foodCategory)
                .name("Monthly Food")
                .limitAmount(new BigDecimal("1000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findActiveBudgetsForDate(1L, referenceDate)).thenReturn(List.of(budget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, 10L, CategoryType.EXPENSE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("799.99"));

        List<BudgetAlertResponse> alerts = budgetsService.getBudgetAlerts("khanhpham", referenceDate);

        assertThat(alerts).isEmpty();
    }

    @Test
    void getBudgetAlerts_exact80And100PercentBoundaries_returnsWarningAlerts() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets at80Budget = Budgets.builder()
                .id(201L)
                .user(user)
                .category(foodCategory)
                .name("Food 80%")
                .limitAmount(new BigDecimal("1000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();
        Budgets at100Budget = Budgets.builder()
                .id(202L)
                .user(user)
                .category(null)
                .name("Overall 100%")
                .limitAmount(new BigDecimal("500.00"))
                .currencyCode("USD")
                .period(BudgetPeriod.DAILY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findActiveBudgetsForDate(1L, referenceDate)).thenReturn(List.of(at80Budget, at100Budget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, 10L, CategoryType.EXPENSE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("800.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, referenceDate, referenceDate))
                .thenReturn(new BigDecimal("500.00"));

        List<BudgetAlertResponse> alerts = budgetsService.getBudgetAlerts("khanhpham", referenceDate);

        assertThat(alerts).hasSize(2);
        BudgetAlertResponse first = alerts.get(0);
        assertThat(first.getBudgetId()).isEqualTo(202L);
        assertThat(first.getAlertLevel()).isEqualTo(BudgetAlertLevel.WARNING);
        assertThat(first.getThresholdPercentage()).isEqualByComparingTo("80.00");
        assertThat(first.getSpentPercentage()).isEqualByComparingTo("100.00");
        assertThat(first.getRemainingAmount()).isEqualByComparingTo("0.00");
        assertThat(first.getExceededAmount()).isEqualByComparingTo("0");
        assertThat(first.getMessage()).contains("Overall 100%").contains("100.00%");

        BudgetAlertResponse second = alerts.get(1);
        assertThat(second.getBudgetId()).isEqualTo(201L);
        assertThat(second.getCategoryId()).isEqualTo(10L);
        assertThat(second.getCategoryName()).isEqualTo("Food");
        assertThat(second.getAlertLevel()).isEqualTo(BudgetAlertLevel.WARNING);
        assertThat(second.getSpentPercentage()).isEqualByComparingTo("80.00");
        assertThat(second.getRemainingAmount()).isEqualByComparingTo("200.00");
        assertThat(second.getExceededAmount()).isEqualByComparingTo("0");
        assertThat(second.getDaysRemaining()).isEqualTo(5L);
    }

    @Test
    void getBudgetAlerts_slightlyOverLimitRoundingTo100Percent_returnsExceededAlert() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Budgets budget = Budgets.builder()
                .id(203L)
                .user(user)
                .category(foodCategory)
                .name("Precision Cap")
                .limitAmount(new BigDecimal("10000.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findActiveBudgetsForDate(1L, referenceDate)).thenReturn(List.of(budget));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, 10L, CategoryType.EXPENSE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("10000.01"));

        List<BudgetAlertResponse> alerts = budgetsService.getBudgetAlerts("khanhpham", referenceDate);

        assertThat(alerts).hasSize(1);
        BudgetAlertResponse alert = alerts.get(0);
        assertThat(alert.getAlertLevel()).isEqualTo(BudgetAlertLevel.EXCEEDED);
        assertThat(alert.getThresholdPercentage()).isEqualByComparingTo("100.00");
        assertThat(alert.getExceededAmount()).isEqualByComparingTo("0.01");
        assertThat(alert.getRemainingAmount()).isEqualByComparingTo("-0.01");
        assertThat(alert.getMessage()).contains("exceeded");
    }

    @Test
    void getBudgetAlerts_mixedAlertsAndZeroLimit_filtersAndSortsBySeverityThenPercentageDesc() {
        LocalDate referenceDate = LocalDate.of(2026, 11, 25);
        Categories transport = Categories.builder().id(11L).name("Transport").type(CategoryType.EXPENSE).build();
        Categories dining = Categories.builder().id(12L).name("Dining").type(CategoryType.EXPENSE).build();

        Budgets warning90 = Budgets.builder()
                .id(301L).user(user).category(foodCategory).name("Warning 90")
                .limitAmount(new BigDecimal("1000.00")).currencyCode("VND").period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1)).endDate(LocalDate.of(2026, 11, 30)).isActive(true).build();
        Budgets exceeded110 = Budgets.builder()
                .id(302L).user(user).category(transport).name("Exceeded 110")
                .limitAmount(new BigDecimal("1000.00")).currencyCode("VND").period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1)).endDate(LocalDate.of(2026, 11, 30)).isActive(true).build();
        Budgets exceeded150 = Budgets.builder()
                .id(303L).user(user).category(dining).name("Exceeded 150")
                .limitAmount(new BigDecimal("1000.00")).currencyCode("VND").period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1)).endDate(LocalDate.of(2026, 11, 30)).isActive(true).build();
        Budgets zeroLimit = Budgets.builder()
                .id(304L).user(user).category(null).name("Zero Limit")
                .limitAmount(BigDecimal.ZERO).currencyCode("VND").period(BudgetPeriod.DAILY)
                .startDate(LocalDate.of(2026, 11, 1)).endDate(LocalDate.of(2026, 11, 30)).isActive(true).build();

        LocalDate monthStart = LocalDate.of(2026, 11, 1);
        LocalDate monthEnd = LocalDate.of(2026, 11, 30);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(user));
        when(budgetsRepository.findActiveBudgetsForDate(1L, referenceDate))
                .thenReturn(List.of(warning90, exceeded110, exceeded150, zeroLimit));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(1L, 10L, CategoryType.EXPENSE, monthStart, monthEnd))
                .thenReturn(new BigDecimal("900.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(1L, 11L, CategoryType.EXPENSE, monthStart, monthEnd))
                .thenReturn(new BigDecimal("1100.00"));
        when(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(1L, 12L, CategoryType.EXPENSE, monthStart, monthEnd))
                .thenReturn(new BigDecimal("1500.00"));

        List<BudgetAlertResponse> alerts = budgetsService.getBudgetAlerts("khanhpham", referenceDate);

        assertThat(alerts).extracting(BudgetAlertResponse::getBudgetId).containsExactly(303L, 302L, 301L);
        assertThat(alerts).extracting(BudgetAlertResponse::getAlertLevel)
                .containsExactly(BudgetAlertLevel.EXCEEDED, BudgetAlertLevel.EXCEEDED, BudgetAlertLevel.WARNING);
        assertThat(alerts.get(0).getExceededAmount()).isEqualByComparingTo("500.00");
        assertThat(alerts.get(1).getExceededAmount()).isEqualByComparingTo("100.00");
        assertThat(alerts.get(2).getExceededAmount()).isEqualByComparingTo("0");
        verify(transactionsRepository, never()).sumAmountByUserAndOptionalCategoryAndDateBetween(
                1L, null, CategoryType.EXPENSE, referenceDate, referenceDate);
    }
}
