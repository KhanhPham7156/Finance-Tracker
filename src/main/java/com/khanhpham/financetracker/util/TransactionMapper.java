package com.khanhpham.financetracker.util;

import com.khanhpham.financetracker.dto.response.TransactionResponse;
import com.khanhpham.financetracker.model.Transactions;

public class TransactionMapper {

    private TransactionMapper() {
        // Utility class, prevent instantiation
    }

    public static TransactionResponse toTransactionResponse(Transactions transaction) {
        if (transaction == null) {
            return null;
        }

        return TransactionResponse.builder()
                .id(transaction.getId())
                .userId(transaction.getUser() != null ? transaction.getUser().getId() : null)
                .accountId(transaction.getAccount() != null ? transaction.getAccount().getId() : null)
                .accountName(transaction.getAccount() != null ? transaction.getAccount().getName() : null)
                .categoryId(transaction.getCategory() != null ? transaction.getCategory().getId() : null)
                .categoryName(transaction.getCategory() != null ? transaction.getCategory().getName() : null)
                .categoryType(transaction.getCategory() != null ? transaction.getCategory().getType() : null)
                .receiptId(transaction.getReceipt() != null ? transaction.getReceipt().getId() : null)
                .amount(transaction.getAmount())
                .currencyCode(transaction.getCurrencyCode())
                .merchant(transaction.getMerchant())
                .location(transaction.getLocation())
                .description(transaction.getDescription())
                .transactionDate(transaction.getTransactionDate())
                .createdAt(transaction.getCreatedAt())
                .updatedAt(transaction.getUpdatedAt())
                .build();
    }
}
