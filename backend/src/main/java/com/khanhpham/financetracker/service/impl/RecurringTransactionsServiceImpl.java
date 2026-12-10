package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.RecurringTransactions;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.RecurringTransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.service.RecurringTransactionsService;
import com.khanhpham.financetracker.util.RecurringTransactionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        List<RecurringTransactions> schedules = (isActive == null)
                ? recurringTransactionsRepository.findAllByUserIdAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(user.getId())
                : recurringTransactionsRepository.findAllByUserIdAndIsActiveAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(user.getId(), isActive);

        log.debug("Fetched {} recurring transaction schedules for user={} (isActive={})",
                schedules.size(), username, isActive);

        return schedules.stream()
                .map(RecurringTransactionMapper::toResponse)
                .toList();
    }
}
