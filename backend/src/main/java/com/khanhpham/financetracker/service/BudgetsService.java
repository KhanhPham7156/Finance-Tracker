package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.request.CreateBudgetRequest;
import com.khanhpham.financetracker.dto.request.UpdateBudgetRequest;
import com.khanhpham.financetracker.dto.response.BudgetAlertResponse;
import com.khanhpham.financetracker.dto.response.BudgetProgressResponse;
import com.khanhpham.financetracker.dto.response.BudgetResponse;

import java.util.List;

public interface BudgetsService {
    List<BudgetResponse> getActiveBudgets(String username);

    List<BudgetAlertResponse> getBudgetAlerts(String username);

    BudgetResponse createBudget(String username, CreateBudgetRequest request);

    BudgetProgressResponse getBudgetProgress(String username, Long budgetId);

    BudgetResponse updateBudget(String username, Long budgetId, UpdateBudgetRequest request);

    void deleteBudget(String username, Long budgetId);
}
