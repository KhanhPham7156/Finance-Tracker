package com.khanhpham.financetracker.util;

import com.khanhpham.financetracker.dto.response.BudgetAlertResponse;
import com.khanhpham.financetracker.dto.response.BudgetProgressResponse;
import com.khanhpham.financetracker.dto.response.BudgetResponse;
import com.khanhpham.financetracker.model.Budgets;
import com.khanhpham.financetracker.model.enums.BudgetAlertLevel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class BudgetMapper {

    public static final BigDecimal WARNING_THRESHOLD_PERCENTAGE = new BigDecimal("80.00");
    public static final BigDecimal EXCEEDED_THRESHOLD_PERCENTAGE = new BigDecimal("100.00");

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
        BigDecimal spentPercentage = calculateSpentPercentage(safeSpent, limit);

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

    public static BudgetProgressResponse toBudgetProgressResponse(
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
        BigDecimal spentPercentage = calculateSpentPercentage(safeSpent, limit);
        boolean isOverBudget = safeSpent.compareTo(limit) > 0;

        return BudgetProgressResponse.builder()
                .budgetId(budget.getId())
                .name(budget.getName())
                .categoryId(budget.getCategory() != null ? budget.getCategory().getId() : null)
                .categoryName(budget.getCategory() != null ? budget.getCategory().getName() : null)
                .period(budget.getPeriod())
                .currencyCode(budget.getCurrencyCode())
                .limitAmount(limit)
                .spentAmount(safeSpent)
                .remainingAmount(remaining)
                .spentPercentage(spentPercentage)
                .isOverBudget(isOverBudget)
                .isActive(budget.getIsActive())
                .startDate(budget.getStartDate())
                .endDate(budget.getEndDate())
                .currentPeriodStart(currentPeriodStart)
                .currentPeriodEnd(currentPeriodEnd)
                .daysRemaining(daysRemaining)
                .build();
    }

    public static BudgetAlertResponse toBudgetAlertResponse(
            Budgets budget,
            BigDecimal spentAmount,
            BudgetAlertLevel alertLevel,
            LocalDate currentPeriodStart,
            LocalDate currentPeriodEnd,
            long daysRemaining) {
        if (budget == null || alertLevel == null) {
            return null;
        }

        BigDecimal safeSpent = spentAmount != null ? spentAmount : BigDecimal.ZERO;
        BigDecimal limit = budget.getLimitAmount() != null ? budget.getLimitAmount() : BigDecimal.ZERO;
        BigDecimal remaining = limit.subtract(safeSpent);
        BigDecimal spentPercentage = calculateSpentPercentage(safeSpent, limit);
        boolean isExceeded = alertLevel == BudgetAlertLevel.EXCEEDED;
        BigDecimal exceededAmount = isExceeded ? safeSpent.subtract(limit) : BigDecimal.ZERO;
        BigDecimal thresholdPercentage = isExceeded ? EXCEEDED_THRESHOLD_PERCENTAGE : WARNING_THRESHOLD_PERCENTAGE;
        String message = isExceeded
                ? String.format("Budget '%s' has exceeded its limit (%s%% spent)", budget.getName(), spentPercentage.toPlainString())
                : String.format("Budget '%s' has reached %s%% of its limit", budget.getName(), spentPercentage.toPlainString());

        return BudgetAlertResponse.builder()
                .budgetId(budget.getId())
                .name(budget.getName())
                .categoryId(budget.getCategory() != null ? budget.getCategory().getId() : null)
                .categoryName(budget.getCategory() != null ? budget.getCategory().getName() : null)
                .period(budget.getPeriod())
                .currencyCode(budget.getCurrencyCode())
                .limitAmount(limit)
                .spentAmount(safeSpent)
                .remainingAmount(remaining)
                .exceededAmount(exceededAmount)
                .spentPercentage(spentPercentage)
                .alertLevel(alertLevel)
                .thresholdPercentage(thresholdPercentage)
                .message(message)
                .currentPeriodStart(currentPeriodStart)
                .currentPeriodEnd(currentPeriodEnd)
                .daysRemaining(daysRemaining)
                .build();
    }

    private static BigDecimal calculateSpentPercentage(BigDecimal safeSpent, BigDecimal limit) {
        return limit.compareTo(BigDecimal.ZERO) > 0
                ? safeSpent.multiply(BigDecimal.valueOf(100)).divide(limit, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
    }
}
