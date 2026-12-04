package com.khanhpham.financetracker.dto.response;

import com.khanhpham.financetracker.model.enums.CategoryType;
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
public class CategoryAnalyticsResponse {
    private CategoryType type;
    private LocalDate startDate;
    private LocalDate endDate;
    private String currencyCode;
    private BigDecimal totalAmount;
    private List<CategoryBreakdownItem> categories;
}
