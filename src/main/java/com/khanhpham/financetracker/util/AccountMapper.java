package com.khanhpham.financetracker.util;

import com.khanhpham.financetracker.dto.response.AccountResponse;
import com.khanhpham.financetracker.model.Accounts;

public class AccountMapper {

    private AccountMapper() {
        // Utility class, prevent instantiation
    }

    public static AccountResponse toAccountResponse(Accounts account) {
        if (account == null) {
            return null;
        }
        return AccountResponse.builder()
                .id(account.getId())
                .userId(account.getUser() != null ? account.getUser().getId() : null)
                .name(account.getName())
                .type(account.getType())
                .currencyCode(account.getCurrencyCode())
                .initialBalance(account.getInitialBalance())
                .currentBalance(account.getCurrentBalance())
                .icon(account.getIcon())
                .color(account.getColor())
                .isActive(account.getIsActive())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }
}
