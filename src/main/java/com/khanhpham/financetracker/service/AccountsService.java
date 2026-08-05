package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.request.CreateAccountRequest;
import com.khanhpham.financetracker.dto.response.AccountResponse;

import java.util.List;

public interface AccountsService {
    AccountResponse createAccount(String username, CreateAccountRequest request);
    List<AccountResponse> getAllAccounts(String username);
    AccountResponse getAccountById(String username, Long id);
}
