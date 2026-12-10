package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateRecurringTransactionRequest;
import com.khanhpham.financetracker.dto.request.UpdateRecurringTransactionRequest;
import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.RecurringTransactionNotFoundException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Accounts;
import com.khanhpham.financetracker.model.Categories;
import com.khanhpham.financetracker.model.RecurringTransactions;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.AccountType;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.model.enums.RecurringFrequency;
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.RecurringTransactionsRepository;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecurringTransactionsServiceImplTest {

    @Mock
    private RecurringTransactionsRepository recurringTransactionsRepository;

    @Mock
    private UsersRepository usersRepository;

    @Mock
    private AccountsRepository accountsRepository;

    @Mock
    private CategoriesRepository categoriesRepository;

    @InjectMocks
    private RecurringTransactionsServiceImpl recurringTransactionsService;

    private Users user;
    private Accounts account;
    private Categories expenseCategory;
    private Categories incomeCategory;

    @BeforeEach
    void setUp() {
        user = Users.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .password("encoded")
                .build();

        account = Accounts.builder()
                .id(10L)
                .user(user)
                .name("Main Bank")
                .type(AccountType.BANK)
                .currencyCode("VND")
                .isActive(true)
                .build();

        expenseCategory = Categories.builder()
                .id(20L)
                .name("Utilities")
                .type(CategoryType.EXPENSE)
                .isDefault(true)
                .build();

        incomeCategory = Categories.builder()
                .id(21L)
                .name("Salary")
                .type(CategoryType.INCOME)
                .isDefault(true)
                .build();
    }

    @Test
    void getRecurringTransactions_whenIsActiveNull_returnsAllNonDeletedSchedules() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 1, 9, 0);
        RecurringTransactions activeSchedule = RecurringTransactions.builder()
                .id(100L)
                .user(user)
                .account(account)
                .category(expenseCategory)
                .amount(new BigDecimal("1500000.00"))
                .currencyCode("VND")
                .merchant("EVN")
                .location("HCMC")
                .description("Electricity bill")
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2027, 12, 1))
                .nextExecutionDate(LocalDate.of(2026, 12, 15))
                .lastExecutedDate(LocalDate.of(2026, 11, 15))
                .isActive(true)
                .createdAt(now)
                .updatedAt(now)
                .build();

        RecurringTransactions inactiveSchedule = RecurringTransactions.builder()
                .id(101L)
                .user(user)
                .account(account)
                .category(incomeCategory)
                .amount(new BigDecimal("500.00"))
                .currencyCode("USD")
                .merchant("Acme Corp")
                .description("Weekly retainer")
                .frequency(RecurringFrequency.WEEKLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .nextExecutionDate(LocalDate.of(2026, 12, 20))
                .isActive(false)
                .createdAt(now)
                .updatedAt(now)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findAllByUserIdAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(1L))
                .thenReturn(List.of(activeSchedule, inactiveSchedule));

        List<RecurringTransactionResponse> result = recurringTransactionsService.getRecurringTransactions("alice", null);

        assertThat(result).hasSize(2);

        RecurringTransactionResponse first = result.get(0);
        assertThat(first.getId()).isEqualTo(100L);
        assertThat(first.getUserId()).isEqualTo(1L);
        assertThat(first.getAccountId()).isEqualTo(10L);
        assertThat(first.getAccountName()).isEqualTo("Main Bank");
        assertThat(first.getCategoryId()).isEqualTo(20L);
        assertThat(first.getCategoryName()).isEqualTo("Utilities");
        assertThat(first.getCategoryType()).isEqualTo(CategoryType.EXPENSE);
        assertThat(first.getAmount()).isEqualByComparingTo("1500000.00");
        assertThat(first.getCurrencyCode()).isEqualTo("VND");
        assertThat(first.getMerchant()).isEqualTo("EVN");
        assertThat(first.getLocation()).isEqualTo("HCMC");
        assertThat(first.getDescription()).isEqualTo("Electricity bill");
        assertThat(first.getFrequency()).isEqualTo(RecurringFrequency.MONTHLY);
        assertThat(first.getStartDate()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(first.getEndDate()).isEqualTo(LocalDate.of(2027, 12, 1));
        assertThat(first.getNextExecutionDate()).isEqualTo(LocalDate.of(2026, 12, 15));
        assertThat(first.getLastExecutedDate()).isEqualTo(LocalDate.of(2026, 11, 15));
        assertThat(first.getIsActive()).isTrue();
        assertThat(first.getCreatedAt()).isEqualTo(now);
        assertThat(first.getUpdatedAt()).isEqualTo(now);

        RecurringTransactionResponse second = result.get(1);
        assertThat(second.getId()).isEqualTo(101L);
        assertThat(second.getCategoryType()).isEqualTo(CategoryType.INCOME);
        assertThat(second.getFrequency()).isEqualTo(RecurringFrequency.WEEKLY);
        assertThat(second.getIsActive()).isFalse();

        verify(recurringTransactionsRepository).findAllByUserIdAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(1L);
        verify(recurringTransactionsRepository, never())
                .findAllByUserIdAndIsActiveAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(anyLong(), any());
    }

    @Test
    void getRecurringTransactions_whenIsActiveTrue_returnsActiveSchedulesOnly() {
        RecurringTransactions activeSchedule = RecurringTransactions.builder()
                .id(100L)
                .user(user)
                .account(account)
                .category(expenseCategory)
                .amount(new BigDecimal("250.00"))
                .currencyCode("USD")
                .frequency(RecurringFrequency.WEEKLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .nextExecutionDate(LocalDate.of(2026, 12, 8))
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findAllByUserIdAndIsActiveAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(1L, true))
                .thenReturn(List.of(activeSchedule));

        List<RecurringTransactionResponse> result = recurringTransactionsService.getRecurringTransactions("alice", true);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(100L);
        assertThat(result.get(0).getIsActive()).isTrue();
        assertThat(result.get(0).getFrequency()).isEqualTo(RecurringFrequency.WEEKLY);

        verify(recurringTransactionsRepository)
                .findAllByUserIdAndIsActiveAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(1L, true);
        verify(recurringTransactionsRepository, never())
                .findAllByUserIdAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(anyLong());
    }

    @Test
    void getRecurringTransactions_whenIsActiveFalse_returnsInactiveSchedulesOnly() {
        RecurringTransactions inactiveSchedule = RecurringTransactions.builder()
                .id(102L)
                .user(user)
                .account(account)
                .category(expenseCategory)
                .amount(new BigDecimal("99.00"))
                .currencyCode("USD")
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 10, 1))
                .nextExecutionDate(LocalDate.of(2026, 12, 1))
                .isActive(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findAllByUserIdAndIsActiveAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(1L, false))
                .thenReturn(List.of(inactiveSchedule));

        List<RecurringTransactionResponse> result = recurringTransactionsService.getRecurringTransactions("alice", false);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(102L);
        assertThat(result.get(0).getIsActive()).isFalse();

        verify(recurringTransactionsRepository)
                .findAllByUserIdAndIsActiveAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(1L, false);
        verify(recurringTransactionsRepository, never())
                .findAllByUserIdAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(anyLong());
    }

    @Test
    void getRecurringTransactions_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.getRecurringTransactions("missing", null))
                .isInstanceOf(UsernameNotFoundException.class);

        verifyNoInteractions(recurringTransactionsRepository);
    }

    @Test
    void createRecurringTransaction_whenValidWeekly_savesAndSetsNextExecutionDateToStartDate() {
        LocalDate startDate = LocalDate.of(2026, 12, 15);
        LocalDate endDate = LocalDate.of(2027, 3, 15);
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("250.00"))
                .currencyCode("usd")
                .merchant("  Gym Club  ")
                .location("  District 3  ")
                .description("  Weekly membership  ")
                .frequency(RecurringFrequency.WEEKLY)
                .startDate(startDate)
                .endDate(endDate)
                .isActive(true)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class))).thenAnswer(invocation -> {
            RecurringTransactions toSave = invocation.getArgument(0);
            toSave.setId(200L);
            return toSave;
        });

        RecurringTransactionResponse response = recurringTransactionsService.createRecurringTransaction("alice", request);

        ArgumentCaptor<RecurringTransactions> captor = ArgumentCaptor.forClass(RecurringTransactions.class);
        verify(recurringTransactionsRepository).save(captor.capture());
        RecurringTransactions saved = captor.getValue();
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getAccount()).isSameAs(account);
        assertThat(saved.getCategory()).isSameAs(expenseCategory);
        assertThat(saved.getAmount()).isEqualByComparingTo("250.00");
        assertThat(saved.getCurrencyCode()).isEqualTo("USD");
        assertThat(saved.getMerchant()).isEqualTo("Gym Club");
        assertThat(saved.getLocation()).isEqualTo("District 3");
        assertThat(saved.getDescription()).isEqualTo("Weekly membership");
        assertThat(saved.getFrequency()).isEqualTo(RecurringFrequency.WEEKLY);
        assertThat(saved.getStartDate()).isEqualTo(startDate);
        assertThat(saved.getEndDate()).isEqualTo(endDate);
        assertThat(saved.getNextExecutionDate()).isEqualTo(startDate);
        assertThat(saved.getLastExecutedDate()).isNull();
        assertThat(saved.getIsActive()).isTrue();

        assertThat(response.getId()).isEqualTo(200L);
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getAccountId()).isEqualTo(10L);
        assertThat(response.getAccountName()).isEqualTo("Main Bank");
        assertThat(response.getCategoryId()).isEqualTo(20L);
        assertThat(response.getCategoryName()).isEqualTo("Utilities");
        assertThat(response.getCategoryType()).isEqualTo(CategoryType.EXPENSE);
        assertThat(response.getCurrencyCode()).isEqualTo("USD");
        assertThat(response.getFrequency()).isEqualTo(RecurringFrequency.WEEKLY);
        assertThat(response.getNextExecutionDate()).isEqualTo(startDate);
        assertThat(response.getIsActive()).isTrue();
    }

    @Test
    void createRecurringTransaction_whenValidMonthlyWithUserOwnedIncomeCategory_savesAndReturnsResponse() {
        Categories userOwnedIncomeCategory = Categories.builder()
                .id(30L)
                .user(user)
                .name("Freelance")
                .type(CategoryType.INCOME)
                .isDefault(false)
                .build();
        LocalDate startDate = LocalDate.of(2026, 12, 20);
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(30L)
                .amount(new BigDecimal("12000000.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(startDate)
                .isActive(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(30L)).thenReturn(Optional.of(userOwnedIncomeCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class))).thenAnswer(invocation -> {
            RecurringTransactions toSave = invocation.getArgument(0);
            toSave.setId(201L);
            return toSave;
        });

        RecurringTransactionResponse response = recurringTransactionsService.createRecurringTransaction("alice", request);

        assertThat(response.getId()).isEqualTo(201L);
        assertThat(response.getCategoryId()).isEqualTo(30L);
        assertThat(response.getCategoryType()).isEqualTo(CategoryType.INCOME);
        assertThat(response.getFrequency()).isEqualTo(RecurringFrequency.MONTHLY);
        assertThat(response.getCurrencyCode()).isEqualTo("VND");
        assertThat(response.getStartDate()).isEqualTo(startDate);
        assertThat(response.getNextExecutionDate()).isEqualTo(startDate);
        assertThat(response.getEndDate()).isNull();
        assertThat(response.getIsActive()).isFalse();
    }

    @Test
    void createRecurringTransaction_whenOptionalFieldsOmitted_appliesAccountCurrencyDefaultStartDateTodayAndActiveTrue() {
        account.setCurrencyCode("EUR");
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("49.99"))
                .merchant("   ")
                .location(" ")
                .description("")
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class))).thenAnswer(invocation -> {
            RecurringTransactions toSave = invocation.getArgument(0);
            toSave.setId(202L);
            return toSave;
        });

        LocalDate before = LocalDate.now();
        RecurringTransactionResponse response = recurringTransactionsService.createRecurringTransaction("alice", request);
        LocalDate after = LocalDate.now();

        ArgumentCaptor<RecurringTransactions> captor = ArgumentCaptor.forClass(RecurringTransactions.class);
        verify(recurringTransactionsRepository).save(captor.capture());
        RecurringTransactions saved = captor.getValue();

        assertThat(saved.getCurrencyCode()).isEqualTo("EUR");
        assertThat(saved.getMerchant()).isNull();
        assertThat(saved.getLocation()).isNull();
        assertThat(saved.getDescription()).isNull();
        assertThat(saved.getStartDate()).isBetween(before, after);
        assertThat(saved.getNextExecutionDate()).isEqualTo(saved.getStartDate());
        assertThat(saved.getIsActive()).isTrue();

        assertThat(response.getCurrencyCode()).isEqualTo("EUR");
        assertThat(response.getIsActive()).isTrue();
    }

    @Test
    void createRecurringTransaction_whenAccountCurrencyBlank_fallsBackToVnd() {
        account.setCurrencyCode("   ");
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.WEEKLY)
                .startDate(LocalDate.of(2026, 12, 10))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.createRecurringTransaction("alice", request);

        assertThat(response.getCurrencyCode()).isEqualTo("VND");
    }

    @Test
    void createRecurringTransaction_whenAccountCurrencyNull_fallsBackToVnd() {
        account.setCurrencyCode(null);
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.WEEKLY)
                .startDate(LocalDate.of(2026, 12, 10))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.createRecurringTransaction("alice", request);

        assertThat(response.getCurrencyCode()).isEqualTo("VND");
    }

    @Test
    void createRecurringTransaction_whenStartDateEqualsEndDate_succeeds() {
        LocalDate sameDay = LocalDate.of(2026, 12, 15);
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.WEEKLY)
                .startDate(sameDay)
                .endDate(sameDay)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.createRecurringTransaction("alice", request);

        assertThat(response.getStartDate()).isEqualTo(sameDay);
        assertThat(response.getEndDate()).isEqualTo(sameDay);
        assertThat(response.getNextExecutionDate()).isEqualTo(sameDay);
    }

    @Test
    void createRecurringTransaction_whenStartDateOmittedAndEndDateBeforeReferenceDate_throwsIllegalArgumentException() {
        LocalDate referenceDate = LocalDate.of(2026, 12, 15);
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(null)
                .endDate(LocalDate.of(2026, 12, 14))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));

        assertThatThrownBy(() -> recurringTransactionsService.createRecurringTransaction("alice", request, referenceDate))
                .isInstanceOf(IllegalArgumentException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void createRecurringTransaction_whenUserNotFound_throwsUsernameNotFoundException() {
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.createRecurringTransaction("missing", request))
                .isInstanceOf(UsernameNotFoundException.class);
        verifyNoInteractions(accountsRepository, categoriesRepository, recurringTransactionsRepository);
    }

    @Test
    void createRecurringTransaction_whenAccountNotFound_throwsAccountNotFoundException() {
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(999L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.createRecurringTransaction("alice", request))
                .isInstanceOf(AccountNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void createRecurringTransaction_whenAccountInactive_throwsAccountNotFoundException() {
        account.setIsActive(false);
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> recurringTransactionsService.createRecurringTransaction("alice", request))
                .isInstanceOf(AccountNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void createRecurringTransaction_whenCategoryNotFound_throwsCategoryNotFoundException() {
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(999L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.createRecurringTransaction("alice", request))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void createRecurringTransaction_whenCategoryOwnedByAnotherUser_throwsCategoryNotFoundException() {
        Users otherUser = Users.builder().id(99L).username("bob").build();
        Categories otherCategory = Categories.builder()
                .id(31L)
                .user(otherUser)
                .name("Other Private")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(31L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(31L)).thenReturn(Optional.of(otherCategory));

        assertThatThrownBy(() -> recurringTransactionsService.createRecurringTransaction("alice", request))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void createRecurringTransaction_whenEndDateBeforeStartDate_throwsIllegalArgumentException() {
        CreateRecurringTransactionRequest request = CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 20))
                .endDate(LocalDate.of(2026, 12, 10))
                .build();

        lenient().when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        lenient().when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));

        assertThatThrownBy(() -> recurringTransactionsService.createRecurringTransaction("alice", request))
                .isInstanceOf(IllegalArgumentException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    private RecurringTransactions existingSchedule() {
        return RecurringTransactions.builder()
                .id(100L)
                .user(user)
                .account(account)
                .category(expenseCategory)
                .amount(new BigDecimal("1500000.00"))
                .currencyCode("VND")
                .merchant("Old Merchant")
                .location("Old Location")
                .description("Old Description")
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2027, 12, 1))
                .nextExecutionDate(LocalDate.of(2026, 12, 15))
                .isActive(true)
                .build();
    }

    @Test
    void updateRecurringTransaction_whenValidWithNullAccountId_preservesAccountAndUpdatesFields() {
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .accountId(null)
                .categoryId(21L)
                .amount(new BigDecimal("250.50"))
                .currencyCode("usd")
                .merchant("  New Merchant  ")
                .location("  ")
                .description("  Updated note  ")
                .frequency(RecurringFrequency.WEEKLY)
                .startDate(LocalDate.of(2026, 12, 5))
                .endDate(LocalDate.of(2027, 6, 5))
                .nextExecutionDate(LocalDate.of(2026, 12, 20))
                .isActive(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(21L)).thenReturn(Optional.of(incomeCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.updateRecurringTransaction("alice", 100L, request);

        verify(recurringTransactionsRepository).save(existing);
        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getAccountId()).isEqualTo(10L);
        assertThat(response.getAccountName()).isEqualTo("Main Bank");
        assertThat(response.getCategoryId()).isEqualTo(21L);
        assertThat(response.getCategoryType()).isEqualTo(CategoryType.INCOME);
        assertThat(response.getAmount()).isEqualByComparingTo("250.50");
        assertThat(response.getCurrencyCode()).isEqualTo("USD");
        assertThat(response.getMerchant()).isEqualTo("New Merchant");
        assertThat(response.getLocation()).isNull();
        assertThat(response.getDescription()).isEqualTo("Updated note");
        assertThat(response.getFrequency()).isEqualTo(RecurringFrequency.WEEKLY);
        assertThat(response.getStartDate()).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(response.getEndDate()).isEqualTo(LocalDate.of(2027, 6, 5));
        assertThat(response.getNextExecutionDate()).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(response.getIsActive()).isFalse();
    }

    @Test
    void updateRecurringTransaction_whenAccountIdProvided_switchesToTargetOwnedActiveAccount() {
        RecurringTransactions existing = existingSchedule();
        Accounts secondAccount = Accounts.builder()
                .id(11L)
                .user(user)
                .name("Travel Wallet")
                .type(AccountType.E_WALLET)
                .currencyCode("USD")
                .isActive(true)
                .build();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .accountId(11L)
                .categoryId(20L)
                .amount(new BigDecimal("300.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(11L, 1L)).thenReturn(Optional.of(secondAccount));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.updateRecurringTransaction("alice", 100L, request);

        assertThat(response.getAccountId()).isEqualTo(11L);
        assertThat(response.getAccountName()).isEqualTo("Travel Wallet");
    }

    @Test
    void updateRecurringTransaction_whenOptionalFieldsOmitted_preservesCurrencyStartDateIsActiveAndClearsEndDate() {
        RecurringTransactions existing = existingSchedule();
        existing.setCurrencyCode("EUR");
        existing.setIsActive(false);
        existing.setStartDate(LocalDate.of(2026, 12, 1));
        existing.setEndDate(LocalDate.of(2027, 1, 31));
        existing.setNextExecutionDate(LocalDate.of(2026, 12, 15));

        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("400.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .currencyCode(null)
                .startDate(null)
                .endDate(null)
                .nextExecutionDate(null)
                .isActive(null)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.updateRecurringTransaction("alice", 100L, request);

        assertThat(response.getCurrencyCode()).isEqualTo("EUR");
        assertThat(response.getStartDate()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(response.getEndDate()).isNull();
        assertThat(response.getNextExecutionDate()).isEqualTo(LocalDate.of(2026, 12, 15));
        assertThat(response.getIsActive()).isFalse();
    }

    @Test
    void updateRecurringTransaction_whenNextExecutionDateOmittedAndExistingBeforeNewStartDate_resetsToStartDate() {
        RecurringTransactions existing = existingSchedule();
        existing.setStartDate(LocalDate.of(2026, 12, 1));
        existing.setNextExecutionDate(LocalDate.of(2026, 12, 10));

        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 20))
                .endDate(LocalDate.of(2027, 1, 20))
                .nextExecutionDate(null)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.updateRecurringTransaction("alice", 100L, request);

        assertThat(response.getNextExecutionDate()).isEqualTo(LocalDate.of(2026, 12, 20));
    }

    @Test
    void updateRecurringTransaction_whenNextExecutionDateOmittedAndExistingAfterNewEndDate_resetsToStartDate() {
        RecurringTransactions existing = existingSchedule();
        existing.setStartDate(LocalDate.of(2026, 12, 1));
        existing.setNextExecutionDate(LocalDate.of(2027, 2, 1));

        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2027, 1, 15))
                .nextExecutionDate(null)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.updateRecurringTransaction("alice", 100L, request);

        assertThat(response.getNextExecutionDate()).isEqualTo(LocalDate.of(2026, 12, 1));
    }

    @Test
    void updateRecurringTransaction_whenStartDateEqualsEndDate_succeeds() {
        LocalDate sameDay = LocalDate.of(2026, 12, 20);
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(sameDay)
                .endDate(sameDay)
                .nextExecutionDate(null)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.updateRecurringTransaction("alice", 100L, request);

        assertThat(response.getStartDate()).isEqualTo(sameDay);
        assertThat(response.getEndDate()).isEqualTo(sameDay);
        assertThat(response.getNextExecutionDate()).isEqualTo(sameDay);
    }

    @Test
    void updateRecurringTransaction_whenExplicitNextExecutionDateEqualsStartOrEndDate_succeeds() {
        LocalDate startDate = LocalDate.of(2026, 12, 10);
        LocalDate endDate = LocalDate.of(2026, 12, 31);
        RecurringTransactions existing = existingSchedule();
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UpdateRecurringTransactionRequest atStartRequest = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(startDate)
                .endDate(endDate)
                .nextExecutionDate(startDate)
                .build();
        RecurringTransactionResponse atStartResponse =
                recurringTransactionsService.updateRecurringTransaction("alice", 100L, atStartRequest);
        assertThat(atStartResponse.getNextExecutionDate()).isEqualTo(startDate);

        UpdateRecurringTransactionRequest atEndRequest = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(startDate)
                .endDate(endDate)
                .nextExecutionDate(endDate)
                .build();
        RecurringTransactionResponse atEndResponse =
                recurringTransactionsService.updateRecurringTransaction("alice", 100L, atEndRequest);
        assertThat(atEndResponse.getNextExecutionDate()).isEqualTo(endDate);
    }

    @Test
    void updateRecurringTransaction_whenNextExecutionDateOmittedAndExistingNull_resetsToStartDate() {
        RecurringTransactions existing = existingSchedule();
        existing.setStartDate(LocalDate.of(2026, 12, 1));
        existing.setNextExecutionDate(null);

        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 5))
                .endDate(LocalDate.of(2027, 1, 5))
                .nextExecutionDate(null)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecurringTransactionResponse response = recurringTransactionsService.updateRecurringTransaction("alice", 100L, request);

        assertThat(response.getNextExecutionDate()).isEqualTo(LocalDate.of(2026, 12, 5));
    }

    @Test
    void updateRecurringTransaction_whenExplicitNextExecutionDateBeforeStartDate_throwsIllegalArgumentException() {
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 15))
                .nextExecutionDate(LocalDate.of(2026, 12, 14))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        lenient().when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 100L, request))
                .isInstanceOf(IllegalArgumentException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void updateRecurringTransaction_whenExplicitNextExecutionDateAfterEndDate_throwsIllegalArgumentException() {
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .nextExecutionDate(LocalDate.of(2027, 1, 1))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        lenient().when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 100L, request))
                .isInstanceOf(IllegalArgumentException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void updateRecurringTransaction_whenEndDateBeforeStartDate_throwsIllegalArgumentException() {
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 20))
                .endDate(LocalDate.of(2026, 12, 10))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        lenient().when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(expenseCategory));

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 100L, request))
                .isInstanceOf(IllegalArgumentException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void updateRecurringTransaction_whenUserNotFound_throwsUsernameNotFoundException() {
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("missing", 100L, request))
                .isInstanceOf(UsernameNotFoundException.class);
        verifyNoInteractions(recurringTransactionsRepository);
    }

    @Test
    void updateRecurringTransaction_whenScheduleNotFoundOrOwnedByAnotherUser_throwsRecurringTransactionNotFoundException() {
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 999L, request))
                .isInstanceOf(RecurringTransactionNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void updateRecurringTransaction_whenAccountIdNullAndExistingAccountInactive_throwsAccountNotFoundException() {
        account.setIsActive(false);
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .accountId(null)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 100L, request))
                .isInstanceOf(AccountNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void updateRecurringTransaction_whenAccountIdNullAndExistingAccountDeleted_throwsAccountNotFoundException() {
        account.setDeletedAt(LocalDateTime.now());
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .accountId(null)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 100L, request))
                .isInstanceOf(AccountNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void updateRecurringTransaction_whenTargetAccountNotFoundOrInactive_throwsAccountNotFoundException() {
        RecurringTransactions existing = existingSchedule();
        Accounts inactiveTarget = Accounts.builder()
                .id(12L)
                .user(user)
                .name("Closed Wallet")
                .type(AccountType.E_WALLET)
                .currencyCode("VND")
                .isActive(false)
                .build();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .accountId(12L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(12L, 1L)).thenReturn(Optional.of(inactiveTarget));

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 100L, request))
                .isInstanceOf(AccountNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void updateRecurringTransaction_whenTargetAccountNotFound_throwsAccountNotFoundException() {
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .accountId(999L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 100L, request))
                .isInstanceOf(AccountNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void updateRecurringTransaction_whenCategoryNotFound_throwsCategoryNotFoundException() {
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(999L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 100L, request))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void updateRecurringTransaction_whenCategoryInaccessible_throwsCategoryNotFoundException() {
        Users otherUser = Users.builder().id(99L).username("bob").build();
        Categories otherCategory = Categories.builder()
                .id(31L)
                .user(otherUser)
                .name("Other Private")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();
        RecurringTransactions existing = existingSchedule();
        UpdateRecurringTransactionRequest request = UpdateRecurringTransactionRequest.builder()
                .categoryId(31L)
                .amount(new BigDecimal("100.00"))
                .frequency(RecurringFrequency.MONTHLY)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        lenient().when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(account));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(31L)).thenReturn(Optional.of(otherCategory));

        assertThatThrownBy(() -> recurringTransactionsService.updateRecurringTransaction("alice", 100L, request))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }

    @Test
    void deleteRecurringTransaction_whenValid_setsDeletedAtAndDeactivatesAndSaves() {
        RecurringTransactions existing = existingSchedule();
        existing.setDeletedAt(null);
        existing.setIsActive(true);

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existing));
        when(recurringTransactionsRepository.save(any(RecurringTransactions.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recurringTransactionsService.deleteRecurringTransaction("alice", 100L);

        ArgumentCaptor<RecurringTransactions> captor = ArgumentCaptor.forClass(RecurringTransactions.class);
        verify(recurringTransactionsRepository).save(captor.capture());
        RecurringTransactions saved = captor.getValue();
        assertThat(saved.getDeletedAt()).isNotNull();
        assertThat(saved.getIsActive()).isFalse();
    }

    @Test
    void deleteRecurringTransaction_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.deleteRecurringTransaction("missing", 100L))
                .isInstanceOf(UsernameNotFoundException.class);
        verifyNoInteractions(recurringTransactionsRepository);
    }

    @Test
    void deleteRecurringTransaction_whenScheduleNotFoundOrOwnedByAnotherUser_throwsRecurringTransactionNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> recurringTransactionsService.deleteRecurringTransaction("alice", 999L))
                .isInstanceOf(RecurringTransactionNotFoundException.class);
        verify(recurringTransactionsRepository, never()).save(any());
    }
}
