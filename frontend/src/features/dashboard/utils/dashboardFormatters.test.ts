import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import type { Account, CategoryBreakdownItem } from '../../../types/domain.ts';
import {
  buildSpendingMixSegments,
  computeNetWorth,
  computePeriodDateRange,
  formatDeltaPercentage,
  getChartColor,
} from './dashboardFormatters.ts';

describe('dashboardFormatters', () => {
  it('computes net worth across active accounts only using Decimal precision', () => {
    const accounts: Pick<Account, 'currentBalance' | 'isActive'>[] = [
      { currentBalance: '1250.45', isActive: true },
      { currentBalance: '749.55', isActive: true },
      { currentBalance: '-100.25', isActive: true },
      { currentBalance: '9999.00', isActive: false },
    ];

    assert.equal(computeNetWorth(accounts).toString(), '1899.75');
    assert.equal(computeNetWorth([]).toString(), '0');
  });

  it('computes ISO date ranges for DAILY, WEEKLY, MONTHLY, and YEARLY periods', () => {
    const ref = new Date(2026, 11, 9); // 2026-12-09 (Wednesday)

    assert.deepEqual(computePeriodDateRange('DAILY', ref), {
      startDate: '2026-12-09',
      endDate: '2026-12-09',
    });

    assert.deepEqual(computePeriodDateRange('WEEKLY', ref), {
      startDate: '2026-12-07', // Monday
      endDate: '2026-12-13',   // Sunday
    });

    assert.deepEqual(computePeriodDateRange('MONTHLY', ref), {
      startDate: '2026-12-01',
      endDate: '2026-12-31',
    });

    assert.deepEqual(computePeriodDateRange('YEARLY', ref), {
      startDate: '2026-01-01',
      endDate: '2026-12-31',
    });
  });

  it('formats period-over-period delta percentages with explicit signs', () => {
    assert.equal(formatDeltaPercentage('12.34'), '+12.3%');
    assert.equal(formatDeltaPercentage('-4.56'), '-4.6%');
    assert.equal(formatDeltaPercentage('0'), '0.0%');
  });

  it('resolves chart colors from custom valid hex or palette tokens', () => {
    assert.equal(getChartColor(0, '#FF5733'), '#FF5733');
    assert.equal(getChartColor(0, null), 'var(--color-chart-1)');
    assert.equal(getChartColor(4, 'not-a-color'), 'var(--color-chart-5)');
    assert.equal(getChartColor(5, undefined), 'var(--color-chart-1)');
  });

  it('builds spending mix segments with largest-remainder percentages summing to 100', () => {
    const items: CategoryBreakdownItem[] = [
      {
        categoryId: 1,
        categoryName: 'Housing',
        icon: null,
        color: '#1D4ED8',
        amount: '100',
        percentage: '33.33',
        transactionCount: 1,
      },
      {
        categoryId: 2,
        categoryName: 'Food',
        icon: null,
        color: null,
        amount: '100',
        percentage: '33.33',
        transactionCount: 4,
      },
      {
        categoryId: 3,
        categoryName: 'Transport',
        icon: null,
        color: null,
        amount: '100',
        percentage: '33.33',
        transactionCount: 2,
      },
    ];

    const segments = buildSpendingMixSegments(items);
    assert.equal(segments.length, 3);
    const totalPct = segments.reduce((sum, seg) => sum + seg.sharePercent, 0);
    assert.equal(totalPct, 100);
    assert.equal(segments[0].color, '#1D4ED8');
    assert.equal(segments[1].color, 'var(--color-chart-2)');
    assert.deepEqual(buildSpendingMixSegments([]), []);
  });
});
