package com.khanhpham.financetracker.dto.request;

import com.khanhpham.financetracker.model.enums.AccountType;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateAccountRequest {

    @Size(max = 100, message = "Account name must not exceed 100 characters")
    private String name;

    private AccountType type;

    @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
    private String currencyCode;

    @Size(max = 50, message = "Icon name must not exceed 50 characters")
    private String icon;

    @Size(max = 7, message = "Color code must not exceed 7 characters")
    private String color;

    private Boolean isActive;
}
