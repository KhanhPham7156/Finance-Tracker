package com.khanhpham.financetracker.dto.response;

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
public class BalanceHistoryPoint {
    private LocalDate date;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal balance;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal netChange;
}
