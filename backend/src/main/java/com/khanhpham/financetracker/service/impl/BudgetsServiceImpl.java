package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateBudgetRequest;
import com.khanhpham.financetracker.dto.request.UpdateBudgetRequest;
import com.khanhpham.financetracker.dto.response.BudgetAlertResponse;
import com.khanhpham.financetracker.dto.response.BudgetProgressResponse;
import com.khanhpham.financetracker.dto.response.BudgetResponse;
import com.khanhpham.financetracker.exception.BudgetAlreadyExistsException;
import com.khanhpham.financetracker.exception.BudgetNotFoundException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.CategoryTypeMismatchException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Budgets;
import com.khanhpham.financetracker.model.Categories;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.BudgetAlertLevel;
import com.khanhpham.financetracker.model.enums.BudgetPeriod;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.BudgetsRepository;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.TransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.service.BudgetsService;
import com.khanhpham.financetracker.util.BudgetMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BudgetsServiceImpl implements BudgetsService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal WARNING_THRESHOLD = BigDecimal.valueOf(80);

    private final BudgetsRepository budgetsRepository;
    private final UsersRepository usersRepository;
    private final CategoriesRepository categoriesRepository;
    private final TransactionsRepository transactionsRepository;

    @Override
    public List<BudgetResponse> getActiveBudgets(String username) {
        return getActiveBudgets(username, LocalDate.now());
    }

    @Override
    public List<BudgetAlertResponse> getBudgetAlerts(String username) {
        return getBudgetAlerts(username, LocalDate.now());
    }

    List<BudgetAlertResponse> getBudgetAlerts(String username, LocalDate referenceDate) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        List<Budgets> activeBudgets = budgetsRepository.findActiveBudgetsForDate(user.getId(), referenceDate);

        return activeBudgets.stream()
                .map(budget -> buildBudgetAlertIfTriggered(user.getId(), budget, referenceDate))
                .filter(Objects::nonNull)
                .sorted(Comparator
                        .comparingInt((BudgetAlertResponse alert) -> alert.getAlertLevel() == BudgetAlertLevel.EXCEEDED ? 0 : 1)
                        .thenComparing(BudgetAlertResponse::getSpentPercentage, Comparator.reverseOrder())
                        .thenComparing(BudgetAlertResponse::getBudgetId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private BudgetAlertResponse buildBudgetAlertIfTriggered(Long userId, Budgets budget, LocalDate referenceDate) {
        BigDecimal limit = budget.getLimitAmount();
        if (limit == null || limit.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }

        BudgetSpendingSnapshot snapshot = calculateSpendingSnapshot(userId, budget, referenceDate);
        BigDecimal safeSpent = snapshot.spentAmount() != null ? snapshot.spentAmount() : BigDecimal.ZERO;

        BudgetAlertLevel alertLevel = evaluateAlertLevel(safeSpent, limit);
        if (alertLevel == null) {
            return null;
        }

        return BudgetMapper.toBudgetAlertResponse(
                budget,
                safeSpent,
                alertLevel,
                snapshot.periodStart(),
                snapshot.periodEnd(),
                snapshot.daysRemaining()
        );
    }

    private BudgetAlertLevel evaluateAlertLevel(BigDecimal spent, BigDecimal limit) {
        if (spent.compareTo(limit) > 0) {
            return BudgetAlertLevel.EXCEEDED;
        }
        if (spent.multiply(HUNDRED).compareTo(limit.multiply(WARNING_THRESHOLD)) >= 0) {
            return BudgetAlertLevel.WARNING;
        }
        return null;
    }

    @Override
    @Transactional
    public BudgetResponse createBudget(String username, CreateBudgetRequest request) {
        return createBudget(username, request, LocalDate.now());
    }

    @Override
    public BudgetProgressResponse getBudgetProgress(String username, Long budgetId) {
        return getBudgetProgress(username, budgetId, LocalDate.now());
    }

    @Override
    @Transactional
    public BudgetResponse updateBudget(String username, Long budgetId, UpdateBudgetRequest request) {
        return updateBudget(username, budgetId, request, LocalDate.now());
    }

    @Override
    @Transactional
    public void deleteBudget(String username, Long budgetId) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        Budgets budget = budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(budgetId, user.getId())
                .orElseThrow(() -> new BudgetNotFoundException("Budget not found with id: " + budgetId));

        budget.setDeletedAt(LocalDateTime.now());
        budget.setIsActive(false);
        budgetsRepository.save(budget);
        log.info("Soft deleted budget id={} for user={}", budget.getId(), username);
    }

    BudgetResponse updateBudget(String username, Long budgetId, UpdateBudgetRequest request, LocalDate referenceDate) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        Budgets budget = budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(budgetId, user.getId())
                .orElseThrow(() -> new BudgetNotFoundException("Budget not found with id: " + budgetId));

        Categories category = resolveExpenseCategory(request.getCategoryId(), user.getId());

        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : budget.getStartDate();
        LocalDate endDate = request.getEndDate() != null ? request.getEndDate() : budget.getEndDate();

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must not be before start date");
        }

        Boolean isActive = request.getIsActive() != null ? request.getIsActive() : budget.getIsActive();
        Long categoryId = category != null ? category.getId() : null;

        if (Boolean.TRUE.equals(isActive)
                && budgetsRepository.existsOverlappingActiveBudgetExcludingId(
                        user.getId(), budget.getId(), categoryId, request.getPeriod(), startDate, endDate)) {
            throw new BudgetAlreadyExistsException(
                    "An active budget already exists for the given category, period, and date range");
        }

        String currencyCode = resolveCurrencyCode(request.getCurrencyCode(), budget.getCurrencyCode());

        budget.setCategory(category);
        budget.setName(request.getName().trim());
        budget.setLimitAmount(request.getLimitAmount());
        budget.setCurrencyCode(currencyCode);
        budget.setPeriod(request.getPeriod());
        budget.setStartDate(startDate);
        budget.setEndDate(endDate);
        budget.setIsActive(isActive);

        Budgets savedBudget = budgetsRepository.save(budget);
        log.info("Updated budget id={} for user={} period={}", savedBudget.getId(), username, savedBudget.getPeriod());

        LocalDate effectiveReferenceDate = clampReferenceDate(referenceDate, savedBudget.getStartDate(), savedBudget.getEndDate());
        return buildBudgetResponse(user.getId(), savedBudget, effectiveReferenceDate);
    }

    BudgetProgressResponse getBudgetProgress(String username, Long budgetId, LocalDate referenceDate) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        Budgets budget = budgetsRepository.findByIdAndUserIdAndDeletedAtIsNull(budgetId, user.getId())
                .orElseThrow(() -> new BudgetNotFoundException("Budget not found with id: " + budgetId));

        LocalDate effectiveReferenceDate = clampReferenceDate(referenceDate, budget.getStartDate(), budget.getEndDate());
        BudgetSpendingSnapshot snapshot = calculateSpendingSnapshot(user.getId(), budget, effectiveReferenceDate);

        return BudgetMapper.toBudgetProgressResponse(
                budget,
                snapshot.spentAmount(),
                snapshot.periodStart(),
                snapshot.periodEnd(),
                snapshot.daysRemaining()
        );
    }

    BudgetResponse createBudget(String username, CreateBudgetRequest request, LocalDate referenceDate) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        Categories category = resolveExpenseCategory(request.getCategoryId(), user.getId());

        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : referenceDate;
        LocalDate endDate = request.getEndDate() != null
                ? request.getEndDate()
                : calculateDefaultEndDate(startDate, request.getPeriod());

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must not be before start date");
        }

        Boolean isActive = request.getIsActive() != null ? request.getIsActive() : Boolean.TRUE;
        Long categoryId = category != null ? category.getId() : null;

        if (Boolean.TRUE.equals(isActive)
                && budgetsRepository.existsOverlappingActiveBudget(
                        user.getId(), categoryId, request.getPeriod(), startDate, endDate)) {
            throw new BudgetAlreadyExistsException(
                    "An active budget already exists for the given category, period, and date range");
        }

        String currencyCode = resolveCurrencyCode(request.getCurrencyCode(), user.getDefaultCurrency());

        Budgets budget = Budgets.builder()
                .user(user)
                .category(category)
                .name(request.getName().trim())
                .limitAmount(request.getLimitAmount())
                .currencyCode(currencyCode)
                .period(request.getPeriod())
                .startDate(startDate)
                .endDate(endDate)
                .isActive(isActive)
                .build();

        Budgets savedBudget = budgetsRepository.save(budget);
        log.info("Created budget id={} for user={} period={}", savedBudget.getId(), username, savedBudget.getPeriod());

        LocalDate effectiveReferenceDate = clampReferenceDate(referenceDate, savedBudget.getStartDate(), savedBudget.getEndDate());
        return buildBudgetResponse(user.getId(), savedBudget, effectiveReferenceDate);
    }

    private Categories resolveExpenseCategory(Long categoryId, Long userId) {
        if (categoryId == null) {
            return null;
        }
        Categories category = categoriesRepository.findByIdAndDeletedAtIsNull(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found with id: " + categoryId));

        boolean isAccessible = Boolean.TRUE.equals(category.getIsDefault())
                || (category.getUser() != null && category.getUser().getId().equals(userId));
        if (!isAccessible) {
            throw new CategoryNotFoundException("Category not found with id: " + categoryId);
        }
        if (category.getType() != CategoryType.EXPENSE) {
            throw new CategoryTypeMismatchException("Budgets can only be created for EXPENSE categories");
        }
        return category;
    }

    private LocalDate calculateDefaultEndDate(LocalDate startDate, BudgetPeriod period) {
        return switch (period) {
            case DAILY -> startDate;
            case WEEKLY -> startDate.plusWeeks(1).minusDays(1);
            case MONTHLY -> startDate.plusMonths(1).minusDays(1);
            case YEARLY -> startDate.plusYears(1).minusDays(1);
        };
    }

    private String resolveCurrencyCode(String requestedCurrency, String userDefaultCurrency) {
        if (requestedCurrency != null && !requestedCurrency.isBlank()) {
            return requestedCurrency.trim().toUpperCase();
        }
        if (userDefaultCurrency != null && userDefaultCurrency.trim().length() == 3) {
            return userDefaultCurrency.trim().toUpperCase();
        }
        return "VND";
    }

    private LocalDate clampReferenceDate(LocalDate referenceDate, LocalDate startDate, LocalDate endDate) {
        if (referenceDate.isBefore(startDate)) {
            return startDate;
        }
        if (referenceDate.isAfter(endDate)) {
            return endDate;
        }
        return referenceDate;
    }

    List<BudgetResponse> getActiveBudgets(String username, LocalDate referenceDate) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        List<Budgets> activeBudgets = budgetsRepository.findActiveBudgetsForDate(user.getId(), referenceDate);

        return activeBudgets.stream()
                .map(budget -> buildBudgetResponse(user.getId(), budget, referenceDate))
                .toList();
    }

    private BudgetResponse buildBudgetResponse(Long userId, Budgets budget, LocalDate referenceDate) {
        BudgetSpendingSnapshot snapshot = calculateSpendingSnapshot(userId, budget, referenceDate);
        return BudgetMapper.toBudgetResponse(
                budget,
                snapshot.spentAmount(),
                snapshot.periodStart(),
                snapshot.periodEnd(),
                snapshot.daysRemaining()
        );
    }

    private BudgetSpendingSnapshot calculateSpendingSnapshot(Long userId, Budgets budget, LocalDate referenceDate) {
        LocalDate[] periodBounds = calculatePeriodBounds(budget.getPeriod(), referenceDate, budget.getStartDate(), budget.getEndDate());
        LocalDate periodStart = periodBounds[0];
        LocalDate periodEnd = periodBounds[1];

        Long categoryId = budget.getCategory() != null ? budget.getCategory().getId() : null;
        BigDecimal spentAmount = transactionsRepository.sumAmountByUserAndOptionalCategoryAndDateBetween(
                userId,
                categoryId,
                CategoryType.EXPENSE,
                periodStart,
                periodEnd
        );

        long daysRemaining = Math.max(0L, ChronoUnit.DAYS.between(referenceDate, periodEnd));
        return new BudgetSpendingSnapshot(spentAmount, periodStart, periodEnd, daysRemaining);
    }

    private record BudgetSpendingSnapshot(
            BigDecimal spentAmount,
            LocalDate periodStart,
            LocalDate periodEnd,
            long daysRemaining) {
    }

    private LocalDate[] calculatePeriodBounds(
            BudgetPeriod period,
            LocalDate referenceDate,
            LocalDate budgetStart,
            LocalDate budgetEnd) {
        LocalDate periodStart;
        LocalDate periodEnd;

        switch (period) {
            case DAILY -> {
                periodStart = referenceDate;
                periodEnd = referenceDate;
            }
            case WEEKLY -> {
                periodStart = referenceDate.with(DayOfWeek.MONDAY);
                periodEnd = referenceDate.with(DayOfWeek.SUNDAY);
            }
            case MONTHLY -> {
                periodStart = referenceDate.withDayOfMonth(1);
                periodEnd = referenceDate.withDayOfMonth(referenceDate.lengthOfMonth());
            }
            case YEARLY -> {
                periodStart = referenceDate.withDayOfYear(1);
                periodEnd = referenceDate.withDayOfYear(referenceDate.lengthOfYear());
            }
            default -> throw new IllegalArgumentException("Unsupported budget period: " + period);
        }

        if (budgetStart != null && periodStart.isBefore(budgetStart)) {
            periodStart = budgetStart;
        }
        if (budgetEnd != null && periodEnd.isAfter(budgetEnd)) {
            periodEnd = budgetEnd;
        }

        return new LocalDate[]{periodStart, periodEnd};
    }
}
