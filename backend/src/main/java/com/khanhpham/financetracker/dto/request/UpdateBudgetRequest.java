package com.khanhpham.financetracker.dto.request;

import com.khanhpham.financetracker.model.enums.BudgetPeriod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class UpdateBudgetRequest {

    private Long categoryId;

    @NotBlank(message = "Budget name is required")
    @Size(max = 100, message = "Budget name must not exceed 100 characters")
    private String name;

    @NotNull(message = "Limit amount is required")
    @DecimalMin(value = "0.01", message = "Limit amount must be greater than 0")
    @Digits(integer = 16, fraction = 2, message = "Limit amount must have at most 16 integer digits and 2 decimal places")
    private BigDecimal limitAmount;

    @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
    private String currencyCode;

    @NotNull(message = "Budget period is required")
    private BudgetPeriod period;

    private LocalDate startDate;

    private LocalDate endDate;

    private Boolean isActive;
}
