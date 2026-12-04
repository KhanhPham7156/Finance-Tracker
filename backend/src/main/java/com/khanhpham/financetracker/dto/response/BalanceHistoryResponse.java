package com.khanhpham.financetracker.dto.response;

import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BalanceHistoryResponse {
    private Long accountId;
    private String accountName;
    private AnalyticsPeriod interval;
    private LocalDate startDate;
    private LocalDate endDate;
    private String currencyCode;
    private BigDecimal openingBalance;
    private BigDecimal closingBalance;
    private BigDecimal netChange;
    private List<BalanceHistoryPoint> points;
}
