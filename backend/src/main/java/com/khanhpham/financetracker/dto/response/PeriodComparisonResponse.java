package com.khanhpham.financetracker.dto.response;

import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PeriodComparisonResponse {
    private AnalyticsPeriod period;
    private LocalDate referenceDate;
    private String currencyCode;
    private PeriodMetricsSummary currentPeriod;
    private PeriodMetricsSummary previousPeriod;
    private ComparisonMetricDelta income;
    private ComparisonMetricDelta expense;
    private ComparisonMetricDelta netCashFlow;
    private ComparisonMetricDelta savingsRate;
    private long transactionCountChange;
}
