package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.request.CreateTransactionRequest;
import com.khanhpham.financetracker.dto.request.TransactionFilterRequest;
import com.khanhpham.financetracker.dto.request.UpdateTransactionRequest;
import com.khanhpham.financetracker.dto.response.TransactionResponse;
import org.springframework.data.domain.Page;

public interface TransactionsService {
    Page<TransactionResponse> getTransactions(String username, TransactionFilterRequest filter);

    TransactionResponse createTransaction(String username, CreateTransactionRequest request);

    TransactionResponse getTransactionById(String username, Long id);

    TransactionResponse updateTransaction(String username, Long id, UpdateTransactionRequest request);

    void deleteTransaction(String username, Long id);
}
