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
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.RecurringTransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.security.SecurityUserContext;
import com.khanhpham.financetracker.service.RecurringTransactionsService;
import com.khanhpham.financetracker.util.RecurringTransactionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecurringTransactionsServiceImpl implements RecurringTransactionsService {

    private final RecurringTransactionsRepository recurringTransactionsRepository;
    private final UsersRepository usersRepository;
    private final AccountsRepository accountsRepository;
    private final CategoriesRepository categoriesRepository;

    @Override
    public List<RecurringTransactionResponse> getRecurringTransactions(String username, Boolean isActive) {
        Users user = findActiveUser(username);

        List<RecurringTransactions> schedules = (isActive == null)
                ? recurringTransactionsRepository.findAllByUserIdAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(user.getId())
                : recurringTransactionsRepository.findAllByUserIdAndIsActiveAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(user.getId(), isActive);

        log.debug("Fetched {} recurring transaction schedules for user={} (isActive={})",
                schedules.size(), username, isActive);

        return schedules.stream()
                .map(RecurringTransactionMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public RecurringTransactionResponse createRecurringTransaction(String username, CreateRecurringTransactionRequest request) {
        return createRecurringTransaction(username, request, LocalDate.now());
    }

    RecurringTransactionResponse createRecurringTransaction(
            String username,
            CreateRecurringTransactionRequest request,
            LocalDate referenceDate) {
        Users user = findActiveUser(username);
        Accounts account = findOwnedActiveAccount(request.getAccountId(), user.getId());
        Categories category = findAccessibleCategory(request.getCategoryId(), user.getId());

        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : referenceDate;
        LocalDate endDate = request.getEndDate();
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate must not be before startDate");
        }

        String currencyCode = resolveCurrencyCode(request.getCurrencyCode(), account.getCurrencyCode());
        Boolean isActive = request.getIsActive() != null ? request.getIsActive() : Boolean.TRUE;

        Users userRef = SecurityUserContext.resolveUserReference(username, user, usersRepository);

        RecurringTransactions schedule = RecurringTransactions.builder()
                .user(userRef)
                .account(account)
                .category(category)
                .amount(request.getAmount())
                .currencyCode(currencyCode)
                .merchant(trimToNull(request.getMerchant()))
                .location(trimToNull(request.getLocation()))
                .description(trimToNull(request.getDescription()))
                .frequency(request.getFrequency())
                .startDate(startDate)
                .endDate(endDate)
                .nextExecutionDate(startDate)
                .isActive(isActive)
                .build();

        RecurringTransactions saved = recurringTransactionsRepository.save(schedule);
        log.info("Created recurring transaction id={} for user={} frequency={}",
                saved.getId(), username, saved.getFrequency());

        return RecurringTransactionMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public RecurringTransactionResponse updateRecurringTransaction(
            String username,
            Long id,
            UpdateRecurringTransactionRequest request) {
        Users user = findActiveUser(username);

        RecurringTransactions schedule = recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(id, user.getId())
                .orElseThrow(() -> new RecurringTransactionNotFoundException("Recurring transaction not found with id: " + id));

        Accounts account = resolveTargetAccount(request.getAccountId(), schedule.getAccount(), user.getId());
        Categories category = findAccessibleCategory(request.getCategoryId(), user.getId());

        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : schedule.getStartDate();
        LocalDate endDate = request.getEndDate();
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate must not be before startDate");
        }

        LocalDate nextExecutionDate = resolveNextExecutionDate(
                request.getNextExecutionDate(),
                schedule.getNextExecutionDate(),
                startDate,
                endDate
        );

        String currencyCode = resolveCurrencyCode(request.getCurrencyCode(), schedule.getCurrencyCode());
        Boolean isActive = request.getIsActive() != null ? request.getIsActive() : schedule.getIsActive();

        schedule.setAccount(account);
        schedule.setCategory(category);
        schedule.setAmount(request.getAmount());
        schedule.setCurrencyCode(currencyCode);
        schedule.setMerchant(trimToNull(request.getMerchant()));
        schedule.setLocation(trimToNull(request.getLocation()));
        schedule.setDescription(trimToNull(request.getDescription()));
        schedule.setFrequency(request.getFrequency());
        schedule.setStartDate(startDate);
        schedule.setEndDate(endDate);
        schedule.setNextExecutionDate(nextExecutionDate);
        schedule.setIsActive(isActive);

        RecurringTransactions saved = recurringTransactionsRepository.save(schedule);
        log.info("Updated recurring transaction id={} for user={} frequency={}",
                saved.getId(), username, saved.getFrequency());

        return RecurringTransactionMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteRecurringTransaction(String username, Long id) {
        Users user = findActiveUser(username);

        RecurringTransactions schedule = recurringTransactionsRepository.findByIdAndUserIdAndDeletedAtIsNull(id, user.getId())
                .orElseThrow(() -> new RecurringTransactionNotFoundException("Recurring transaction not found with id: " + id));

        schedule.setDeletedAt(LocalDateTime.now());
        schedule.setIsActive(false);
        recurringTransactionsRepository.save(schedule);
        log.info("Soft deleted recurring transaction id={} for user={}", schedule.getId(), username);
    }

    private Accounts resolveTargetAccount(Long requestedAccountId, Accounts existingAccount, Long userId) {
        if (requestedAccountId != null) {
            return findOwnedActiveAccount(requestedAccountId, userId);
        }
        if (existingAccount == null
                || existingAccount.getDeletedAt() != null
                || !Boolean.TRUE.equals(existingAccount.getIsActive())) {
            Long existingId = existingAccount != null ? existingAccount.getId() : null;
            throw new AccountNotFoundException("Account is inactive or deleted with id: " + existingId);
        }
        return existingAccount;
    }

    private LocalDate resolveNextExecutionDate(
            LocalDate requestedNextExecutionDate,
            LocalDate existingNextExecutionDate,
            LocalDate startDate,
            LocalDate endDate) {
        if (requestedNextExecutionDate != null) {
            if (requestedNextExecutionDate.isBefore(startDate)) {
                throw new IllegalArgumentException("nextExecutionDate must not be before startDate");
            }
            if (endDate != null && requestedNextExecutionDate.isAfter(endDate)) {
                throw new IllegalArgumentException("nextExecutionDate must not be after endDate");
            }
            return requestedNextExecutionDate;
        }

        if (existingNextExecutionDate == null
                || existingNextExecutionDate.isBefore(startDate)
                || (endDate != null && existingNextExecutionDate.isAfter(endDate))) {
            return startDate;
        }
        return existingNextExecutionDate;
    }

    private Users findActiveUser(String username) {
        return SecurityUserContext.resolveActiveUser(username, usersRepository);
    }

    private Accounts findOwnedActiveAccount(Long accountId, Long userId) {
        Accounts account = accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(accountId, userId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found with id: " + accountId));

        if (!Boolean.TRUE.equals(account.getIsActive())) {
            throw new AccountNotFoundException("Account is inactive with id: " + accountId);
        }
        return account;
    }

    private Categories findAccessibleCategory(Long categoryId, Long userId) {
        Categories category = categoriesRepository.findByIdAndDeletedAtIsNull(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found with id: " + categoryId));

        boolean isAccessible = Boolean.TRUE.equals(category.getIsDefault())
                || (category.getUser() != null && category.getUser().getId().equals(userId));
        if (!isAccessible) {
            throw new CategoryNotFoundException("Category not found with id: " + categoryId);
        }
        return category;
    }

    private String resolveCurrencyCode(String requestedCurrency, String fallbackCurrency) {
        if (StringUtils.hasText(requestedCurrency)) {
            return requestedCurrency.trim().toUpperCase(Locale.ROOT);
        }
        if (StringUtils.hasText(fallbackCurrency)) {
            return fallbackCurrency.trim().toUpperCase(Locale.ROOT);
        }
        return "VND";
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
