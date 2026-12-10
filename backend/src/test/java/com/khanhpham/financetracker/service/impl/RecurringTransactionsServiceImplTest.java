package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateRecurringTransactionRequest;
import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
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
}
