package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.response.AnalyticsSummaryResponse;
import com.khanhpham.financetracker.dto.response.BalanceHistoryResponse;
import com.khanhpham.financetracker.dto.response.CategoryAnalyticsResponse;
import com.khanhpham.financetracker.dto.response.PeriodComparisonResponse;
import com.khanhpham.financetracker.dto.response.TopCategoriesResponse;
import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;
import com.khanhpham.financetracker.model.enums.CategoryType;

import java.time.LocalDate;

public interface AnalyticsService {

    AnalyticsSummaryResponse getSummary(String username, AnalyticsPeriod period, LocalDate startDate, LocalDate endDate);

    CategoryAnalyticsResponse getCategoryBreakdown(String username, CategoryType type, LocalDate startDate, LocalDate endDate);

    BalanceHistoryResponse getBalanceHistory(
            String username,
            Long accountId,
            LocalDate startDate,
            LocalDate endDate,
            AnalyticsPeriod interval);

    TopCategoriesResponse getTopCategories(
            String username,
            Integer limit,
            LocalDate startDate,
            LocalDate endDate);

    PeriodComparisonResponse getPeriodComparison(
            String username,
            AnalyticsPeriod period,
            LocalDate date);
}
