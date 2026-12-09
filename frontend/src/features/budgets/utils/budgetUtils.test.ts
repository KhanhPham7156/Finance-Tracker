import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import Decimal from 'decimal.js';

import type { Budget, BudgetPeriod, Category } from '../../../types/domain.ts';
import {
  budgetFormSchema,
  filterBudgetsByPeriod,
  flattenExpenseCategories,
  formatDaysRemaining,
  getBudgetThresholdState,
  summarizeBudgets,
} from './budgetUtils.ts';

function makeBudget(overrides: Partial<Budget> = {}): Budget {
  return {
    id: 1,
    userId: 10,
    categoryId: 100,
    categoryName: 'Food & Dining',
    name: 'Monthly Dining',
    limitAmount: '5000000',
    spentAmount: '2500000',
    remainingAmount: '2500000',
    spentPercentage: '50',
    currencyCode: 'VND',
    period: 'MONTHLY',
    startDate: '2026-12-01',
    endDate: '2026-12-31',
    currentPeriodStart: '2026-12-01',
    currentPeriodEnd: '2026-12-31',
    daysRemaining: 22,
    isActive: true,
    createdAt: '2026-12-01T00:00:00',
    updatedAt: '2026-12-01T00:00:00',
    ...overrides,
  };
}

describe('budgetFormSchema', () => {
  it('accepts a valid budget form payload including overall category and optional dates', () => {
    const parsed = budgetFormSchema.safeParse({
      name: '  Overall Monthly Spend  ',
      limitAmount: '1500000.50',
      period: 'MONTHLY',
      categoryId: '',
      currencyCode: 'vnd',
      startDate: '2026-12-01',
      endDate: '2026-12-31',
      isActive: true,
    });

    assert.equal(parsed.success, true);
    if (parsed.success) {
      assert.equal(parsed.data.name, 'Overall Monthly Spend');
      assert.equal(parsed.data.limitAmount, '1500000.50');
    }
  });

  it('rejects empty or over-100-char names', () => {
    const emptyName = budgetFormSchema.safeParse({
      name: '   ',
      limitAmount: '100',
      period: 'MONTHLY',
      categoryId: '',
      currencyCode: '',
      startDate: '',
      endDate: '',
      isActive: true,
    });
    assert.equal(emptyName.success, false);

    const longName = budgetFormSchema.safeParse({
      name: 'a'.repeat(101),
      limitAmount: '100',
      period: 'MONTHLY',
      categoryId: '',
      currencyCode: '',
      startDate: '',
      endDate: '',
      isActive: true,
    });
    assert.equal(longName.success, false);
  });

  it('enforces limitAmount >= 0.01 and @Digits(16, 2)', () => {
    const base = {
      name: 'Groceries',
      period: 'MONTHLY' as BudgetPeriod,
      categoryId: '12',
      currencyCode: 'USD',
      startDate: '',
      endDate: '',
      isActive: true,
    };

    assert.equal(
      budgetFormSchema.safeParse({ ...base, limitAmount: '0' }).success,
      false,
    );
    assert.equal(
      budgetFormSchema.safeParse({ ...base, limitAmount: '-10' }).success,
      false,
    );
    assert.equal(
      budgetFormSchema.safeParse({ ...base, limitAmount: '0.001' }).success,
      false,
    );
    assert.equal(
      budgetFormSchema.safeParse({ ...base, limitAmount: '12.345' }).success,
      false,
    );
    assert.equal(
      budgetFormSchema.safeParse({
        ...base,
        limitAmount: '12345678901234567',
      }).success,
      false,
    );
    assert.equal(
      budgetFormSchema.safeParse({
        ...base,
        limitAmount: '1234567890123456.99',
      }).success,
      true,
    );
    assert.equal(
      budgetFormSchema.safeParse({ ...base, limitAmount: '0.01' }).success,
      true,
    );
  });

  it('validates currencyCode is empty or 3 letters', () => {
    const base = {
      name: 'Transport',
      limitAmount: '200',
      period: 'WEEKLY' as BudgetPeriod,
      categoryId: '',
      startDate: '',
      endDate: '',
      isActive: true,
    };

    assert.equal(
      budgetFormSchema.safeParse({ ...base, currencyCode: '' }).success,
      true,
    );
    assert.equal(
      budgetFormSchema.safeParse({ ...base, currencyCode: 'USD' }).success,
      true,
    );
    assert.equal(
      budgetFormSchema.safeParse({ ...base, currencyCode: 'US' }).success,
      false,
    );
    assert.equal(
      budgetFormSchema.safeParse({ ...base, currencyCode: '12A' }).success,
      false,
    );
  });

  it('rejects endDate earlier than startDate when both are provided', () => {
    const result = budgetFormSchema.safeParse({
      name: 'Holiday Budget',
      limitAmount: '500',
      period: 'MONTHLY',
      categoryId: '',
      currencyCode: 'USD',
      startDate: '2026-12-15',
      endDate: '2026-12-10',
      isActive: true,
    });

    assert.equal(result.success, false);
    if (!result.success) {
      assert.ok(
        result.error.issues.some((issue) => issue.path.includes('endDate')),
      );
    }

    const equalDates = budgetFormSchema.safeParse({
      name: 'Single Day Budget',
      limitAmount: '50',
      period: 'DAILY',
      categoryId: '',
      currencyCode: 'USD',
      startDate: '2026-12-15',
      endDate: '2026-12-15',
      isActive: true,
    });
    assert.equal(equalDates.success, true);
  });
});

