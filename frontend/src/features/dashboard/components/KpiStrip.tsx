import {
  ArrowDownRight,
  ArrowUpRight,
  Minus,
  TrendingDown,
  TrendingUp,
  Wallet,
} from 'lucide-react';
import { Badge, type BadgeVariant } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { EmptyState } from '@/components/ui/EmptyState';
import { SkeletonCard } from '@/components/ui/Skeleton';
import { formatMoney, formatSignedMoney, toDecimal } from '@/lib/money';
import type {
  Account,
  AnalyticsPeriod,
  AnalyticsSummary,
  PeriodComparison,
} from '@/types/domain';
import {
  computeNetWorth,
  formatDeltaPercentage,
} from '../utils/dashboardFormatters';

export interface KpiStripProps {
  accounts: Account[];
  summary?: AnalyticsSummary;
  comparison?: PeriodComparison;
  period: AnalyticsPeriod;
  currency: string;
  isLoading: boolean;
  isError: boolean;
  onRetry?: () => void;
}

const PERIOD_LABELS: Record<AnalyticsPeriod, string> = {
  DAILY: 'Today',
  WEEKLY: 'This Week',
  MONTHLY: 'This Month',
  YEARLY: 'This Year',
};

const PREVIOUS_PERIOD_LABELS: Record<AnalyticsPeriod, string> = {
  DAILY: 'yesterday',
  WEEKLY: 'last week',
  MONTHLY: 'last month',
  YEARLY: 'last year',
};

function getDeltaMeta(
  percentageChange: string | number | undefined,
  invertPolarity = false,
): {
  label: string;
  variant: BadgeVariant;
  isPositive: boolean;
  isNegative: boolean;
} {
  if (percentageChange === undefined) {
    return {
      label: '0.0%',
      variant: 'muted',
      isPositive: false,
      isNegative: false,
    };
  }

  const dec = toDecimal(percentageChange);
  const label = formatDeltaPercentage(dec);

  if (dec.isZero()) {
    return {
      label,
      variant: 'muted',
      isPositive: false,
      isNegative: false,
    };
  }

  const isPositive = dec.isPositive();
  const isNegative = dec.isNegative();

  // For expenses, an increase is unfavorable (expense badge) and a decrease is favorable (income badge).
  const variant: BadgeVariant = invertPolarity
    ? isPositive
      ? 'expense'
      : 'income'
    : isPositive
      ? 'income'
      : 'expense';

  return { label, variant, isPositive, isNegative };
}

