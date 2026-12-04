package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.response.AnalyticsSummaryResponse;
import com.khanhpham.financetracker.dto.response.BalanceHistoryPoint;
import com.khanhpham.financetracker.dto.response.BalanceHistoryResponse;
import com.khanhpham.financetracker.dto.response.CategoryAnalyticsResponse;
import com.khanhpham.financetracker.dto.response.CategoryBreakdownItem;
import com.khanhpham.financetracker.dto.response.ComparisonMetricDelta;
import com.khanhpham.financetracker.dto.response.PeriodComparisonResponse;
import com.khanhpham.financetracker.dto.response.PeriodMetricsSummary;
import com.khanhpham.financetracker.dto.response.TopCategoriesResponse;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Accounts;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.AnalyticsPeriod;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.AccountsRepository;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal ZERO_SCALED = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final String DEFAULT_CURRENCY = "VND";
    private static final int DEFAULT_TOP_CATEGORIES_LIMIT = 5;
    private static final int MIN_TOP_CATEGORIES_LIMIT = 1;
    private static final int MAX_TOP_CATEGORIES_LIMIT = 50;

    private final UsersRepository usersRepository;
    private final TransactionsRepository transactionsRepository;
    private final AccountsRepository accountsRepository;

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

    @Override
    public BalanceHistoryResponse getBalanceHistory(
            String username,
            Long accountId,
            LocalDate startDate,
            LocalDate endDate,
            AnalyticsPeriod interval) {
        return getBalanceHistory(username, accountId, startDate, endDate, interval, LocalDate.now());
    }

    BalanceHistoryResponse getBalanceHistory(
            String username,
            Long accountId,
            LocalDate startDate,
            LocalDate endDate,
            AnalyticsPeriod interval,
            LocalDate referenceDate) {
        ResolvedRange range = resolveDateRange(AnalyticsPeriod.MONTHLY, startDate, endDate, referenceDate);
        AnalyticsPeriod effectiveInterval = interval != null ? interval : AnalyticsPeriod.DAILY;

        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        AccountScope scope = resolveAccountScope(user, accountId);

        BigDecimal netBeforeRange = normalizeAmount(
                transactionsRepository.sumSignedNetAmountByUserAndOptionalAccountBeforeDate(
                        user.getId(), accountId, range.startDate()));
        BigDecimal openingBalance = scope.initialBalance().add(netBeforeRange).setScale(2, RoundingMode.HALF_UP);

        Map<LocalDate, TransactionsRepository.DailyCashFlowProjection> cashFlowByDate =
                transactionsRepository.findDailyCashFlowByUserAndOptionalAccountAndDateBetween(
                                user.getId(), accountId, range.startDate(), range.endDate())
                        .stream()
                        .collect(Collectors.toMap(
                                TransactionsRepository.DailyCashFlowProjection::getTransactionDate,
                                p -> p));

        List<BalanceHistoryPoint> points = buildBalanceHistoryPoints(
                range.startDate(), range.endDate(), effectiveInterval, openingBalance, cashFlowByDate);

        BigDecimal closingBalance = points.isEmpty()
                ? openingBalance
                : points.get(points.size() - 1).getBalance();
        BigDecimal netChange = closingBalance.subtract(openingBalance).setScale(2, RoundingMode.HALF_UP);

        log.debug("Computed balance history for user={} accountId={} interval={} range=[{}..{}] points={}",
                username, accountId, effectiveInterval, range.startDate(), range.endDate(), points.size());

        return BalanceHistoryResponse.builder()
                .accountId(scope.accountId())
                .accountName(scope.accountName())
                .interval(effectiveInterval)
                .startDate(range.startDate())
                .endDate(range.endDate())
                .currencyCode(scope.currencyCode())
                .openingBalance(openingBalance)
                .closingBalance(closingBalance)
                .netChange(netChange)
                .points(points)
                .build();
    }

    @Override
    public TopCategoriesResponse getTopCategories(
            String username,
            Integer limit,
            LocalDate startDate,
            LocalDate endDate) {
        return getTopCategories(username, limit, startDate, endDate, LocalDate.now());
    }

    TopCategoriesResponse getTopCategories(
            String username,
            Integer limit,
            LocalDate startDate,
            LocalDate endDate,
            LocalDate referenceDate) {
        int effectiveLimit = limit != null ? limit : DEFAULT_TOP_CATEGORIES_LIMIT;
        if (effectiveLimit < MIN_TOP_CATEGORIES_LIMIT || effectiveLimit > MAX_TOP_CATEGORIES_LIMIT) {
            throw new IllegalArgumentException("Limit must be between 1 and 50");
        }
        ResolvedRange range = resolveDateRange(AnalyticsPeriod.MONTHLY, startDate, endDate, referenceDate);

        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        List<TransactionsRepository.CategoryBreakdownProjection> projections =
                transactionsRepository.findCategoryBreakdownByUserAndTypeAndDateBetween(
                        user.getId(), CategoryType.EXPENSE, range.startDate(), range.endDate());

        BigDecimal totalExpense = projections.stream()
                .map(p -> normalizeAmount(p.getTotalAmount()))
                .reduce(ZERO_SCALED, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        List<CategoryBreakdownItem> sortedItems = projections.stream()
                .map(p -> toBreakdownItem(p, totalExpense))
                .sorted(Comparator
                        .comparing(CategoryBreakdownItem::getAmount, Comparator.reverseOrder())
                        .thenComparing(CategoryBreakdownItem::getCategoryName, Comparator.nullsLast(String::compareToIgnoreCase))
                        .thenComparing(CategoryBreakdownItem::getCategoryId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        int totalCategories = sortedItems.size();
        List<CategoryBreakdownItem> topCategories = sortedItems.stream()
                .limit(effectiveLimit)
                .toList();
        BigDecimal topCategoriesTotal = topCategories.stream()
                .map(CategoryBreakdownItem::getAmount)
                .reduce(ZERO_SCALED, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        log.debug("Computed top categories for user={} limit={} range=[{}..{}] totalCategories={} returned={}",
                username, effectiveLimit, range.startDate(), range.endDate(), totalCategories, topCategories.size());

        return TopCategoriesResponse.builder()
                .startDate(range.startDate())
                .endDate(range.endDate())
                .currencyCode(resolveCurrencyCode(user.getDefaultCurrency()))
                .limit(effectiveLimit)
                .totalCategories(totalCategories)
                .totalExpense(totalExpense)
                .topCategoriesTotal(topCategoriesTotal)
                .categories(topCategories)
                .build();
    }

    @Override
    public PeriodComparisonResponse getPeriodComparison(
            String username,
            AnalyticsPeriod period,
            LocalDate date) {
        return getPeriodComparison(username, period, date, LocalDate.now());
    }

    PeriodComparisonResponse getPeriodComparison(
            String username,
            AnalyticsPeriod period,
            LocalDate date,
            LocalDate referenceDate) {
        AnalyticsPeriod effectivePeriod = period != null ? period : AnalyticsPeriod.MONTHLY;
        if (effectivePeriod != AnalyticsPeriod.MONTHLY && effectivePeriod != AnalyticsPeriod.YEARLY) {
            throw new IllegalArgumentException("Comparison period must be MONTHLY or YEARLY");
        }
        LocalDate effectiveDate = date != null ? date : referenceDate;
        if (effectiveDate.getYear() < 1
                || effectiveDate.getYear() > 9999
                || (effectivePeriod == AnalyticsPeriod.YEARLY && effectiveDate.getYear() <= 1)
                || (effectivePeriod == AnalyticsPeriod.MONTHLY
                        && effectiveDate.getYear() == 1
                        && effectiveDate.getMonthValue() == 1)) {
            throw new IllegalArgumentException(
                    "Comparison date must keep current and previous periods within years 0001 to 9999");
        }

        LocalDate currentStart;
        LocalDate currentEnd;
        LocalDate previousStart;
        LocalDate previousEnd;
        if (effectivePeriod == AnalyticsPeriod.MONTHLY) {
            currentStart = effectiveDate.withDayOfMonth(1);
            currentEnd = effectiveDate.withDayOfMonth(effectiveDate.lengthOfMonth());
            previousStart = currentStart.minusMonths(1);
            previousEnd = previousStart.withDayOfMonth(previousStart.lengthOfMonth());
        } else {
            currentStart = effectiveDate.withDayOfYear(1);
            currentEnd = effectiveDate.withDayOfYear(effectiveDate.lengthOfYear());
            previousStart = currentStart.minusYears(1);
            previousEnd = previousStart.withDayOfYear(previousStart.lengthOfYear());
        }

        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        PeriodMetricsSummary currentPeriod = buildPeriodMetricsSummary(user.getId(), currentStart, currentEnd);
        PeriodMetricsSummary previousPeriod = buildPeriodMetricsSummary(user.getId(), previousStart, previousEnd);

        ComparisonMetricDelta incomeDelta = buildComparisonDelta(
                currentPeriod.getTotalIncome(), previousPeriod.getTotalIncome());
        ComparisonMetricDelta expenseDelta = buildComparisonDelta(
                currentPeriod.getTotalExpense(), previousPeriod.getTotalExpense());
        ComparisonMetricDelta netCashFlowDelta = buildComparisonDelta(
                currentPeriod.getNetCashFlow(), previousPeriod.getNetCashFlow());
        ComparisonMetricDelta savingsRateDelta = buildComparisonDelta(
                currentPeriod.getSavingsRate(), previousPeriod.getSavingsRate());
        long transactionCountChange = currentPeriod.getTransactionCount() - previousPeriod.getTransactionCount();

        log.debug("Computed period comparison for user={} period={} referenceDate={} current=[{}..{}] previous=[{}..{}]",
                username, effectivePeriod, effectiveDate, currentStart, currentEnd, previousStart, previousEnd);

        return PeriodComparisonResponse.builder()
                .period(effectivePeriod)
                .referenceDate(effectiveDate)
                .currencyCode(resolveCurrencyCode(user.getDefaultCurrency()))
                .currentPeriod(currentPeriod)
                .previousPeriod(previousPeriod)
                .income(incomeDelta)
                .expense(expenseDelta)
                .netCashFlow(netCashFlowDelta)
                .savingsRate(savingsRateDelta)
                .transactionCountChange(transactionCountChange)
                .build();
    }

    private PeriodMetricsSummary buildPeriodMetricsSummary(Long userId, LocalDate startDate, LocalDate endDate) {
        BigDecimal totalIncome = normalizeAmount(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                userId, null, CategoryType.INCOME, startDate, endDate));
        BigDecimal totalExpense = normalizeAmount(transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                userId, null, CategoryType.EXPENSE, startDate, endDate));
        BigDecimal netCashFlow = totalIncome.subtract(totalExpense).setScale(2, RoundingMode.HALF_UP);
        BigDecimal savingsRate = calculatePercentage(netCashFlow, totalIncome);
        long transactionCount = transactionsRepository.countByUserIdAndTransactionDateBetweenAndDeletedAtIsNull(
                userId, startDate, endDate);

        return PeriodMetricsSummary.builder()
                .startDate(startDate)
                .endDate(endDate)
                .totalIncome(totalIncome)
                .totalExpense(totalExpense)
                .netCashFlow(netCashFlow)
                .savingsRate(savingsRate)
                .transactionCount(transactionCount)
                .build();
    }

    private ComparisonMetricDelta buildComparisonDelta(BigDecimal current, BigDecimal previous) {
        BigDecimal normalizedCurrent = normalizeAmount(current);
        BigDecimal normalizedPrevious = normalizeAmount(previous);
        BigDecimal change = normalizedCurrent.subtract(normalizedPrevious).setScale(2, RoundingMode.HALF_UP);
        BigDecimal percentageChange = normalizedPrevious.compareTo(BigDecimal.ZERO) == 0
                ? ZERO_SCALED
                : change.multiply(HUNDRED).divide(normalizedPrevious.abs(), 2, RoundingMode.HALF_UP);

        return ComparisonMetricDelta.builder()
                .current(normalizedCurrent)
                .previous(normalizedPrevious)
                .change(change)
                .percentageChange(percentageChange)
                .build();
    }

    private AccountScope resolveAccountScope(Users user, Long accountId) {
        if (accountId != null) {
            Accounts account = accountsRepository.findByIdAndUserIdAndDeletedAtIsNull(accountId, user.getId())
                    .orElseThrow(() -> new AccountNotFoundException("Account not found with id: " + accountId));
            String currency = resolveCurrencyCode(
                    account.getCurrencyCode() != null && !account.getCurrencyCode().isBlank()
                            ? account.getCurrencyCode()
                            : user.getDefaultCurrency());
            return new AccountScope(account.getId(), account.getName(), normalizeAmount(account.getInitialBalance()), currency);
        }

        BigDecimal totalInitial = accountsRepository.findByUserIdAndDeletedAtIsNull(user.getId()).stream()
                .map(a -> normalizeAmount(a.getInitialBalance()))
                .reduce(ZERO_SCALED, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new AccountScope(null, null, totalInitial, resolveCurrencyCode(user.getDefaultCurrency()));
    }

    private List<BalanceHistoryPoint> buildBalanceHistoryPoints(
            LocalDate startDate,
            LocalDate endDate,
            AnalyticsPeriod interval,
            BigDecimal openingBalance,
            Map<LocalDate, TransactionsRepository.DailyCashFlowProjection> cashFlowByDate) {
        List<BalanceHistoryPoint> points = new ArrayList<>();
        BigDecimal runningBalance = openingBalance;
        LocalDate cursor = startDate;

        while (!cursor.isAfter(endDate)) {
            LocalDate bucketEnd = resolveBucketEnd(cursor, endDate, interval);
            BigDecimal bucketIncome = ZERO_SCALED;
            BigDecimal bucketExpense = ZERO_SCALED;

            LocalDate day = cursor;
            while (!day.isAfter(bucketEnd)) {
                TransactionsRepository.DailyCashFlowProjection daily = cashFlowByDate.get(day);
                if (daily != null) {
                    bucketIncome = bucketIncome.add(normalizeAmount(daily.getTotalIncome()));
                    bucketExpense = bucketExpense.add(normalizeAmount(daily.getTotalExpense()));
                }
                day = day.plusDays(1);
            }

            bucketIncome = bucketIncome.setScale(2, RoundingMode.HALF_UP);
            bucketExpense = bucketExpense.setScale(2, RoundingMode.HALF_UP);
            BigDecimal bucketNetChange = bucketIncome.subtract(bucketExpense).setScale(2, RoundingMode.HALF_UP);
            runningBalance = runningBalance.add(bucketNetChange).setScale(2, RoundingMode.HALF_UP);

            points.add(BalanceHistoryPoint.builder()
                    .date(bucketEnd)
                    .periodStart(cursor)
                    .periodEnd(bucketEnd)
                    .balance(runningBalance)
                    .income(bucketIncome)
                    .expense(bucketExpense)
                    .netChange(bucketNetChange)
                    .build());

            cursor = bucketEnd.plusDays(1);
        }

        return points;
    }

    private LocalDate resolveBucketEnd(LocalDate bucketStart, LocalDate rangeEnd, AnalyticsPeriod interval) {
        LocalDate rawEnd = switch (interval) {
            case DAILY -> bucketStart;
            case WEEKLY -> bucketStart.with(DayOfWeek.SUNDAY);
            case MONTHLY -> bucketStart.withDayOfMonth(bucketStart.lengthOfMonth());
            case YEARLY -> bucketStart.withDayOfYear(bucketStart.lengthOfYear());
        };
        return rawEnd.isAfter(rangeEnd) ? rangeEnd : rawEnd;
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

    private record AccountScope(
            Long accountId,
            String accountName,
            BigDecimal initialBalance,
            String currencyCode) {
    }
}