describe('getBudgetThresholdState', () => {
  it('returns SAFE when spent is below 80%', () => {
    const state = getBudgetThresholdState('79.9', '100');
    assert.equal(state.status, 'SAFE');
    assert.equal(state.isOver, false);
    assert.equal(state.percentage, 79.9);
    assert.equal(state.cappedPercentage, 79.9);
    assert.equal(state.remaining.eq(new Decimal('20.1')), true);
  });

  it('keeps 79.99% as SAFE rather than triggering WARNING via 1-decimal rounding', () => {
    const state = getBudgetThresholdState('79.99', '100');
    assert.equal(state.status, 'SAFE');
    assert.equal(state.isOver, false);
    assert.equal(state.remaining.eq(new Decimal('20.01')), true);
  });

  it('returns WARNING when spent is between 80% and 100% inclusive', () => {
    const at80 = getBudgetThresholdState('800', '1000');
    assert.equal(at80.status, 'WARNING');
    assert.equal(at80.isOver, false);
    assert.equal(at80.percentage, 80);
    assert.equal(at80.remaining.eq(new Decimal('200')), true);

    const at100 = getBudgetThresholdState('1000', '1000');
    assert.equal(at100.status, 'WARNING');
    assert.equal(at100.isOver, false);
    assert.equal(at100.percentage, 100);
    assert.equal(at100.cappedPercentage, 100);
    assert.equal(at100.remaining.eq(new Decimal('0')), true);
  });

  it('returns EXCEEDED when spent is strictly greater than limit', () => {
    const over = getBudgetThresholdState('1250.55', '1000.00');
    assert.equal(over.status, 'EXCEEDED');
    assert.equal(over.isOver, true);
    assert.equal(over.percentage, 125.1);
    assert.equal(over.cappedPercentage, 100);
    assert.equal(over.remaining.eq(new Decimal('-250.55')), true);
  });
});

