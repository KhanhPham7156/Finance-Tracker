package com.khanhpham.financetracker.dto.response;

import com.khanhpham.financetracker.model.enums.AccountType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountResponse {
    private Long id;
    private Long userId;
    private String name;
    private AccountType type;
    private String currencyCode;
    private BigDecimal initialBalance;
    private BigDecimal currentBalance;
    private String icon;
    private String color;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
