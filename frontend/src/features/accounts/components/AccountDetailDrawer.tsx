import { useEffect, useId, useRef } from 'react';
import { createPortal } from 'react-dom';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import {
  ArrowDownRight,
  ArrowUpRight,
  Banknote,
  ChevronRight,
  CreditCard,
  Landmark,
  Pencil,
  Smartphone,
  X,
} from 'lucide-react';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { EmptyState } from '@/components/ui/EmptyState';
import { Skeleton, SkeletonText } from '@/components/ui/Skeleton';
import { transactionsApi } from '@/features/transactions/api/transactionsApi';
import { formatMoney, formatSignedMoney, toDecimal } from '@/lib/money';
import type { Account, AccountType } from '@/types/domain';
import { accountsApi } from '../api/accountsApi';
import { ACCOUNT_TYPE_LABELS } from '../utils/accountUtils';

export interface AccountDetailDrawerProps {
  open: boolean;
  accountId: number | null;
  initialAccount?: Account | null;
  onClose: () => void;
  onEdit: (account: Account) => void;
}

const FOCUSABLE_SELECTOR = [
  'a[href]',
  'button:not([disabled])',
  'input:not([disabled]):not([type="hidden"])',
  'select:not([disabled])',
  'textarea:not([disabled])',
  '[tabindex]:not([tabindex="-1"])',
].join(', ');

function isElementVisible(el: HTMLElement): boolean {
  return el.isConnected && el.getClientRects().length > 0;
}

function AccountTypeIcon({ type }: { type: AccountType }) {
  switch (type) {
    case 'CASH':
      return <Banknote className="size-4" />;
    case 'BANK':
      return <Landmark className="size-4" />;
    case 'E_WALLET':
      return <Smartphone className="size-4" />;
    case 'CREDIT_CARD':
      return <CreditCard className="size-4" />;
  }
}

function formatDateTime(value: string): string {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat('en-US', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(date);
}

function formatTxDate(value: string): string {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value.slice(0, 10);
  }
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  }).format(date);
}

