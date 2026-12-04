package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.response.AnalyticsSummaryResponse;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.TransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal ZERO_SCALED = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final String DEFAULT_CURRENCY = "VND";

    private final UsersRepository usersRepository;
    private final TransactionsRepository transactionsRepository;

    @Override
    public AnalyticsSummaryResponse getSummary(
            String username,
            AnalyticsPeriod period,
            LocalDate startDate,
            LocalDate endDate) {
        return getSummary(username, period, startDate, endDate, LocalDate.now());
    }

    AnalyticsSummaryResponse getSummary(
            String username,
            AnalyticsPeriod period,
            LocalDate startDate,
            LocalDate endDate,
            LocalDate referenceDate) {
        ResolvedRange range = resolveDateRange(period, startDate, endDate, referenceDate);

        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        BigDecimal totalIncome = normalizeAmount(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                user.getId(), null, CategoryType.INCOME, range.startDate(), range.endDate()));
        BigDecimal totalExpense = normalizeAmount(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                user.getId(), null, CategoryType.EXPENSE, range.startDate(), range.endDate()));
        BigDecimal netCashFlow = totalIncome.subtract(totalExpense).setScale(2, RoundingMode.HALF_UP);
        BigDecimal savingsRate = calculateSavingsRate(totalIncome, netCashFlow);
        long transactionCount = transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                user.getId(), range.startDate(), range.endDate());

        log.debug("Computed analytics summary for user={} period={} range=[{}..{}]",
                username, range.effectivePeriod(), range.startDate(), range.endDate());

        return AnalyticsSummaryResponse.builder()
                .period(range.effectivePeriod())
                .startDate(range.startDate())
                .endDate(range.endDate())
                .currencyCode(resolveCurrencyCode(user.getDefaultCurrency()))
                .totalIncome(totalIncome)
                .totalExpense(totalExpense)
                .netCashFlow(netCashFlow)
                .savingsRate(savingsRate)
                .transactionCount(transactionCount)
                .build();
    }

    private ResolvedRange resolveDateRange(
            AnalyticsPeriod period,
            LocalDate startDate,
            LocalDate endDate,
            LocalDate referenceDate) {
        boolean hasStart = startDate != null;
        boolean hasEnd = endDate != null;

        if (hasStart != hasEnd) {
            throw new IllegalArgumentException("Both startDate and endDate must be provided together");
        }

        if (hasStart) {
            if (endDate.isBefore(startDate)) {
                throw new IllegalArgumentException("End date must not be before start date");
            }
            return new ResolvedRange(period, startDate, endDate);
        }

        AnalyticsPeriod effectivePeriod = period != null ? period : AnalyticsPeriod.MONTHLY;
        return switch (effectivePeriod) {
            case DAILY -> new ResolvedRange(effectivePeriod, referenceDate, referenceDate);
            case WEEKLY -> new ResolvedRange(
                    effectivePeriod,
                    referenceDate.with(DayOfWeek.MONDAY),
                    referenceDate.with(DayOfWeek.SUNDAY));
            case MONTHLY -> new ResolvedRange(
                    effectivePeriod,
                    referenceDate.withDayOfMonth(1),
                    referenceDate.withDayOfMonth(referenceDate.lengthOfMonth()));
            case YEARLY -> new ResolvedRange(
                    effectivePeriod,
                    referenceDate.withDayOfYear(1),
                    referenceDate.withDayOfYear(referenceDate.lengthOfYear()));
        };
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {
        return amount != null ? amount.setScale(2, RoundingMode.HALF_UP) : ZERO_SCALED;
    }

    private BigDecimal calculateSavingsRate(BigDecimal totalIncome, BigDecimal netCashFlow) {
        if (totalIncome.compareTo(BigDecimal.ZERO) <= 0) {
            return ZERO_SCALED;
        }
        return netCashFlow.multiply(HUNDRED).divide(totalIncome, 2, RoundingMode.HALF_UP);
    }

    private String resolveCurrencyCode(String userDefaultCurrency) {
        if (userDefaultCurrency != null) {
            String trimmed = userDefaultCurrency.trim();
            if (trimmed.length() == 3) {
                return trimmed.toUpperCase();
            }
        }
        return DEFAULT_CURRENCY;
    }

    private record ResolvedRange(
            AnalyticsPeriod effectivePeriod,
            LocalDate startDate,
            LocalDate endDate) {
    }
}
