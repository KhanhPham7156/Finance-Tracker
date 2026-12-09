import { useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import {
  AlertCircle,
  AlertTriangle,
  CheckCircle2,
  PiggyBank,
  Plus,
  Wallet,
} from 'lucide-react';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { EmptyState } from '@/components/ui/EmptyState';
import { SkeletonCard } from '@/components/ui/Skeleton';
import { extractApiErrorMessage } from '@/features/auth/schemas/authSchemas';
import { categoriesApi } from '@/features/categories/api/categoriesApi';
import { cn } from '@/lib/cn';
import { formatMoney } from '@/lib/money';
import { useAuthStore } from '@/stores/authStore';
import type { Budget } from '@/types/domain';
import { budgetsApi } from '../api/budgetsApi';
import { BudgetAlertsBanner } from '../components/BudgetAlertsBanner';
import { BudgetCard } from '../components/BudgetCard';
import { BudgetModal } from '../components/BudgetModal';
import {
  filterBudgetsByPeriod,
  summarizeBudgets,
  type BudgetPeriodFilter,
} from '../utils/budgetUtils';

const PERIOD_FILTER_OPTIONS: { value: BudgetPeriodFilter; label: string }[] = [
  { value: 'ALL', label: 'All' },
  { value: 'DAILY', label: 'Daily' },
  { value: 'WEEKLY', label: 'Weekly' },
  { value: 'MONTHLY', label: 'Monthly' },
  { value: 'YEARLY', label: 'Yearly' },
];

export function BudgetsPage() {
  const user = useAuthStore((state) => state.user);
  const defaultCurrency = user?.defaultCurrency ?? user?.currency ?? 'VND';

  const [periodFilter, setPeriodFilter] = useState<BudgetPeriodFilter>('ALL');
  const [modalOpen, setModalOpen] = useState(false);
  const [editingBudget, setEditingBudget] = useState<Budget | null>(null);

  const budgetsQuery = useQuery({
    queryKey: ['budgets'],
    queryFn: budgetsApi.getBudgets,
  });

  const alertsQuery = useQuery({
    queryKey: ['budgets', 'alerts'],
    queryFn: budgetsApi.getBudgetAlerts,
  });

  const categoriesQuery = useQuery({
    queryKey: ['categories', 'EXPENSE', true],
    queryFn: () => categoriesApi.getCategories({ type: 'EXPENSE', tree: true }),
  });

  const budgets = useMemo(() => budgetsQuery.data ?? [], [budgetsQuery.data]);
  const alerts = useMemo(() => alertsQuery.data ?? [], [alertsQuery.data]);
  const categories = useMemo(
    () => categoriesQuery.data ?? [],
    [categoriesQuery.data],
  );

  const summary = useMemo(() => summarizeBudgets(budgets), [budgets]);
  const filteredBudgets = useMemo(
    () => filterBudgetsByPeriod(budgets, periodFilter),
    [budgets, periodFilter],
  );

  const exceededAlertCount = alerts.filter(
    (alert) => alert.alertLevel === 'EXCEEDED',
  ).length;
  const warningAlertCount = alerts.length - exceededAlertCount;

  const openCreateModal = () => {
    setEditingBudget(null);
    setModalOpen(true);
  };

  const openEditModal = (budget: Budget) => {
    setEditingBudget(budget);
    setModalOpen(true);
  };

  return (
    <div className="min-w-0 space-y-6">
      {/* Page Header */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-foreground">
            Budgets
          </h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Track spending limits and threshold alerts across categories.
          </p>
        </div>

        <Button
          variant="primary"
          size="md"
          leftIcon={<Plus className="size-4" />}
          onClick={openCreateModal}
          className="w-full sm:w-auto"
        >
          Create Budget
        </Button>
      </div>

      {/* Period Filter */}
      <div
        role="group"
        aria-label="Filter budgets by period"
        className="inline-flex w-fit flex-wrap items-center gap-1 rounded-md border border-border bg-card p-1"
      >
        {PERIOD_FILTER_OPTIONS.map((option) => {
          const isActive = periodFilter === option.value;
          return (
            <button
              key={option.value}
              type="button"
              aria-pressed={isActive}
              onClick={() => setPeriodFilter(option.value)}
              className={cn(
                'min-h-11 sm:min-h-9 rounded-sm px-3 text-xs font-semibold transition-colors cursor-pointer focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring',
                isActive
                  ? 'bg-accent text-on-accent shadow-xs'
                  : 'text-muted-foreground hover:text-foreground',
              )}
            >
              {option.label}
            </button>
          );
        })}
      </div>

      {/* Summary KPIs (Grouped by Currency + Active Alerts) */}
      {budgetsQuery.isLoading ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
        </div>
      ) : !budgetsQuery.isError ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {summary.byCurrency.map((group) => {
            const isOver = group.totalRemaining.isNegative();
            return (
              <Card key={group.currencyCode} className="space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2 text-xs font-medium uppercase tracking-wide text-muted-foreground">
                    <Wallet className="size-4" aria-hidden="true" />
                    <span>{group.currencyCode} Budgets</span>
                  </div>
                  <Badge variant="muted">
                    <span className="mono-num">{group.budgetCount}</span> active
                  </Badge>
                </div>

                <div>
                  <p className="text-xs text-muted-foreground">
                    Spent / Total Limit
                  </p>
                  <p className="mono-num mt-0.5 text-lg font-bold text-card-foreground">
                    {formatMoney(group.totalSpent, group.currencyCode)}{' '}
                    <span className="text-sm font-normal text-muted-foreground">
                      / {formatMoney(group.totalLimit, group.currencyCode)}
                    </span>
                  </p>
                </div>

                <p
                  className={cn(
                    'mono-num text-sm font-semibold',
                    isOver ? 'text-expense' : 'text-income',
                  )}
                >
                  {isOver
                    ? `${formatMoney(group.totalRemaining.abs(), group.currencyCode)} over total limit`
                    : `${formatMoney(group.totalRemaining, group.currencyCode)} left overall`}
                </p>
              </Card>
            );
          })}

          <Card className="space-y-2.5">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-medium uppercase tracking-wide text-muted-foreground">
                Active Alerts
              </span>
              {alerts.length === 0 ? (
                <Badge
                  variant="income"
                  icon={<CheckCircle2 className="size-3.5" />}
                >
                  All on track
                </Badge>
              ) : exceededAlertCount > 0 ? (
                <Badge
                  variant="expense"
                  icon={<AlertCircle className="size-3.5" />}
                >
                  Attention needed
                </Badge>
              ) : (
                <Badge
                  variant="warning"
                  icon={<AlertTriangle className="size-3.5" />}
                >
                  Near limit
                </Badge>
              )}
            </div>

            <p className="mono-num text-2xl font-bold text-card-foreground">
              {alerts.length}
            </p>

            <p className="text-xs text-muted-foreground">
              {alerts.length === 0 ? (
                'No budgets at or above 80% threshold.'
              ) : (
                <>
                  <span className="mono-num">{exceededAlertCount}</span>{' '}
                  exceeded ·{' '}
                  <span className="mono-num">{warningAlertCount}</span> warning
                </>
              )}
            </p>
          </Card>
        </div>
      ) : null}

      {/* Active Alerts Banner */}
      {!alertsQuery.isLoading && !alertsQuery.isError && alerts.length > 0 && (
        <BudgetAlertsBanner alerts={alerts} />
      )}

      {/* Budgets Grid / Loading / Error / Empty */}
      {budgetsQuery.isLoading ? (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
        </div>
      ) : budgetsQuery.isError ? (
        <EmptyState
          variant="error"
          title="Unable to load budgets"
          description={extractApiErrorMessage(
            budgetsQuery.error,
            'Your budgets could not be fetched right now. Please try again.',
          )}
          action={
            <Button
              variant="secondary"
              size="sm"
              onClick={() => {
                void budgetsQuery.refetch();
                void alertsQuery.refetch();
              }}
            >
              Retry
            </Button>
          }
        />
      ) : budgets.length === 0 ? (
        <EmptyState
          icon={<PiggyBank className="size-6" />}
          title="No active budgets yet"
          description="Create a daily, weekly, monthly, or yearly spending limit to monitor categories and receive threshold alerts."
          action={
            <Button
              variant="primary"
              size="md"
              leftIcon={<Plus className="size-4" />}
              onClick={openCreateModal}
            >
              Create Budget
            </Button>
          }
        />
      ) : filteredBudgets.length === 0 ? (
        <EmptyState
          icon={<PiggyBank className="size-6" />}
          title={`No ${periodFilter.toLowerCase()} budgets`}
          description="Try switching to another period filter or create a new budget for this period."
          action={
            <Button
              variant="secondary"
              size="sm"
              onClick={() => setPeriodFilter('ALL')}
            >
              Show All Periods
            </Button>
          }
          secondaryAction={
            <Button
              variant="primary"
              size="sm"
              leftIcon={<Plus className="size-4" />}
              onClick={openCreateModal}
            >
              Create Budget
            </Button>
          }
        />
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
          {filteredBudgets.map((budget) => (
            <BudgetCard
              key={budget.id}
              budget={budget}
              onEdit={openEditModal}
            />
          ))}
        </div>
      )}

      <BudgetModal
        open={modalOpen}
        budget={editingBudget}
        categories={categories}
        defaultCurrency={defaultCurrency}
        onClose={() => {
          setModalOpen(false);
          setEditingBudget(null);
        }}
      />
    </div>
  );
}
