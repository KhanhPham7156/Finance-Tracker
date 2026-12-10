package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;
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
}
