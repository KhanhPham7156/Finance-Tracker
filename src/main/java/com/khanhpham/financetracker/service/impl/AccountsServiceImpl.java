package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateAccountRequest;
import com.khanhpham.financetracker.dto.response.AccountResponse;
import com.khanhpham.financetracker.exception.AccountAlreadyExistsException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Accounts;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.service.AccountsService;
import com.khanhpham.financetracker.util.AccountMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import com.khanhpham.financetracker.exception.AccountNotFoundException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountsServiceImpl implements AccountsService {

    private final AccountsRepository accountsRepository;
    private final UsersRepository usersRepository;

    @Override
    @Transactional
    public AccountResponse createAccount(String username, CreateAccountRequest request) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        String accountName = request.getName().trim();
        if (accountsRepository.existsByUserIdAndNameIgnoreCaseAndDeletedAtIsNull(user.getId(), accountName)) {
            throw new AccountAlreadyExistsException("Account with name '" + accountName + "' already exists");
        }

        String currencyCode = (request.getCurrencyCode() != null && !request.getCurrencyCode().isBlank())
                ? request.getCurrencyCode().trim().toUpperCase()
                : "VND";

        Accounts account = Accounts.builder()
                .user(user)
                .name(accountName)
                .type(request.getType())
                .currencyCode(currencyCode)
                .initialBalance(request.getInitialBalance())
                .currentBalance(request.getInitialBalance())
                .icon(request.getIcon())
                .color(request.getColor())
                .isActive(true)
                .build();

        Accounts savedAccount = accountsRepository.save(account);

        return AccountMapper.toAccountResponse(savedAccount);
    }

    @Override
    public List<AccountResponse> getAllAccounts(String username) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        List<Accounts> accounts = accountsRepository.findByUserIdAndDeletedAtIsNull(user.getId());
        return accounts.stream()
                .map(AccountMapper::toAccountResponse)
                .toList();
    }

    @Override 
    public AccountResponse getAccountById(String username, Long id){
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        Accounts account = accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(id, user.getId())
                .orElseThrow(() -> new AccountNotFoundException("Account not found with id: " + id));

        return AccountMapper.toAccountResponse(account);
    }
}