describe('summarizeBudgets', () => {
  it('groups budget totals strictly by currencyCode without mixing currencies', () => {
    const budgets: Budget[] = [
      makeBudget({
        id: 1,
        currencyCode: 'VND',
        limitAmount: '5000000',
        spentAmount: '2000000',
      }),
      makeBudget({
        id: 2,
        currencyCode: 'VND',
        limitAmount: '3000000',
        spentAmount: '2500000', // 83.3% -> WARNING
      }),
      makeBudget({
        id: 3,
        currencyCode: 'USD',
        limitAmount: '100.00',
        spentAmount: '120.50', // 120.5% -> EXCEEDED
      }),
    ];

    const summary = summarizeBudgets(budgets);
    assert.equal(summary.budgetCount, 3);
    assert.equal(summary.warningCount, 1);
    assert.equal(summary.exceededCount, 1);
    assert.equal(summary.byCurrency.length, 2);

    const vnd = summary.byCurrency.find((c) => c.currencyCode === 'VND');
    assert.ok(vnd);
    assert.equal(vnd.budgetCount, 2);
    assert.equal(vnd.totalLimit.eq(new Decimal('8000000')), true);
    assert.equal(vnd.totalSpent.eq(new Decimal('4500000')), true);
    assert.equal(vnd.totalRemaining.eq(new Decimal('3500000')), true);

    const usd = summary.byCurrency.find((c) => c.currencyCode === 'USD');
    assert.ok(usd);
    assert.equal(usd.budgetCount, 1);
    assert.equal(usd.totalLimit.eq(new Decimal('100.00')), true);
    assert.equal(usd.totalSpent.eq(new Decimal('120.50')), true);
    assert.equal(usd.totalRemaining.eq(new Decimal('-20.50')), true);
  });

  it('returns empty currency summary list for no budgets', () => {
    const summary = summarizeBudgets([]);
    assert.equal(summary.budgetCount, 0);
    assert.equal(summary.warningCount, 0);
    assert.equal(summary.exceededCount, 0);
    assert.deepEqual(summary.byCurrency, []);
  });
});

describe('filterBudgetsByPeriod', () => {
  const budgets = [
    makeBudget({ id: 1, period: 'DAILY' }),
    makeBudget({ id: 2, period: 'MONTHLY' }),
    makeBudget({ id: 3, period: 'YEARLY' }),
  ];

  it('returns all budgets for ALL filter and matches specific period otherwise', () => {
    assert.equal(filterBudgetsByPeriod(budgets, 'ALL').length, 3);
    const monthly = filterBudgetsByPeriod(budgets, 'MONTHLY');
    assert.equal(monthly.length, 1);
    assert.equal(monthly[0]?.id, 2);
    assert.equal(filterBudgetsByPeriod(budgets, 'WEEKLY').length, 0);
  });
});

describe('flattenExpenseCategories & formatDaysRemaining', () => {
  it('flattens only EXPENSE categories with parent prefix', () => {
    const categories: Category[] = [
      {
        id: 1,
        userId: null,
        name: 'Food',
        type: 'EXPENSE',
        icon: null,
        color: null,
        isDefault: true,
        parentId: null,
        createdAt: '',
        updatedAt: '',
        subcategories: [
          {
            id: 2,
            userId: 1,
            name: 'Coffee',
            type: 'EXPENSE',
            icon: null,
            color: null,
            isDefault: false,
            parentId: 1,
            createdAt: '',
            updatedAt: '',
          },
        ],
      },
      {
        id: 3,
        userId: null,
        name: 'Salary',
        type: 'INCOME',
        icon: null,
        color: null,
        isDefault: true,
        parentId: null,
        createdAt: '',
        updatedAt: '',
      },
    ];

    const flat = flattenExpenseCategories(categories);
    assert.deepEqual(
      flat.map((c) => ({ id: c.id, label: c.label })),
      [
        { id: 1, label: 'Food' },
        { id: 2, label: 'Food > Coffee' },
      ],
    );
  });

  it('formats days remaining labels cleanly', () => {
    assert.equal(formatDaysRemaining(0), 'Ends today');
    assert.equal(formatDaysRemaining(-1), 'Ends today');
    assert.equal(formatDaysRemaining(1), '1 day left');
    assert.equal(formatDaysRemaining(14), '14 days left');
  });
});
