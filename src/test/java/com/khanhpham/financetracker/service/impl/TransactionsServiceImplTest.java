package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateTransactionRequest;
import com.khanhpham.financetracker.dto.response.TransactionResponse;
import com.khanhpham.financetracker.event.TransactionChangedEvent;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.ReceiptNotFoundException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Accounts;
import com.khanhpham.financetracker.model.Categories;
import com.khanhpham.financetracker.model.Receipts;
import com.khanhpham.financetracker.model.Transactions;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.AccountType;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.model.enums.UserRole;
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.ReceiptsRepository;
import com.khanhpham.financetracker.repository.TransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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

    private Users testUser;
    private Accounts testAccount;
    private Categories testIncomeCategory;
    private Categories testExpenseCategory;
    private Categories testDefaultCategory;
    private Receipts testReceipt;

    @BeforeEach
    void setUp() {
        testUser = Users.builder()
                .id(1L)
                .username("khanhpham")
                .email("khanh@example.com")
                .role(UserRole.USER)
                .build();

        testAccount = Accounts.builder()
                .id(10L)
                .user(testUser)
                .name("Techcombank")
                .type(AccountType.BANK)
                .currencyCode("VND")
                .initialBalance(new BigDecimal("1000000.00"))
                .currentBalance(new BigDecimal("1000000.00"))
                .isActive(true)
                .build();

        testIncomeCategory = Categories.builder()
                .id(20L)
                .user(testUser)
                .name("Salary")
                .type(CategoryType.INCOME)
                .isDefault(false)
                .build();

        testExpenseCategory = Categories.builder()
                .id(21L)
                .user(testUser)
                .name("Food & Dining")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();

        testDefaultCategory = Categories.builder()
                .id(30L)
                .user(null)
                .name("General Shopping")
                .type(CategoryType.EXPENSE)
                .isDefault(true)
                .build();

        testReceipt = Receipts.builder()
                .id(40L)
                .user(testUser)
                .fileName("receipt.jpg")
                .storageKey("receipts/1/receipt.jpg")
                .build();
    }

    @Test
    @DisplayName("Should successfully create income transaction and publish TransactionChangedEvent")
    void createTransaction_Income_Success() {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("5000000.00"))
                .currencyCode("VND")
                .description("Monthly Salary")
                .transactionDate(LocalDate.of(2026, 8, 16))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(testUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(testAccount));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(testIncomeCategory));

        Transactions savedTransaction = Transactions.builder()
                .id(100L)
                .user(testUser)
                .account(testAccount)
                .category(testIncomeCategory)
                .amount(new BigDecimal("5000000.00"))
                .currencyCode("VND")
                .description("Monthly Salary")
                .transactionDate(LocalDate.of(2026, 8, 16))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(transactionsRepository.save(any(Transactions.class))).thenReturn(savedTransaction);

        TransactionResponse response = transactionsService.createTransaction("khanhpham", request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getAccountId()).isEqualTo(10L);
        assertThat(response.getAccountName()).isEqualTo("Techcombank");
        assertThat(response.getCategoryId()).isEqualTo(20L);
        assertThat(response.getCategoryName()).isEqualTo("Salary");
        assertThat(response.getCategoryType()).isEqualTo(CategoryType.INCOME);
        assertThat(response.getAmount()).isEqualByComparingTo("5000000.00");
        assertThat(response.getCurrencyCode()).isEqualTo("VND");

        ArgumentCaptor<TransactionChangedEvent> eventCaptor = ArgumentCaptor.forClass(TransactionChangedEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getAccountId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("Should successfully create expense transaction with merchant and location")
    void createTransaction_Expense_Success() {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(21L)
                .amount(new BigDecimal("45000.00"))
                .merchant("Highlands Coffee")
                .location("Hanoi, VN")
                .description("Morning Iced Coffee")
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(testUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(testAccount));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(21L)).thenReturn(Optional.of(testExpenseCategory));

        Transactions savedTransaction = Transactions.builder()
                .id(101L)
                .user(testUser)
                .account(testAccount)
                .category(testExpenseCategory)
                .amount(new BigDecimal("45000.00"))
                .currencyCode("VND")
                .merchant("Highlands Coffee")
                .location("Hanoi, VN")
                .description("Morning Iced Coffee")
                .transactionDate(LocalDate.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(transactionsRepository.save(any(Transactions.class))).thenReturn(savedTransaction);

        TransactionResponse response = transactionsService.createTransaction("khanhpham", request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(101L);
        assertThat(response.getCategoryType()).isEqualTo(CategoryType.EXPENSE);
        assertThat(response.getMerchant()).isEqualTo("Highlands Coffee");
        assertThat(response.getLocation()).isEqualTo("Hanoi, VN");
        assertThat(response.getCurrencyCode()).isEqualTo("VND");

        verify(eventPublisher, times(1)).publishEvent(any(TransactionChangedEvent.class));
    }

    @Test
    @DisplayName("Should successfully create transaction with system default category and receipt attachment")
    void createTransaction_DefaultCategoryAndReceipt_Success() {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(30L)
                .receiptId(40L)
                .amount(new BigDecimal("250000.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(testUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(testAccount));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(30L)).thenReturn(Optional.of(testDefaultCategory));
        when(receiptsRepository.findByIdAndUserIdAndDeletedAtIsNull(40L, 1L)).thenReturn(Optional.of(testReceipt));

        Transactions savedTransaction = Transactions.builder()
                .id(102L)
                .user(testUser)
                .account(testAccount)
                .category(testDefaultCategory)
                .receipt(testReceipt)
                .amount(new BigDecimal("250000.00"))
                .currencyCode("VND")
                .transactionDate(LocalDate.now())
                .build();

        when(transactionsRepository.save(any(Transactions.class))).thenReturn(savedTransaction);

        TransactionResponse response = transactionsService.createTransaction("khanhpham", request);

        assertThat(response).isNotNull();
        assertThat(response.getReceiptId()).isEqualTo(40L);
        assertThat(response.getCategoryName()).isEqualTo("General Shopping");
        verify(eventPublisher, times(1)).publishEvent(any(TransactionChangedEvent.class));
    }

    @Test
    @DisplayName("Should fallback currency code to account currency when omitted in request")
    void createTransaction_FallbackCurrency_Success() {
        testAccount.setCurrencyCode("USD");
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .currencyCode(null)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(testUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(testAccount));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(testIncomeCategory));

        Transactions savedTransaction = Transactions.builder()
                .id(103L)
                .user(testUser)
                .account(testAccount)
                .category(testIncomeCategory)
                .amount(new BigDecimal("100.00"))
                .currencyCode("USD")
                .transactionDate(LocalDate.now())
                .build();

        when(transactionsRepository.save(any(Transactions.class))).thenReturn(savedTransaction);

        TransactionResponse response = transactionsService.createTransaction("khanhpham", request);

        assertThat(response.getCurrencyCode()).isEqualTo("USD");
    }

    @Test
    @DisplayName("Should throw UsernameNotFoundException when user is not found")
    void createTransaction_UserNotFound_ThrowsException() {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("nonexistent")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.createTransaction("nonexistent", request))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("User not found");

        verifyNoInteractions(transactionsRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("Should throw AccountNotFoundException when account does not exist or does not belong to user")
    void createTransaction_AccountNotFound_ThrowsException() {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(999L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(testUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.createTransaction("khanhpham", request))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("Account not found");

        verifyNoInteractions(transactionsRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("Should throw AccountNotFoundException when account is inactive")
    void createTransaction_AccountInactive_ThrowsException() {
        testAccount.setIsActive(false);
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("100.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(testUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(testAccount));

        assertThatThrownBy(() -> transactionsService.createTransaction("khanhpham", request))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("Account is inactive");

        verifyNoInteractions(transactionsRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("Should throw CategoryNotFoundException when category does not exist or is inaccessible")
    void createTransaction_CategoryNotFound_ThrowsException() {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(999L)
                .amount(new BigDecimal("100.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(testUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(testAccount));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.createTransaction("khanhpham", request))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("Category not found");

        verifyNoInteractions(transactionsRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("Should throw CategoryNotFoundException when category belongs to another user and is not default")
    void createTransaction_CategoryOtherUser_ThrowsException() {
        Users otherUser = Users.builder().id(999L).username("other").build();
        Categories otherCategory = Categories.builder()
                .id(88L)
                .user(otherUser)
                .name("Other Category")
                .isDefault(false)
                .build();

        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(88L)
                .amount(new BigDecimal("100.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(testUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(testAccount));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(88L)).thenReturn(Optional.of(otherCategory));

        assertThatThrownBy(() -> transactionsService.createTransaction("khanhpham", request))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("Category not found");

        verifyNoInteractions(transactionsRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("Should throw ReceiptNotFoundException when receipt does not exist or belongs to another user")
    void createTransaction_ReceiptNotFound_ThrowsException() {
        CreateTransactionRequest request = CreateTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .receiptId(999L)
                .amount(new BigDecimal("100.00"))
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("khanhpham")).thenReturn(Optional.of(testUser));
        when(accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(10L, 1L)).thenReturn(Optional.of(testAccount));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(testIncomeCategory));
        when(receiptsRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionsService.createTransaction("khanhpham", request))
                .isInstanceOf(ReceiptNotFoundException.class)
                .hasMessageContaining("Receipt not found");

        verifyNoInteractions(transactionsRepository);
        verifyNoInteractions(eventPublisher);
    }
}
