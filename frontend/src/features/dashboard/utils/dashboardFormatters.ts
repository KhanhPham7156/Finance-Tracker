import Decimal from 'decimal.js';

import {
  largestRemainderPercentages,
  sumMoney,
  toDecimal,
  type MoneyInput,
} from '../../../lib/money.ts';
import type {
  Account,
  AnalyticsPeriod,
  CategoryBreakdownItem,
} from '../../../types/domain.ts';

const CHART_PALETTE_TOKENS = [
  'var(--color-chart-1)',
  'var(--color-chart-2)',
  'var(--color-chart-3)',
  'var(--color-chart-4)',
  'var(--color-chart-5)',
] as const;

const HEX_COLOR_RE = /^#(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{6})$/;

/**
 * Sum current balances of all active accounts using Decimal precision.
 */
export function computeNetWorth(
  accounts: readonly Pick<Account, 'currentBalance' | 'isActive'>[],
): Decimal {
  const activeBalances = accounts
    .filter((account) => account.isActive)
    .map((account) => account.currentBalance);
  return sumMoney(activeBalances);
}

function formatLocalIsoDate(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

/**
 * Compute inclusive start/end ISO date strings (YYYY-MM-DD) for an analytics period.
 */
export function computePeriodDateRange(
  period: AnalyticsPeriod,
  referenceDate: Date = new Date(),
): { startDate: string; endDate: string } {
  const year = referenceDate.getFullYear();
  const month = referenceDate.getMonth();
  const day = referenceDate.getDate();

  if (period === 'DAILY') {
    const iso = formatLocalIsoDate(new Date(year, month, day));
    return { startDate: iso, endDate: iso };
  }

  if (period === 'WEEKLY') {
    // Monday-based week (ISO 8601)
    const dayOfWeek = referenceDate.getDay();
    const diffToMonday = dayOfWeek === 0 ? -6 : 1 - dayOfWeek;
    const start = new Date(year, month, day + diffToMonday);
    const end = new Date(year, month, day + diffToMonday + 6);
    return {
      startDate: formatLocalIsoDate(start),
      endDate: formatLocalIsoDate(end),
    };
  }

  if (period === 'YEARLY') {
    return {
      startDate: `${year}-01-01`,
      endDate: `${year}-12-31`,
    };
  }

  // MONTHLY (default)
  const start = new Date(year, month, 1);
  const end = new Date(year, month + 1, 0);
  return {
    startDate: formatLocalIsoDate(start),
    endDate: formatLocalIsoDate(end),
  };
}

/**
 * Format a percentage delta with explicit + / - sign and 1 decimal place.
 */
export function formatDeltaPercentage(value: MoneyInput): string {
  const decimal = toDecimal(value).toDecimalPlaces(1, Decimal.ROUND_HALF_UP);
  if (decimal.isZero()) {
    return '0.0%';
  }
  const sign = decimal.isPositive() ? '+' : '-';
  return `${sign}${decimal.abs().toFixed(1)}%`;
}

/**
 * Resolve a valid hex color or cycle through design-system chart palette tokens.
 */
export function getChartColor(
  index: number,
  customColor?: string | null,
): string {
  if (customColor && HEX_COLOR_RE.test(customColor.trim())) {
    return customColor.trim();
  }
  return CHART_PALETTE_TOKENS[index % CHART_PALETTE_TOKENS.length];
}

export interface SpendingMixSegment {
  item: CategoryBreakdownItem;
  sharePercent: number;
  color: string;
}

/**
 * Build 100%-normalized spending mix segments using largest-remainder allocation.
 */
export function buildSpendingMixSegments(
  categories: readonly CategoryBreakdownItem[],
): SpendingMixSegment[] {
  if (categories.length === 0) {
    return [];
  }

  const percentages = largestRemainderPercentages(
    categories.map((category) => category.amount),
    0,
  );

  return categories.map((item, index) => ({
    item,
    sharePercent: percentages[index] ?? 0,
    color: getChartColor(index, item.color),
  }));
}