export function AccountDetailDrawer({
  open,
  accountId,
  initialAccount,
  onClose,
  onEdit,
}: AccountDetailDrawerProps) {
  const titleId = useId();
  const descriptionId = useId();
  const panelRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLElement | null>(null);

  const accountQuery = useQuery({
    queryKey: ['accounts', accountId],
    queryFn: () => accountsApi.getAccountById(accountId as number),
    enabled: open && accountId !== null,
    initialData:
      initialAccount && initialAccount.id === accountId
        ? initialAccount
        : undefined,
  });

  const transactionsQuery = useQuery({
    queryKey: ['transactions', 'account-preview', accountId],
    queryFn: () =>
      transactionsApi.getTransactions({
        accountId: accountId as number,
        page: 0,
        size: 5,
        sortBy: 'transactionDate',
        sortDir: 'desc',
      }),
    enabled: open && accountId !== null,
  });

  useEffect(() => {
    if (!open) return;

    const active = document.activeElement;
    triggerRef.current = active instanceof HTMLElement ? active : null;
    const panelEl = panelRef.current;

    const root = document.getElementById('root');
    if (root) {
      root.setAttribute('inert', '');
    }
    document.body.style.overflow = 'hidden';

    const frame = requestAnimationFrame(() => {
      const panel = panelRef.current;
      if (!panel) return;
      const focusables = panel.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR);
      if (focusables[0]) {
        focusables[0].focus();
      } else {
        panel.focus();
      }
    });

    return () => {
      cancelAnimationFrame(frame);
      const hasOtherOpenDialogs = Array.from(
        document.querySelectorAll('[role="dialog"]'),
      ).some((el) => el !== panelEl);

      if (!hasOtherOpenDialogs) {
        if (root) {
          root.removeAttribute('inert');
        }
        document.body.style.overflow = '';
        const trigger = triggerRef.current;
        if (trigger && isElementVisible(trigger)) {
          trigger.focus();
        }
      }
      triggerRef.current = null;
    };
  }, [open]);

  useEffect(() => {
    if (!open) return;

    const handleKeyDown = (event: KeyboardEvent) => {
      const dialogs = document.querySelectorAll('[role="dialog"]');
      if (dialogs.length > 0 && dialogs[dialogs.length - 1] !== panelRef.current) {
        return;
      }

      if (event.key === 'Escape') {
        event.preventDefault();
        event.stopPropagation();
        onClose();
        return;
      }

      if (event.key !== 'Tab') return;
      const panel = panelRef.current;
      if (!panel) return;

      const focusables = Array.from(
        panel.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR),
      ).filter((el) => isElementVisible(el));

      if (focusables.length === 0) {
        event.preventDefault();
        panel.focus();
        return;
      }

      const first = focusables[0];
      const last = focusables[focusables.length - 1];
      const activeElement = document.activeElement;

      if (event.shiftKey) {
        if (activeElement === first || !panel.contains(activeElement)) {
          event.preventDefault();
          last.focus();
        }
      } else if (activeElement === last || !panel.contains(activeElement)) {
        event.preventDefault();
        first.focus();
      }
    };

    document.addEventListener('keydown', handleKeyDown, true);
    return () => {
      document.removeEventListener('keydown', handleKeyDown, true);
    };
  }, [open, onClose]);

  if (!open || accountId === null || typeof document === 'undefined') {
    return null;
  }

  const account = accountQuery.data;
  const currency = account?.currencyCode || 'VND';
  const currentBalance = account ? toDecimal(account.currentBalance) : null;
  const recentTransactions = transactionsQuery.data?.content ?? [];

  return createPortal(
    <div
      className="fixed inset-0 z-40 flex justify-end bg-[#020617]/60 backdrop-blur-[4px]"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <div
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        aria-describedby={descriptionId}
        tabIndex={-1}
        className="relative flex h-full w-full max-w-lg flex-col border-l border-border bg-card text-card-foreground shadow-xl outline-none"
      >
        <div className="flex items-start justify-between gap-3 border-b border-border px-6 py-4">
          <div className="min-w-0 space-y-1">
            <h2
              id={titleId}
              className="truncate text-lg font-semibold text-card-foreground"
            >
              {account?.name ?? 'Account Details'}
            </h2>
            <p id={descriptionId} className="text-xs text-muted-foreground">
              Balances, metadata, and latest transactions for this account.
            </p>
          </div>
          <div className="flex shrink-0 items-center gap-1.5">
            {account && (
              <Button
                variant="secondary"
                size="sm"
                leftIcon={<Pencil className="size-3.5" />}
                onClick={() => onEdit(account)}
              >
                Edit
              </Button>
            )}
            <Button
              variant="ghost"
              size="icon"
              aria-label="Close account details"
              onClick={onClose}
            >
              <X className="size-4" />
            </Button>
          </div>
        </div>

        <div className="flex-1 overflow-y-auto px-6 py-5 space-y-6">
          {accountQuery.isPending && !account ? (
            <div className="space-y-4">
              <Skeleton className="h-24 w-full" />
              <SkeletonText lines={4} />
            </div>
          ) : accountQuery.isError ? (
            <EmptyState
              variant="error"
              title="Could not load account details"
              description="The account information is temporarily unavailable."
              action={
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={() => accountQuery.refetch()}
                >
                  Retry
                </Button>
              }
            />
          ) : account ? (
            <>
              <div className="rounded-lg border border-border bg-muted/25 p-4 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    {account.color && (
                      <span
                        className="inline-block size-3 rounded-full border border-border"
                        style={{ backgroundColor: account.color }}
                        aria-hidden="true"
                      />
                    )}
                    <Badge
                      variant="muted"
                      icon={<AccountTypeIcon type={account.type} />}
                    >
                      {ACCOUNT_TYPE_LABELS[account.type]}
                    </Badge>
                    <Badge variant="transfer">{currency}</Badge>
                  </div>
                  <Badge variant={account.isActive ? 'income' : 'warning'}>
                    {account.isActive ? 'Active' : 'Inactive'}
                  </Badge>
                </div>

                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 pt-1">
                  <div>
                    <p className="text-xs font-medium text-muted-foreground">
                      Current Balance
                    </p>
                    <p
                      className={`mono-num mt-0.5 text-xl font-bold ${
                        currentBalance?.isNegative()
                          ? 'text-expense'
                          : 'text-foreground'
                      }`}
                    >
                      {formatMoney(account.currentBalance, currency)}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs font-medium text-muted-foreground">
                      Initial Balance
                    </p>
                    <p className="mono-num mt-0.5 text-base font-semibold text-foreground">
                      {formatMoney(account.initialBalance, currency)}
                    </p>
                  </div>
                </div>

                <dl className="grid grid-cols-1 gap-2 border-t border-border pt-3 text-xs sm:grid-cols-2">
                  <div>
                    <dt className="text-muted-foreground">Created</dt>
                    <dd className="mt-0.5 font-medium text-foreground">
                      {formatDateTime(account.createdAt)}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-muted-foreground">Last Updated</dt>
                    <dd className="mt-0.5 font-medium text-foreground">
                      {formatDateTime(account.updatedAt)}
                    </dd>
                  </div>
                </dl>
              </div>

              <section aria-labelledby="drawer-recent-tx-heading" className="space-y-3">
                <div className="flex items-center justify-between gap-2">
                  <h3
                    id="drawer-recent-tx-heading"
                    className="text-sm font-semibold text-foreground"
                  >
                    Recent Transactions
                  </h3>
                  <Link
                    to={`/transactions?accountId=${account.id}`}
                    className="inline-flex min-h-11 sm:min-h-9 items-center gap-1 rounded-sm text-xs font-semibold text-accent hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                  >
                    View all transactions
                    <ChevronRight className="size-3.5" aria-hidden="true" />
                  </Link>
                </div>

                {transactionsQuery.isPending ? (
                  <SkeletonText lines={5} />
                ) : transactionsQuery.isError ? (
                  <EmptyState
                    variant="error"
                    title="Could not load transactions"
                    description="Recent activity could not be fetched right now."
                    action={
                      <Button
                        variant="secondary"
                        size="sm"
                        onClick={() => transactionsQuery.refetch()}
                      >
                        Retry
                      </Button>
                    }
                  />
                ) : recentTransactions.length === 0 ? (
                  <div className="rounded-md border border-border bg-muted/20 px-4 py-6 text-center text-sm text-muted-foreground">
                    No transactions recorded for this account yet.
                  </div>
                ) : (
                  <ul className="divide-y divide-border rounded-md border border-border bg-card">
                    {recentTransactions.map((tx) => {
                      const isIncome = tx.categoryType === 'INCOME';
                      const signedAmount = isIncome
                        ? toDecimal(tx.amount)
                        : toDecimal(tx.amount).negated();
                      return (
                        <li
                          key={tx.id}
                          className="flex items-center justify-between gap-3 px-3.5 py-2.5"
                        >
                          <div className="flex min-w-0 items-center gap-2.5">
                            <span
                              className={`inline-flex size-7 shrink-0 items-center justify-center rounded-md ${
                                isIncome
                                  ? 'bg-income-subtle text-income'
                                  : 'bg-expense-subtle text-expense'
                              }`}
                              aria-hidden="true"
                            >
                              {isIncome ? (
                                <ArrowUpRight className="size-4" />
                              ) : (
                                <ArrowDownRight className="size-4" />
                              )}
                            </span>
                            <div className="min-w-0">
                              <p className="truncate text-sm font-medium text-foreground">
                                {tx.merchant || tx.description || tx.categoryName}
                              </p>
                              <p className="truncate text-xs text-muted-foreground">
                                {tx.categoryName} · {formatTxDate(tx.transactionDate)}
                              </p>
                            </div>
                          </div>
                          <span
                            className={`mono-num shrink-0 text-sm font-semibold ${
                              isIncome ? 'text-income' : 'text-expense'
                            }`}
                          >
                            {formatSignedMoney(
                              signedAmount,
                              tx.currencyCode || currency,
                            )}
                          </span>
                        </li>
                      );
                    })}
                  </ul>
                )}
              </section>
            </>
          ) : null}
        </div>
      </div>
    </div>,
    document.body,
  );
}
