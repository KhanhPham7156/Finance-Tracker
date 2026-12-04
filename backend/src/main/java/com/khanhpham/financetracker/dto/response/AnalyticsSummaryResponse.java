package com.khanhpham.financetracker.dto.response;

import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsSummaryResponse {
    private AnalyticsPeriod period;
    private LocalDate startDate;
    private LocalDate endDate;
    private String currencyCode;
    private BigDecimal totalIncome;
    private BigDecimal totalExpense;
    private BigDecimal netCashFlow;
    private BigDecimal savingsRate;
    private long transactionCount;
}
