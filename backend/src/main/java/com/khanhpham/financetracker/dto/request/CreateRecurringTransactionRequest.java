package com.khanhpham.financetracker.dto.request;

import com.khanhpham.financetracker.model.enums.RecurringFrequency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class CreateRecurringTransactionRequest {

    @NotNull(message = "Account ID is required")
    private Long accountId;

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @Digits(integer = 16, fraction = 2, message = "Amount must have at most 16 integer digits and 2 decimal places")
    private BigDecimal amount;

    @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency code must be 3 alphabetic characters")
    private String currencyCode;

    @Size(max = 255, message = "Merchant must not exceed 255 characters")
    private String merchant;

    @Size(max = 255, message = "Location must not exceed 255 characters")
    private String location;

    private String description;

    @NotNull(message = "Frequency is required")
    private RecurringFrequency frequency;

    private LocalDate startDate;

    private LocalDate endDate;

    private Boolean isActive;
}
