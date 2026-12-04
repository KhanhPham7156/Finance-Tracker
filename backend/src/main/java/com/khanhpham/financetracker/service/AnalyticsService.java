package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.response.AnalyticsSummaryResponse;
import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;

import java.time.LocalDate;

public interface AnalyticsService {

    AnalyticsSummaryResponse getSummary(String username, AnalyticsPeriod period, LocalDate startDate, LocalDate endDate);
}
