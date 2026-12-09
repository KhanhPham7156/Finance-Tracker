package com.khanhpham.financetracker.dto.request;

import com.khanhpham.financetracker.model.enums.CategoryType;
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
public class TransactionFilterRequest {
    private LocalDate startDate;
    private LocalDate endDate;
    private Long accountId;
    private Long categoryId;
    private CategoryType type;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
    private String search;

    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 20;

    @Builder.Default
    private String sortBy = "transactionDate";

    @Builder.Default
    private String sortDir = "desc";
}
