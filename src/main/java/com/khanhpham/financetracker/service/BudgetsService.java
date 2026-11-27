package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.response.BudgetResponse;

import java.util.List;

public interface BudgetsService {
    List<BudgetResponse> getActiveBudgets(String username);
}
