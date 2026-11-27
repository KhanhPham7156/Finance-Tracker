package com.khanhpham.financetracker.util;

import com.khanhpham.financetracker.dto.response.BudgetResponse;
import com.khanhpham.financetracker.model.Budgets;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class BudgetMapper {

    private BudgetMapper() {
        // Utility class, prevent instantiation
    }

    public static BudgetResponse toBudgetResponse(
            Budgets budget,
            BigDecimal spentAmount,
            LocalDate currentPeriodStart,
            LocalDate currentPeriodEnd,
            long daysRemaining) {
        if (budget == null) {
            return null;
        }

        BigDecimal safeSpent = spentAmount != null ? spentAmount : BigDecimal.ZERO;
        BigDecimal limit = budget.getLimitAmount() != null ? budget.getLimitAmount() : BigDecimal.ZERO;
        BigDecimal remaining = limit.subtract(safeSpent);
        BigDecimal spentPercentage = limit.compareTo(BigDecimal.ZERO) > 0
                ? safeSpent.multiply(BigDecimal.valueOf(100)).divide(limit, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return BudgetResponse.builder()
                .id(budget.getId())
                .userId(budget.getUser() != null ? budget.getUser().getId() : null)
                .categoryId(budget.getCategory() != null ? budget.getCategory().getId() : null)
                .categoryName(budget.getCategory() != null ? budget.getCategory().getName() : null)
                .name(budget.getName())
                .limitAmount(limit)
                .spentAmount(safeSpent)
                .remainingAmount(remaining)
                .spentPercentage(spentPercentage)
                .currencyCode(budget.getCurrencyCode())
                .period(budget.getPeriod())
                .startDate(budget.getStartDate())
                .endDate(budget.getEndDate())
                .currentPeriodStart(currentPeriodStart)
                .currentPeriodEnd(currentPeriodEnd)
                .daysRemaining(daysRemaining)
                .isActive(budget.getIsActive())
                .createdAt(budget.getCreatedAt())
                .updatedAt(budget.getUpdatedAt())
                .build();
    }
}
