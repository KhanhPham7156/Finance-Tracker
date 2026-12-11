package com.khanhpham.financetracker.util;

import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;
import com.khanhpham.financetracker.model.RecurringTransactions;

public class RecurringTransactionMapper {

    private RecurringTransactionMapper() {
        // Utility class, prevent instantiation
    }

    public static RecurringTransactionResponse toResponse(RecurringTransactions schedule) {
        if (schedule == null) {
            return null;
        }

        return RecurringTransactionResponse.builder()
                .id(schedule.getId())
                .userId(schedule.getUser() != null ? schedule.getUser().getId() : null)
                .accountId(schedule.getAccount() != null ? schedule.getAccount().getId() : null)
                .accountName(schedule.getAccount() != null ? schedule.getAccount().getName() : null)
                .categoryId(schedule.getCategory() != null ? schedule.getCategory().getId() : null)
                .categoryName(schedule.getCategory() != null ? schedule.getCategory().getName() : null)
                .categoryType(schedule.getCategory() != null ? schedule.getCategory().getType() : null)
                .amount(schedule.getAmount())
                .currencyCode(schedule.getCurrencyCode())
                .merchant(schedule.getMerchant())
                .location(schedule.getLocation())
                .description(schedule.getDescription())
                .frequency(schedule.getFrequency())
                .startDate(schedule.getStartDate())
                .endDate(schedule.getEndDate())
                .nextExecutionDate(schedule.getNextExecutionDate())
                .lastExecutedDate(schedule.getLastExecutedDate())
                .isActive(schedule.getIsActive())
                .createdAt(schedule.getCreatedAt())
                .updatedAt(schedule.getUpdatedAt())
                .build();
    }
}
