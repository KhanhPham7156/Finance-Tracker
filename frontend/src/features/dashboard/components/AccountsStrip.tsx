import { Link } from 'react-router-dom';
import {
  Banknote,
  ChevronRight,
  CreditCard,
  Landmark,
  Smartphone,
} from 'lucide-react';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { getButtonClasses } from '@/components/ui/buttonStyles';
import { EmptyState } from '@/components/ui/EmptyState';
import { SkeletonCard } from '@/components/ui/Skeleton';
import { formatMoney, toDecimal } from '@/lib/money';
import type { Account, AccountType } from '@/types/domain';

export interface AccountsStripProps {
  accounts: Account[];
  defaultCurrency: string;
  isLoading: boolean;
  isError: boolean;
  onRetry?: () => void;
}

const ACCOUNT_TYPE_LABELS: Record<AccountType, string> = {
  CASH: 'Cash',
  BANK: 'Bank',
  E_WALLET: 'E-Wallet',
  CREDIT_CARD: 'Credit Card',
};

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

export function AccountsStrip({
  accounts,
  defaultCurrency,
  isLoading,
  isError,
  onRetry,
}: AccountsStripProps) {
  const activeAccounts = accounts.filter((account) => account.isActive);

  return (
    <section aria-labelledby="accounts-strip-heading" className="space-y-3">
      <div className="flex items-center justify-between gap-3">
        <h2
          id="accounts-strip-heading"
          className="text-base font-semibold text-foreground"
        >
          Accounts
        </h2>
        <Link
          to="/accounts"
          className="text-sm font-medium text-accent hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring rounded-sm"
        >
          Manage accounts
        </Link>
      </div>

      {isLoading ? (
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
        </div>
      ) : isError ? (
        <EmptyState
          variant="error"
          title="Could not load accounts"
          description="Account balances are temporarily unavailable."
          action={
            onRetry ? (
              <Button variant="secondary" size="sm" onClick={onRetry}>
                Retry
              </Button>
            ) : undefined
          }
        />
      ) : activeAccounts.length === 0 ? (
        <EmptyState
          title="No active accounts yet"
          description="Add your bank, cash, or e-wallet account to start tracking balances."
          action={
            <Link
              to="/accounts"
              className={getButtonClasses({ variant: 'primary', size: 'sm' })}
            >
              Add Account
            </Link>
          }
        />
      ) : (
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
          {activeAccounts.map((account) => {
            const balance = toDecimal(account.currentBalance);
            const accountCurrency = account.currencyCode || defaultCurrency;

            return (
              <Link
                key={account.id}
                to={`/transactions?accountId=${account.id}`}
                className="group flex items-center justify-between gap-3 rounded-md border border-border bg-card p-4 transition-[border-color,box-shadow] duration-180 ease-out hover:border-accent hover:shadow-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
              >
                <div className="min-w-0 space-y-1.5">
                  <div className="flex items-center gap-2">
                    <Badge
                      variant="muted"
                      icon={<AccountTypeIcon type={account.type} />}
                    >
                      {ACCOUNT_TYPE_LABELS[account.type]}
                    </Badge>
                  </div>
                  <p className="truncate text-sm font-semibold text-card-foreground">
                    {account.name}
                  </p>
                  <p
                    className={`mono-num text-base font-bold ${
                      balance.isNegative() ? 'text-expense' : 'text-foreground'
                    }`}
                  >
                    {formatMoney(balance, accountCurrency)}
                  </p>
                </div>
                <ChevronRight
                  className="size-4 shrink-0 text-muted-foreground transition-transform duration-180 group-hover:translate-x-0.5 group-hover:text-accent"
                  aria-hidden="true"
                />
              </Link>
            );
          })}
        </div>
      )}
    </section>
  );
}
