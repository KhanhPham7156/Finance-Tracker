package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.response.BudgetResponse;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Budgets;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.BudgetPeriod;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.BudgetsRepository;
import com.khanhpham.financetracker.repository.TransactionsRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.service.BudgetsService;
import com.khanhpham.financetracker.util.BudgetMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BudgetsServiceImpl implements BudgetsService {

    private final BudgetsRepository budgetsRepository;
    private final UsersRepository usersRepository;
    private final TransactionsRepository transactionsRepository;

    @Override
    public List<BudgetResponse> getActiveBudgets(String username) {
        return getActiveBudgets(username, LocalDate.now());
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

        return BudgetMapper.toBudgetResponse(budget, spentAmount, periodStart, periodEnd, daysRemaining);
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
