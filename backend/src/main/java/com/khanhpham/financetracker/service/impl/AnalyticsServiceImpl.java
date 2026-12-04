package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.response.AnalyticsSummaryResponse;
import com.khanhpham.financetracker.dto.response.CategoryAnalyticsResponse;
import com.khanhpham.financetracker.dto.response.CategoryBreakdownItem;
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
import java.util.Comparator;
import java.util.List;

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
        BigDecimal savingsRate = calculatePercentage(netCashFlow, totalIncome);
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

    @Override
    public CategoryAnalyticsResponse getCategoryBreakdown(
            String username,
            CategoryType type,
            LocalDate startDate,
            LocalDate endDate) {
        return getCategoryBreakdown(username, type, startDate, endDate, LocalDate.now());
    }

    CategoryAnalyticsResponse getCategoryBreakdown(
            String username,
            CategoryType type,
            LocalDate startDate,
            LocalDate endDate,
            LocalDate referenceDate) {
        ResolvedRange range = resolveDateRange(AnalyticsPeriod.MONTHLY, startDate, endDate, referenceDate);
        CategoryType effectiveType = type != null ? type : CategoryType.EXPENSE;

        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        List<TransactionsRepository.CategoryBreakdownProjection> projections =
                transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                        user.getId(), effectiveType, range.startDate(), range.endDate());

        BigDecimal totalAmount = projections.stream()
                .map(p -> normalizeAmount(p.getTotalAmount()))
                .reduce(ZERO_SCALED, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        List<CategoryBreakdownItem> items = projections.stream()
                .map(p -> toBreakdownItem(p, totalAmount))
                .sorted(Comparator
                        .comparing(CategoryBreakdownItem::getAmount, Comparator.reverseOrder())
                        .thenComparing(CategoryBreakdownItem::getCategoryName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();

        log.debug("Computed category breakdown for user={} type={} range=[{}..{}] categories={}",
                username, effectiveType, range.startDate(), range.endDate(), items.size());

        return CategoryAnalyticsResponse.builder()
                .type(effectiveType)
                .startDate(range.startDate())
                .endDate(range.endDate())
                .currencyCode(resolveCurrencyCode(user.getDefaultCurrency()))
                .totalAmount(totalAmount)
                .categories(items)
                .build();
    }

    private CategoryBreakdownItem toBreakdownItem(
            TransactionsRepository.CategoryBreakdownProjection projection,
            BigDecimal totalAmount) {
        BigDecimal amount = normalizeAmount(projection.getTotalAmount());
        long count = projection.getTransactionCount() != null ? projection.getTransactionCount() : 0L;
        return CategoryBreakdownItem.builder()
                .categoryId(projection.getCategoryId())
                .categoryName(projection.getCategoryName())
                .icon(projection.getIcon())
                .color(projection.getColor())
                .amount(amount)
                .percentage(calculatePercentage(amount, totalAmount))
                .transactionCount(count)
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

    private BigDecimal calculatePercentage(BigDecimal numerator, BigDecimal denominator) {
        if (denominator.compareTo(BigDecimal.ZERO) <= 0) {
            return ZERO_SCALED;
        }
        return numerator.multiply(HUNDRED).divide(denominator, 2, RoundingMode.HALF_UP);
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
