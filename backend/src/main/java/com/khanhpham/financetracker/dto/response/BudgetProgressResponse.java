package com.khanhpham.financetracker.dto.response;

import com.khanhpham.financetracker.model.enums.BudgetPeriod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BudgetProgressResponse {
    private Long budgetId;
    private String name;
    private Long categoryId;
    private String categoryName;
    private BudgetPeriod period;
    private String currencyCode;
    private BigDecimal limitAmount;
    private BigDecimal spentAmount;
    private BigDecimal remainingAmount;
    private BigDecimal spentPercentage;
    private Boolean isOverBudget;
    private Boolean isActive;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate currentPeriodStart;
    private LocalDate currentPeriodEnd;
    private long daysRemaining;
}
