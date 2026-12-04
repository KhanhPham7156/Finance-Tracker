package com.khanhpham.financetracker.dto.response;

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
public class TopCategoriesResponse {
    private LocalDate startDate;
    private LocalDate endDate;
    private String currencyCode;
    private int limit;
    private int totalCategories;
    private BigDecimal totalExpense;
    private BigDecimal topCategoriesTotal;
    private List<CategoryBreakdownItem> categories;
}