export function KpiStrip({
  accounts,
  summary,
  comparison,
  period,
  currency,
  isLoading,
  isError,
  onRetry,
}: KpiStripProps) {
  if (isLoading) {
    return (
      <section
        aria-label="Key financial metrics"
        className="grid grid-cols-1 gap-4 md:grid-cols-[1.35fr_1fr_1fr]"
      >
        <SkeletonCard />
        <SkeletonCard />
        <SkeletonCard />
      </section>
    );
  }

  if (isError) {
    return (
      <EmptyState
        variant="error"
        title="Unable to load summary metrics"
        description="We couldn't fetch your latest balances and period totals."
        action={
          onRetry ? (
            <Button variant="secondary" size="sm" onClick={onRetry}>
              Retry
            </Button>
          ) : undefined
        }
      />
    );
  }

  const netWorth = computeNetWorth(accounts);
  const activeAccountCount = accounts.filter((a) => a.isActive).length;
  const netCashFlow = toDecimal(summary?.netCashFlow ?? 0);
  const totalIncome = toDecimal(summary?.totalIncome ?? 0);
  const totalExpense = toDecimal(summary?.totalExpense ?? 0);
  const savingsRate = toDecimal(summary?.savingsRate ?? 0);

  const incomeDelta = getDeltaMeta(comparison?.income.percentageChange, false);
  const expenseDelta = getDeltaMeta(comparison?.expense.percentageChange, true);

  const periodLabel = PERIOD_LABELS[period];
  const prevLabel = PREVIOUS_PERIOD_LABELS[period];

  return (
    <section
      aria-label="Key financial metrics"
      className="grid grid-cols-1 gap-4 md:grid-cols-[1.35fr_1fr_1fr]"
    >
      {/* Net Worth Primacy Card */}
      <Card className="flex flex-col justify-between gap-4 border-border">
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="text-xs font-semibold tracking-wider text-muted-foreground uppercase">
              Total Net Worth
            </p>
            <p className="mono-num mt-1.5 text-[26px] font-bold tracking-tight text-foreground">
              {formatMoney(netWorth, currency)}
            </p>
          </div>
          <span
            className="inline-flex size-10 shrink-0 items-center justify-center rounded-md bg-transfer-subtle text-transfer"
            aria-hidden="true"
          >
            <Wallet className="size-5" />
          </span>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border pt-3 text-xs">
          <div className="flex items-center gap-1.5 text-muted-foreground">
            <span>{periodLabel} Net Cashflow:</span>
            <span
              className={`mono-num font-semibold ${
                netCashFlow.isPositive()
                  ? 'text-income'
                  : netCashFlow.isNegative()
                    ? 'text-expense'
                    : 'text-foreground'
              }`}
            >
              {formatSignedMoney(netCashFlow, currency)}
            </span>
          </div>
          <span className="text-muted-foreground">
            {activeAccountCount} active {activeAccountCount === 1 ? 'account' : 'accounts'}
          </span>
        </div>
      </Card>

      {/* Period Income Card */}
      <Card className="flex flex-col justify-between gap-4">
        <div className="flex items-start justify-between gap-2">
          <div>
            <p className="text-xs font-semibold tracking-wider text-muted-foreground uppercase">
              {periodLabel} Income
            </p>
            <p className="mono-num mt-1.5 text-2xl font-bold tracking-tight text-income">
              {totalIncome.isZero()
                ? formatMoney(0, currency)
                : formatSignedMoney(totalIncome, currency)}
            </p>
          </div>
          <span
            className="inline-flex size-9 shrink-0 items-center justify-center rounded-md bg-income-subtle text-income"
            aria-hidden="true"
          >
            <ArrowUpRight className="size-4" />
          </span>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border pt-3">
          {totalIncome.isZero() ? (
            <Badge variant="muted" icon={<Minus className="size-3.5" />}>
              No income recorded
            </Badge>
          ) : (
            <Badge
              variant={incomeDelta.variant}
              icon={
                incomeDelta.isPositive ? (
                  <TrendingUp className="size-3.5" />
                ) : incomeDelta.isNegative ? (
                  <TrendingDown className="size-3.5" />
                ) : (
                  <Minus className="size-3.5" />
                )
              }
            >
              {incomeDelta.label} vs {prevLabel}
            </Badge>
          )}
        </div>
      </Card>

      {/* Period Expenses Card */}
      <Card className="flex flex-col justify-between gap-4">
        <div className="flex items-start justify-between gap-2">
          <div>
            <p className="text-xs font-semibold tracking-wider text-muted-foreground uppercase">
              {periodLabel} Expenses
            </p>
            <p className="mono-num mt-1.5 text-2xl font-bold tracking-tight text-expense">
              {totalExpense.isZero()
                ? formatMoney(0, currency)
                : formatSignedMoney(totalExpense.negated(), currency)}
            </p>
          </div>
          <span
            className="inline-flex size-9 shrink-0 items-center justify-center rounded-md bg-expense-subtle text-expense"
            aria-hidden="true"
          >
            <ArrowDownRight className="size-4" />
          </span>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border pt-3">
          <Badge
            variant={expenseDelta.variant}
            icon={
              expenseDelta.isPositive ? (
                <TrendingUp className="size-3.5" />
              ) : expenseDelta.isNegative ? (
                <TrendingDown className="size-3.5" />
              ) : (
                <Minus className="size-3.5" />
              )
            }
          >
            {expenseDelta.label} vs {prevLabel}
          </Badge>
          <span className="mono-num text-xs text-muted-foreground">
            {savingsRate.isNegative()
              ? `Deficit ${savingsRate.abs().toFixed(1)}%`
              : `Saved ${savingsRate.toFixed(1)}%`}
          </span>
        </div>
      </Card>
    </section>
  );
}
