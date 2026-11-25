package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateTransactionRequest;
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
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.ReceiptsRepository;
import com.khanhpham.financetracker.repository.TransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.service.TransactionsService;
import com.khanhpham.financetracker.util.TransactionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TransactionsServiceImpl implements TransactionsService {

    private final TransactionsRepository transactionsRepository;
    private final UsersRepository usersRepository;
    private final AccountsRepository accountsRepository;
    private final CategoriesRepository categoriesRepository;
    private final ReceiptsRepository receiptsRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public TransactionResponse createTransaction(String username, CreateTransactionRequest request) {

        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        Accounts account = accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(request.getAccountId(), user.getId())
                .orElseThrow(() -> new AccountNotFoundException("Account not found with id: " + request.getAccountId()));

        if (Boolean.FALSE.equals(account.getIsActive())) {
            throw new AccountNotFoundException("Account is inactive with id: " + request.getAccountId());
        }

        Categories category = categoriesRepository.findByIdAndDeletedAtIsNull(request.getCategoryId())
                .orElseThrow(() -> new CategoryNotFoundException("Category not found with id: " + request.getCategoryId()));

        // check if category is default or belongs to user
        boolean isAccessibleCategory = Boolean.TRUE.equals(category.getIsDefault())
                || (category.getUser() != null && category.getUser().getId().equals(user.getId()));

        if (!isAccessibleCategory) {
            throw new CategoryNotFoundException("Category not found with id: " + request.getCategoryId());
        }

        Receipts receipt = null;
        if (request.getReceiptId() != null) {
            receipt = receiptsRepository.findByIdAndUserIdAndDeletedAtIsNull(request.getReceiptId(), user.getId())
                    .orElseThrow(() -> new ReceiptNotFoundException("Receipt not found with id: " + request.getReceiptId()));
        }

        String currencyCode = (request.getCurrencyCode() != null && !request.getCurrencyCode().isBlank())
                ? request.getCurrencyCode().trim().toUpperCase()
                : account.getCurrencyCode();
        if (currencyCode == null || currencyCode.isBlank()) {
            currencyCode = "VND";
        }

        LocalDate transactionDate = request.getTransactionDate() != null
                ? request.getTransactionDate()
                : LocalDate.now();

        String merchant = (request.getMerchant() != null && !request.getMerchant().isBlank())
                ? request.getMerchant().trim()
                : null;

        String location = (request.getLocation() != null && !request.getLocation().isBlank())
                ? request.getLocation().trim()
                : null;

        String description = (request.getDescription() != null && !request.getDescription().isBlank())
                ? request.getDescription().trim()
                : null;

        Transactions transaction = Transactions.builder()
                .user(user)
                .account(account)
                .category(category)
                .receipt(receipt)
                .amount(request.getAmount())
                .currencyCode(currencyCode)
                .merchant(merchant)
                .location(location)
                .description(description)
                .transactionDate(transactionDate)
                .build();

        Transactions savedTransaction = transactionsRepository.save(transaction);

        // Publish event to trigger account currentBalance recalculation
        eventPublisher.publishEvent(new TransactionChangedEvent(account.getId()));

        return TransactionMapper.toTransactionResponse(savedTransaction);
    }

    @Override
    public TransactionResponse getTransactionById(String username, Long id) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        Transactions transaction = transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(id, user.getId())
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found with id: " + id));

        return TransactionMapper.toTransactionResponse(transaction);
    }

    @Override
    @Transactional
    public TransactionResponse updateTransaction(String username, Long id, UpdateTransactionRequest request) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        Transactions transaction = transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(id, user.getId())
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found with id: " + id));

        Accounts existingAccount = transaction.getAccount();
        if (request.getAccountId() != null && !request.getAccountId().equals(existingAccount.getId())) {
            throw new IllegalArgumentException("Cannot change account of an existing transaction");
        }

        if (existingAccount.getDeletedAt() != null || Boolean.FALSE.equals(existingAccount.getIsActive())) {
            throw new AccountNotFoundException("Account is inactive with id: " + existingAccount.getId());
        }

        Categories category = categoriesRepository.findByIdAndDeletedAtIsNull(request.getCategoryId())
                .orElseThrow(() -> new CategoryNotFoundException("Category not found with id: " + request.getCategoryId()));

        boolean isAccessibleCategory = Boolean.TRUE.equals(category.getIsDefault())
                || (category.getUser() != null && category.getUser().getId().equals(user.getId()));
        if (!isAccessibleCategory) {
            throw new CategoryNotFoundException("Category not found with id: " + request.getCategoryId());
        }

        Receipts receipt = null;
        if (request.getReceiptId() != null) {
            receipt = receiptsRepository.findByIdAndUserIdAndDeletedAtIsNull(request.getReceiptId(), user.getId())
                    .orElseThrow(() -> new ReceiptNotFoundException("Receipt not found with id: " + request.getReceiptId()));
        }

        String currencyCode = StringUtils.hasText(request.getCurrencyCode())
                ? request.getCurrencyCode().trim().toUpperCase()
                : transaction.getCurrencyCode();
        if (!StringUtils.hasText(currencyCode)) {
            currencyCode = "VND";
        }

        LocalDate transactionDate = request.getTransactionDate() != null
                ? request.getTransactionDate()
                : transaction.getTransactionDate();

        transaction.setCategory(category);
        transaction.setReceipt(receipt);
        transaction.setAmount(request.getAmount());
        transaction.setCurrencyCode(currencyCode);
        transaction.setMerchant(trimToNull(request.getMerchant()));
        transaction.setLocation(trimToNull(request.getLocation()));
        transaction.setDescription(trimToNull(request.getDescription()));
        transaction.setTransactionDate(transactionDate);

        Transactions saved = transactionsRepository.saveAndFlush(transaction);

        eventPublisher.publishEvent(new TransactionChangedEvent(existingAccount.getId()));

        return TransactionMapper.toTransactionResponse(saved);
    }

    @Override
    @Transactional
    public void deleteTransaction(String username, Long id) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        Transactions transaction = transactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(id, user.getId())
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found with id: " + id));

        Long accountId = transaction.getAccount().getId();
        transaction.setDeletedAt(LocalDateTime.now());
        transactionsRepository.saveAndFlush(transaction);

        eventPublisher.publishEvent(new TransactionChangedEvent(accountId));
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
