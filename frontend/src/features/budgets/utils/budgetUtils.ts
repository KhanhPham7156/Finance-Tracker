import Decimal from 'decimal.js';
import { z } from 'zod';

import {
  budgetPercentage,
  subtractMoney,
  sumMoney,
  toDecimal,
  type MoneyInput,
} from '../../../lib/money.ts';
import type {
  Budget,
  BudgetPeriod,
  Category,
} from '../../../types/domain.ts';

export type BudgetThresholdStatus = 'SAFE' | 'WARNING' | 'EXCEEDED';

export interface BudgetThresholdState {
  percentage: number;
  cappedPercentage: number;
  status: BudgetThresholdStatus;
  remaining: Decimal;
  isOver: boolean;
}

export interface CurrencyBudgetSummary {
  currencyCode: string;
  budgetCount: number;
  totalLimit: Decimal;
  totalSpent: Decimal;
  totalRemaining: Decimal;
}

export interface BudgetsSummary {
  byCurrency: CurrencyBudgetSummary[];
  budgetCount: number;
  warningCount: number;
  exceededCount: number;
}

export type BudgetPeriodFilter = 'ALL' | BudgetPeriod;

export interface FlatExpenseCategoryOption {
  id: number;
  name: string;
  label: string;
  parentId: number | null;
}

const DIGITS_16_2_REGEX = /^\d{1,16}(\.\d{1,2})?$/;

export const budgetFormSchema = z
  .object({
    name: z
      .string()
      .trim()
      .min(1, 'Budget name is required')
      .max(100, 'Budget name must not exceed 100 characters'),
    limitAmount: z
      .string()
      .trim()
      .min(1, 'Limit amount is required')
      .refine((val) => DIGITS_16_2_REGEX.test(val), {
        message: 'Limit must have up to 16 integer digits and 2 decimal places',
      })
      .refine((val) => {
        try {
          const parsed = new Decimal(val);
          return parsed.isFinite() && parsed.gte('0.01');
        } catch {
          return false;
        }
      }, 'Limit amount must be at least 0.01'),
    period: z.enum(['DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY']),
    categoryId: z.string(),
    currencyCode: z
      .string()
      .trim()
      .refine(
        (val) => val === '' || /^[A-Za-z]{3}$/.test(val),
        'Currency code must be a 3-letter ISO code',
      ),
    startDate: z.string(),
    endDate: z.string(),
    isActive: z.boolean(),
  })
  .refine(
    (data) => {
      if (data.startDate && data.endDate) {
        return data.endDate >= data.startDate;
      }
      return true;
    },
    {
      path: ['endDate'],
      message: 'End date must be on or after start date',
    },
  );

export type BudgetFormValues = z.infer<typeof budgetFormSchema>;

export function getBudgetThresholdState(
  spent: MoneyInput,
  limit: MoneyInput,
): BudgetThresholdState {
  const spentDecimal = toDecimal(spent);
  const limitDecimal = toDecimal(limit);
  const percentage = budgetPercentage(spentDecimal, limitDecimal);
  const cappedPercentage = Math.min(100, Math.max(0, percentage));
  const isOver = spentDecimal.gt(limitDecimal);
  const isWarning =
    !isOver &&
    limitDecimal.gt(0) &&
    spentDecimal.times(100).gte(limitDecimal.times(80));
  const remaining = subtractMoney(limitDecimal, spentDecimal);

  let status: BudgetThresholdStatus = 'SAFE';
  if (isOver) {
    status = 'EXCEEDED';
  } else if (isWarning) {
    status = 'WARNING';
  }

  return {
    percentage,
    cappedPercentage,
    status,
    remaining,
    isOver,
  };
}

export function summarizeBudgets(budgets: readonly Budget[]): BudgetsSummary {
  const groups = new Map<string, Budget[]>();
  let warningCount = 0;
  let exceededCount = 0;

  for (const budget of budgets) {
    const currency = (budget.currencyCode || 'VND').toUpperCase();
    const list = groups.get(currency);
    if (list) {
      list.push(budget);
    } else {
      groups.set(currency, [budget]);
    }

    const state = getBudgetThresholdState(
      budget.spentAmount,
      budget.limitAmount,
    );
    if (state.status === 'EXCEEDED') {
      exceededCount += 1;
    } else if (state.status === 'WARNING') {
      warningCount += 1;
    }
  }

  const byCurrency: CurrencyBudgetSummary[] = Array.from(groups.entries()).map(
    ([currencyCode, group]) => {
      const totalLimit = sumMoney(group.map((item) => item.limitAmount));
      const totalSpent = sumMoney(group.map((item) => item.spentAmount));
      const totalRemaining = subtractMoney(totalLimit, totalSpent);

      return {
        currencyCode,
        budgetCount: group.length,
        totalLimit,
        totalSpent,
        totalRemaining,
      };
    },
  );

  return {
    byCurrency,
    budgetCount: budgets.length,
    warningCount,
    exceededCount,
  };
}

export function filterBudgetsByPeriod(
  budgets: readonly Budget[],
  periodFilter: BudgetPeriodFilter,
): Budget[] {
  if (periodFilter === 'ALL') {
    return [...budgets];
  }
  return budgets.filter((budget) => budget.period === periodFilter);
}

export function flattenExpenseCategories(
  categories: readonly Pick<
    Category,
    'id' | 'name' | 'type' | 'parentId' | 'subcategories'
  >[],
): FlatExpenseCategoryOption[] {
  const options: FlatExpenseCategoryOption[] = [];
  const seen = new Set<number>();

  const appendNode = (
    node: Pick<
      Category,
      'id' | 'name' | 'type' | 'parentId' | 'subcategories'
    >,
    parentLabel?: string,
  ) => {
    if (seen.has(node.id)) return;
    seen.add(node.id);

    const label = parentLabel ? `${parentLabel} > ${node.name}` : node.name;
    if (node.type === 'EXPENSE') {
      options.push({
        id: node.id,
        name: node.name,
        label,
        parentId: node.parentId,
      });
    }

    if (node.subcategories && node.subcategories.length > 0) {
      for (const child of node.subcategories) {
        appendNode(child, label);
      }
    }
  };

  for (const category of categories) {
    appendNode(category);
  }

  return options;
}

export function formatDaysRemaining(daysRemaining: number): string {
  if (daysRemaining <= 0) {
    return 'Ends today';
  }
  if (daysRemaining === 1) {
    return '1 day left';
  }
  return `${daysRemaining} days left`;
}
