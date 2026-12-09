package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateTransactionRequest;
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
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.ReceiptsRepository;
import com.khanhpham.financetracker.repository.TransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.repository.spec.TransactionSpecifications;
import com.khanhpham.financetracker.service.TransactionsService;
import com.khanhpham.financetracker.util.TransactionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TransactionsServiceImpl implements TransactionsService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "transactionDate",
            "amount",
            "createdAt",
            "updatedAt",
            "merchant",
            "id"
    );

    private final TransactionsRepository transactionsRepository;
    private final UsersRepository usersRepository;
    private final AccountsRepository accountsRepository;
    private final CategoriesRepository categoriesRepository;
    private final ReceiptsRepository receiptsRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public Page<TransactionResponse> getTransactions(String username, TransactionFilterRequest filter) {
        TransactionFilterRequest effectiveFilter = filter != null ? filter : new TransactionFilterRequest();
        validateFilter(effectiveFilter);
        Pageable pageable = buildPageable(effectiveFilter);

        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        return transactionsRepository
                .findAll(TransactionSpecifications.withFilters(user.getId(), effectiveFilter), pageable)
                .map(TransactionMapper::toTransactionResponse);
    }

    private void validateFilter(TransactionFilterRequest filter) {
        if (filter.getStartDate() != null && filter.getEndDate() != null
                && filter.getStartDate().isAfter(filter.getEndDate())) {
            throw new IllegalArgumentException("startDate must not be after endDate");
        }
        if (filter.getMinAmount() != null && filter.getMaxAmount() != null
                && filter.getMinAmount().compareTo(filter.getMaxAmount()) > 0) {
            throw new IllegalArgumentException("minAmount must not be greater than maxAmount");
        }
        if (filter.getPage() < 0) {
            throw new IllegalArgumentException("page must be greater than or equal to 0");
        }
        if (filter.getSize() < 1) {
            throw new IllegalArgumentException("size must be at least 1");
        }
    }

    private Pageable buildPageable(TransactionFilterRequest filter) {
        String sortBy = StringUtils.hasText(filter.getSortBy()) ? filter.getSortBy().trim() : "transactionDate";
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException("Unsupported sortBy field: " + sortBy);
        }

        String sortDirRaw = StringUtils.hasText(filter.getSortDir()) ? filter.getSortDir().trim() : "desc";
        Sort.Direction direction;
        if ("asc".equalsIgnoreCase(sortDirRaw)) {
            direction = Sort.Direction.ASC;
        } else if ("desc".equalsIgnoreCase(sortDirRaw)) {
            direction = Sort.Direction.DESC;
        } else {
            throw new IllegalArgumentException("Unsupported sortDir: " + sortDirRaw.toLowerCase(Locale.ROOT));
        }

        int size = Math.min(filter.getSize(), MAX_PAGE_SIZE);
        Sort sort = Sort.by(direction, sortBy).and(Sort.by(Sort.Direction.DESC, "id"));
        return PageRequest.of(filter.getPage(), size, sort);
    }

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
