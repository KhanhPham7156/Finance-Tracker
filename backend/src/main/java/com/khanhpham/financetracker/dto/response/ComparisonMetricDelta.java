package com.khanhpham.financetracker.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComparisonMetricDelta {
    private BigDecimal current;
    private BigDecimal previous;
    private BigDecimal change;
    private BigDecimal percentageChange;
}
