package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.response.AnalyticsSummaryResponse;
import com.khanhpham.financetracker.dto.response.BalanceHistoryResponse;
import com.khanhpham.financetracker.dto.response.CategoryAnalyticsResponse;
import com.khanhpham.financetracker.dto.response.PeriodComparisonResponse;
import com.khanhpham.financetracker.dto.response.TopCategoriesResponse;
import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/summary")
    public ResponseEntity<AnalyticsSummaryResponse> getSummary(
            Authentication authentication,
            @RequestParam(required = false) AnalyticsPeriod period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String username = extractUsername(authentication);
        AnalyticsSummaryResponse response = analyticsService.getSummary(username, period, startDate, endDate);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/categories")
    public ResponseEntity<CategoryAnalyticsResponse> getCategoryBreakdown(
            Authentication authentication,
            @RequestParam(required = false) CategoryType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String username = extractUsername(authentication);
        CategoryAnalyticsResponse response = analyticsService.getCategoryBreakdown(username, type, startDate, endDate);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/balance-history")
    public ResponseEntity<BalanceHistoryResponse> getBalanceHistory(
            Authentication authentication,
            @RequestParam(required = false) Long accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) AnalyticsPeriod interval) {
        String username = extractUsername(authentication);
        BalanceHistoryResponse response = analyticsService.getBalanceHistory(
                username, accountId, startDate, endDate, interval);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/top-categories")
    public ResponseEntity<TopCategoriesResponse> getTopCategories(
            Authentication authentication,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String username = extractUsername(authentication);
        TopCategoriesResponse response = analyticsService.getTopCategories(username, limit, startDate, endDate);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/comparison")
    public ResponseEntity<PeriodComparisonResponse> getPeriodComparison(
            Authentication authentication,
            @RequestParam(required = false) AnalyticsPeriod period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        String username = extractUsername(authentication);
        PeriodComparisonResponse response = analyticsService.getPeriodComparison(username, period, date);
        return ResponseEntity.ok(response);
    }

    private String extractUsername(Authentication authentication) {
        return (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
