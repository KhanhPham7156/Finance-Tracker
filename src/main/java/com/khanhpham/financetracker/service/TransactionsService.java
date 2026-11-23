package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.request.CreateTransactionRequest;
import com.khanhpham.financetracker.dto.response.TransactionResponse;

public interface TransactionsService {
    TransactionResponse createTransaction(String username, CreateTransactionRequest request);

    TransactionResponse getTransactionById(String username, Long id);
}
