package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.request.CreateRecurringTransactionRequest;
import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;

import java.util.List;

public interface RecurringTransactionsService {

    List<RecurringTransactionResponse> getRecurringTransactions(String username, Boolean isActive);

    RecurringTransactionResponse createRecurringTransaction(String username, CreateRecurringTransactionRequest request);
}
