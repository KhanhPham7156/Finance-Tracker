package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.TransactionFilterRequest;
import com.khanhpham.financetracker.dto.request.UpdateTransactionRequest;
import com.khanhpham.financetracker.dto.response.TransactionResponse;
import com.khanhpham.financetracker.event.TransactionChangedEvent;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.ReceiptNotFoundException;
import com.khanhpham.financetracker.exception.TransactionNotFoundException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Accounts;
import com.khanhpham.financetracker.model.Categories;
import com.khanhpham.financetracker.model.Receipts;
import com.khanhpham.financetracker.model.Transactions;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.AccountType;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.ReceiptsRepository;
import com.khanhpham.financetracker.repository.TransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionsServiceImplTest {

    @Mock
    private TransactionsRepository transactionsRepository;

    @Mock
    private UsersRepository usersRepository;

    @Mock
    private AccountsRepository accountsRepository;

    @Mock
    private CategoriesRepository categoriesRepository;

    @Mock
    private ReceiptsRepository receiptsRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private TransactionsServiceImpl transactionsService;

    private Users user;
    private Users otherUser;
    private Accounts account;
    private Categories oldCategory;
    private Categories newCategory;
    private Receipts existingReceipt;
    private Receipts newReceipt;
    private Transactions existingTransaction;

    @BeforeEach
    void setUp() {
        user = Users.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .password("encoded")
                .isActive(true)
                .build();

        otherUser = Users.builder()
                .id(2L)
                .username("bob")
                .email("bob@example.com")
                .password("encoded")
                .isActive(true)
                .build();

        account = Accounts.builder()
                .id(10L)
                .user(user)
                .name("Main Wallet")
                .type(AccountType.CASH)
                .currencyCode("VND")
                .initialBalance(new BigDecimal("1000.00"))
                .currentBalance(new BigDecimal("900.00"))
                .isActive(true)
                .build();

        oldCategory = Categories.builder()
                .id(20L)
                .user(user)
                .name("Food")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();

        newCategory = Categories.builder()
                .id(21L)
                .user(null)
                .name("Salary")
                .type(CategoryType.INCOME)
                .isDefault(true)
                .build();

        existingReceipt = Receipts.builder()
                .id(30L)
                .user(user)
                .fileName("old.jpg")
                .storageKey("receipts/old.jpg")
                .build();

        newReceipt = Receipts.builder()
                .id(31L)
                .user(user)
                .fileName("new.jpg")
                .storageKey("receipts/new.jpg")
                .build();

        existingTransaction = Transactions.builder()
                .id(100L)
                .user(user)
                .account(account)
                .category(oldCategory)
                .receipt(existingReceipt)
                .amount(new BigDecimal("100.00"))
                .currencyCode("VND")
                .merchant("Old Store")
                .location("Hanoi")
                .description("Lunch")
                .transactionDate(LocalDate.of(2026, 11, 20))
                .build();
    }

    @Test
    void updateTransaction_whenValid_updatesFieldsPersistsAndPublishesEvent() {
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(21L)
                .receiptId(31L)
                .amount(new BigDecimal("250.50"))
                .currencyCode(" usd ")
                .merchant("  Acme Corp  ")
                .location("  HCMC  ")
                .description("  November bonus  ")
                .transactionDate(LocalDate.of(2026, 11, 25))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(21L)).thenReturn(Optional.of(newCategory));
        when(receiptsRepository.findByIdAndUserIdAndDeletedAtIsNull(31L, 1L)).thenReturn(Optional.of(newReceipt));
        when(transactionsRepository.saveAndFlush(any(Transactions.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = transactionsService.updateTransaction("alice", 100L, request);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getAccountId()).isEqualTo(10L);
        assertThat(response.getCategoryId()).isEqualTo(21L);
        assertThat(response.getCategoryType()).isEqualTo(CategoryType.INCOME);
        assertThat(response.getReceiptId()).isEqualTo(31L);
        assertThat(response.getAmount()).isEqualByComparingTo("250.50");
        assertThat(response.getCurrencyCode()).isEqualTo("USD");
        assertThat(response.getMerchant()).isEqualTo("Acme Corp");
        assertThat(response.getLocation()).isEqualTo("HCMC");
        assertThat(response.getDescription()).isEqualTo("November bonus");
        assertThat(response.getTransactionDate()).isEqualTo(LocalDate.of(2026, 11, 25));

        verify(transactionsRepository).saveAndFlush(existingTransaction);

        ArgumentCaptor<TransactionChangedEvent> eventCaptor = ArgumentCaptor.forClass(TransactionChangedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getAccountId()).isEqualTo(10L);
    }

    @Test
    void updateTransaction_whenOptionalFieldsNullOrBlank_preservesCurrencyDateAndDetachesReceipt() {
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .accountId(null)
                .categoryId(20L)
                .receiptId(null)
                .amount(new BigDecimal("150.00"))
                .currencyCode("   ")
                .merchant("   ")
                .location("")
                .description("  ")
                .transactionDate(null)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(oldCategory));
        when(transactionsRepository.saveAndFlush(any(Transactions.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = transactionsService.updateTransaction("alice", 100L, request);

        assertThat(response.getReceiptId()).isNull();
        assertThat(existingTransaction.getReceipt()).isNull();
        assertThat(response.getCurrencyCode()).isEqualTo("VND");
        assertThat(response.getTransactionDate()).isEqualTo(LocalDate.of(2026, 11, 20));
        assertThat(response.getMerchant()).isNull();
        assertThat(response.getLocation()).isNull();
        assertThat(response.getDescription()).isNull();
        verifyNoInteractions(receiptsRepository);
    }

    @Test
    void updateTransaction_whenCurrencyCodeNull_preservesExistingCurrencyCode() {
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .receiptId(30L)
                .amount(new BigDecimal("150.00"))
                .currencyCode(null)
                .transactionDate(LocalDate.of(2026, 11, 20))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(oldCategory));
        when(receiptsRepository.findByIdAndUserIdAndDeletedAtIsNull(30L, 1L)).thenReturn(Optional.of(existingReceipt));
        when(transactionsRepository.saveAndFlush(any(Transactions.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = transactionsService.updateTransaction("alice", 100L, request);

        assertThat(response.getCurrencyCode()).isEqualTo("VND");
        verify(transactionsRepository).saveAndFlush(existingTransaction);
        verify(eventPublisher).publishEvent(any(TransactionChangedEvent.class));
    }

    @Test
    void updateTransaction_whenAccountIdChanged_throwsIllegalArgumentException() {
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .accountId(99L)
                .categoryId(20L)
                .amount(new BigDecimal("50.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));

        assertThatThrownBy(() -> transactionsService.updateTransaction("alice", 100L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot change account of an existing transaction");

        verify(transactionsRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void updateTransaction_whenAccountInactive_throwsAccountNotFoundException() {
        account.setIsActive(false);
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("50.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));

        assertThatThrownBy(() -> transactionsService.updateTransaction("alice", 100L, request))
                .isInstanceOf(AccountNotFoundException.class);

        verify(transactionsRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void updateTransaction_whenAccountSoftDeleted_throwsAccountNotFoundException() {
        account.setDeletedAt(LocalDateTime.now());
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("50.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));

        assertThatThrownBy(() -> transactionsService.updateTransaction("alice", 100L, request))
                .isInstanceOf(AccountNotFoundException.class);

        verify(transactionsRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void updateTransaction_whenUserNotFound_throwsUsernameNotFoundException() {
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("50.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.updateTransaction("missing", 100L, request))
                .isInstanceOf(UsernameNotFoundException.class);

        verifyNoInteractions(transactionsRepository, eventPublisher);
    }

    @Test
    void updateTransaction_whenTransactionNotFound_throwsTransactionNotFoundException() {
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .categoryId(20L)
                .amount(new BigDecimal("50.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.updateTransaction("alice", 999L, request))
                .isInstanceOf(TransactionNotFoundException.class)
                .hasMessage("Transaction not found with id: 999");

        verify(transactionsRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void updateTransaction_whenCategoryNotFound_throwsCategoryNotFoundException() {
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .categoryId(404L)
                .amount(new BigDecimal("50.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.updateTransaction("alice", 100L, request))
                .isInstanceOf(CategoryNotFoundException.class);

        verify(transactionsRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void updateTransaction_whenCategoryBelongsToOtherUser_throwsCategoryNotFoundException() {
        Categories foreignCategory = Categories.builder()
                .id(22L)
                .user(otherUser)
                .name("Foreign")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();

        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .categoryId(22L)
                .amount(new BigDecimal("50.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(22L)).thenReturn(Optional.of(foreignCategory));

        assertThatThrownBy(() -> transactionsService.updateTransaction("alice", 100L, request))
                .isInstanceOf(CategoryNotFoundException.class);

        verify(transactionsRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void updateTransaction_whenReceiptNotFound_throwsReceiptNotFoundException() {
        UpdateTransactionRequest request = UpdateTransactionRequest.builder()
                .categoryId(20L)
                .receiptId(888L)
                .amount(new BigDecimal("50.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(oldCategory));
        when(receiptsRepository.findByIdAndUserIdAndDeletedAtIsNull(888L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.updateTransaction("alice", 100L, request))
                .isInstanceOf(ReceiptNotFoundException.class);

        verify(transactionsRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void deleteTransaction_whenValid_setsDeletedAtSavesAndPublishesEvent() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));
        when(transactionsRepository.saveAndFlush(any(Transactions.class))).thenAnswer(inv -> inv.getArgument(0));

        transactionsService.deleteTransaction("alice", 100L);

        assertThat(existingTransaction.getDeletedAt()).isNotNull();
        verify(transactionsRepository).saveAndFlush(existingTransaction);

        ArgumentCaptor<TransactionChangedEvent> eventCaptor = ArgumentCaptor.forClass(TransactionChangedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getAccountId()).isEqualTo(10L);
    }

    @Test
    void deleteTransaction_whenAccountIsInactive_stillSoftDeletes() {
        account.setIsActive(false);
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingTransaction));
        when(transactionsRepository.saveAndFlush(any(Transactions.class))).thenAnswer(inv -> inv.getArgument(0));

        transactionsService.deleteTransaction("alice", 100L);

        assertThat(existingTransaction.getDeletedAt()).isNotNull();
        verify(transactionsRepository).saveAndFlush(existingTransaction);
        verify(eventPublisher).publishEvent(any(TransactionChangedEvent.class));
    }

    @Test
    void deleteTransaction_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.deleteTransaction("missing", 100L))
                .isInstanceOf(UsernameNotFoundException.class);

        verifyNoInteractions(transactionsRepository, eventPublisher);
    }

    @Test
    void deleteTransaction_whenTransactionNotFound_throwsTransactionNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.deleteTransaction("alice", 999L))
                .isInstanceOf(TransactionNotFoundException.class)
                .hasMessage("Transaction not found with id: 999");

        verify(transactionsRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getTransactions_whenValidFilter_returnsPagedResponsesWithExpectedPageable() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));
        when(transactionsRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existingTransaction)));

        TransactionFilterRequest filter = TransactionFilterRequest.builder()
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .accountId(10L)
                .categoryId(20L)
                .type(CategoryType.EXPENSE)
                .minAmount(new BigDecimal("10.00"))
                .maxAmount(new BigDecimal("500.00"))
                .search("coffee")
                .page(1)
                .size(15)
                .sortBy("amount")
                .sortDir("asc")
                .build();

        Page<TransactionResponse> result = transactionsService.getTransactions("alice", filter);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(100L);
        assertThat(result.getContent().get(0).getAccountName()).isEqualTo("Main Wallet");

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(transactionsRepository).findAll(any(Specification.class), pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isEqualTo(1);
        assertThat(captured.getPageSize()).isEqualTo(15);
        assertThat(captured.getSort().getOrderFor("amount")).isNotNull();
        assertThat(captured.getSort().getOrderFor("amount").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void getTransactions_whenStartDateAfterEndDate_throwsIllegalArgumentException() {
        TransactionFilterRequest filter = TransactionFilterRequest.builder()
                .startDate(LocalDate.of(2026, 12, 10))
                .endDate(LocalDate.of(2026, 12, 1))
                .build();

        assertThatThrownBy(() -> transactionsService.getTransactions("alice", filter))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("startDate must not be after endDate");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getTransactions_whenMinAmountGreaterThanMaxAmount_throwsIllegalArgumentException() {
        TransactionFilterRequest filter = TransactionFilterRequest.builder()
                .minAmount(new BigDecimal("500.00"))
                .maxAmount(new BigDecimal("100.00"))
                .build();

        assertThatThrownBy(() -> transactionsService.getTransactions("alice", filter))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("minAmount must not be greater than maxAmount");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getTransactions_whenInvalidSortBy_throwsIllegalArgumentException() {
        TransactionFilterRequest filter = TransactionFilterRequest.builder()
                .sortBy("passwordHash")
                .build();

        assertThatThrownBy(() -> transactionsService.getTransactions("alice", filter))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported sortBy field");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getTransactions_whenInvalidSortDir_throwsIllegalArgumentException() {
        TransactionFilterRequest filter = TransactionFilterRequest.builder()
                .sortDir("sideways")
                .build();

        assertThatThrownBy(() -> transactionsService.getTransactions("alice", filter))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported sortDir");

        verifyNoInteractions(transactionsRepository);
    }

    @Test
    void getTransactions_whenUserNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.getTransactions("missing", new TransactionFilterRequest()))
                .isInstanceOf(UsernameNotFoundException.class);

        verifyNoInteractions(transactionsRepository);
    }
}
