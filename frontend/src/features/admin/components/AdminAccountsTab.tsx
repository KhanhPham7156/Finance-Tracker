import { useMemo, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  ArchiveX,
  CheckCircle2,
  RotateCcw,
  Wallet,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  EmptyState,
  Input,
  Modal,
  Select,
  SkeletonTableRows,
} from '@/components/ui';
import { extractApiErrorMessage } from '@/features/auth/schemas/authSchemas';
import { formatMoney } from '@/lib/money';
import { useToastStore } from '@/stores/toastStore';
import type { AccountType, AdminAccount } from '@/types/domain';
import { adminApi } from '../api/adminApi';

const ACCOUNT_TYPE_LABELS: Record<AccountType, string> = {
  CASH: 'Cash',
  BANK: 'Bank',
  E_WALLET: 'E-Wallet',
  CREDIT_CARD: 'Credit Card',
};

function isHttpStatus(error: unknown, status: number): boolean {
  if (typeof error === 'object' && error !== null && 'response' in error) {
    const response = (error as { response?: { status?: number } }).response;
    return response?.status === status;
  }
  return false;
}

export function AdminAccountsTab() {
  const queryClient = useQueryClient();
  const showToast = useToastStore((state) => state.showToast);

  const [userIdInput, setUserIdInput] = useState('');
  const [includeDeleted, setIncludeDeleted] = useState(false);
  const [restoreTarget, setRestoreTarget] = useState<AdminAccount | null>(null);
  const [restoreError, setRestoreError] = useState<string | null>(null);

  const trimmedUserId = userIdInput.trim();
  const isUserIdFormatValid =
    trimmedUserId === '' || (/^\d+$/.test(trimmedUserId) && Number(trimmedUserId) > 0);
  const parsedUserId =
    trimmedUserId !== '' && isUserIdFormatValid ? Number(trimmedUserId) : undefined;

  const usersQuery = useQuery({
    queryKey: ['admin', 'users'],
    queryFn: adminApi.getUsers,
  });

  const queryParams = useMemo(
    () => ({
      userId: parsedUserId,
      includeDeleted,
    }),
    [parsedUserId, includeDeleted],
  );

  const accountsQuery = useQuery({
    queryKey: ['admin', 'accounts', queryParams],
    queryFn: () => adminApi.getAccounts(queryParams),
    enabled: isUserIdFormatValid,
    retry: (failureCount, error) => !isHttpStatus(error, 404) && failureCount < 2,
  });

  const restoreMutation = useMutation({
    mutationFn: async (accountId: number) => {
      await adminApi.restoreAccount(accountId);
      return accountId;
    },
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['admin', 'accounts'] }),
        queryClient.invalidateQueries({ queryKey: ['accounts'] }),
      ]);
      const restoredName = restoreTarget?.name ?? 'Account';
      setRestoreTarget(null);
      setRestoreError(null);
      showToast({
        message: `Account "${restoredName}" has been restored.`,
        variant: 'success',
      });
    },
    onError: (error) => {
      setRestoreError(
        extractApiErrorMessage(error, 'Failed to restore account.'),
      );
    },
  });

  const userSelectValue = useMemo(() => {
    if (!parsedUserId || !usersQuery.data) return '';
    return usersQuery.data.some((user) => user.id === parsedUserId)
      ? String(parsedUserId)
      : '';
  }, [parsedUserId, usersQuery.data]);

  const userLookup = useMemo(() => {
    const map = new Map<number, string>();
    for (const user of usersQuery.data ?? []) {
      map.set(user.id, user.username);
    }
    return map;
  }, [usersQuery.data]);

  const accounts = accountsQuery.data ?? [];
  const is404 = accountsQuery.isError && isHttpStatus(accountsQuery.error, 404);

  const clearFilters = () => {
    setUserIdInput('');
    setIncludeDeleted(false);
  };

  return (
    <div className="space-y-4">
      <Card>
        <div className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
          <div className="grid flex-1 gap-3 sm:grid-cols-2 lg:max-w-2xl">
            <Select
              label="Filter by user"
              value={userSelectValue}
              onChange={(event) => setUserIdInput(event.target.value)}
              options={[
                { value: '', label: 'All users' },
                ...(usersQuery.data ?? []).map((user) => ({
                  value: String(user.id),
                  label: `${user.username} (#${user.id})`,
                })),
              ]}
            />
            <Input
              label="Or filter by numeric User ID"
              inputMode="numeric"
              placeholder="e.g. 12"
              className="mono-num"
              value={userIdInput}
              onChange={(event) => setUserIdInput(event.target.value)}
              error={
                !isUserIdFormatValid
                  ? 'Enter a positive integer User ID'
                  : undefined
              }
            />
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <label className="inline-flex min-h-11 sm:min-h-9 cursor-pointer items-center gap-2 rounded-md border border-border bg-background px-3 py-2 text-sm font-medium text-foreground select-none">
              <input
                type="checkbox"
                checked={includeDeleted}
                onChange={(event) => setIncludeDeleted(event.target.checked)}
                className="size-4 accent-accent cursor-pointer"
              />
              <span>Include deleted accounts</span>
            </label>

            {(trimmedUserId !== '' || includeDeleted) && (
              <Button variant="ghost" size="sm" onClick={clearFilters}>
                Reset
              </Button>
            )}
          </div>
        </div>
      </Card>

      {!isUserIdFormatValid ? (
        <EmptyState
          variant="error"
          title="Invalid User ID filter"
          description="User ID must be a positive whole number."
          action={
            <Button variant="secondary" onClick={() => setUserIdInput('')}>
              Clear User ID
            </Button>
          }
        />
      ) : accountsQuery.isLoading ? (
        <SkeletonTableRows rows={5} columns={7} />
      ) : accountsQuery.isError ? (
        <EmptyState
          variant="error"
          title={is404 ? 'User not found' : 'Unable to load accounts'}
          description={extractApiErrorMessage(
            accountsQuery.error,
            is404
              ? `No user exists with ID #${parsedUserId}.`
              : 'An error occurred while fetching system accounts.',
          )}
          action={
            <Button onClick={() => void accountsQuery.refetch()}>Retry</Button>
          }
          secondaryAction={
            parsedUserId !== undefined ? (
              <Button variant="secondary" onClick={clearFilters}>
                Clear Filter
              </Button>
            ) : undefined
          }
        />
      ) : accounts.length === 0 ? (
        <EmptyState
          icon={<Wallet className="size-6" />}
          title="No accounts found"
          description={
            includeDeleted
              ? 'No active or soft-deleted accounts matched the current filter.'
              : 'No active accounts matched the current filter. Enable "Include deleted accounts" to inspect soft-deleted accounts.'
          }
          action={
            !includeDeleted ? (
              <Button
                variant="secondary"
                onClick={() => setIncludeDeleted(true)}
              >
                Include Deleted Accounts
              </Button>
            ) : undefined
          }
        />
      ) : (
        <>
          {/* Desktop Table */}
          <div className="hidden overflow-x-auto rounded-md border border-border bg-card sm:block">
            <table className="w-full border-collapse text-left text-sm">
              <caption className="sr-only">
                System accounts administration table
              </caption>
              <thead className="border-b border-border bg-muted/50 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                <tr>
                  <th scope="col" className="px-4 py-3">
                    ID
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Account
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Owner
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Type
                  </th>
                  <th scope="col" className="px-4 py-3 text-right">
                    Current Balance
                  </th>
                  <th scope="col" className="px-4 py-3 text-right">
                    Initial Balance
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Status
                  </th>
                  <th scope="col" className="px-4 py-3 text-right">
                    Actions
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {accounts.map((account) => {
                  const ownerName = userLookup.get(account.userId);
                  return (
                    <tr
                      key={account.id}
                      className="transition-colors hover:bg-muted/30"
                    >
                      <td className="px-4 py-3 font-medium text-muted-foreground mono-num">
                        #{account.id}
                      </td>
                      <td className="px-4 py-3">
                        <div className="font-semibold text-foreground">
                          {account.name}
                        </div>
                        <div className="text-xs text-muted-foreground mono-num">
                          {account.currencyCode}
                        </div>
                      </td>
                      <td className="px-4 py-3 text-xs text-muted-foreground">
                        <span className="font-medium text-foreground mono-num">
                          User #{account.userId}
                        </span>
                        {ownerName && <div>@{ownerName}</div>}
                      </td>
                      <td className="px-4 py-3">
                        <Badge variant="transfer">
                          {ACCOUNT_TYPE_LABELS[account.type]}
                        </Badge>
                      </td>
                      <td className="px-4 py-3 text-right font-semibold text-foreground mono-num">
                        {formatMoney(account.currentBalance, account.currencyCode)}
                      </td>
                      <td className="px-4 py-3 text-right text-muted-foreground mono-num">
                        {formatMoney(account.initialBalance, account.currencyCode)}
                      </td>
                      <td className="px-4 py-3">
                        {account.isActive ? (
                          <Badge variant="income" icon={<CheckCircle2 />}>
                            Active
                          </Badge>
                        ) : (
                          <Badge variant="expense" icon={<ArchiveX />}>
                            Deleted
                          </Badge>
                        )}
                      </td>
                      <td className="px-4 py-3 text-right">
                        {!account.isActive ? (
                          <Button
                            variant="secondary"
                            size="sm"
                            leftIcon={<RotateCcw className="size-3.5" />}
                            onClick={() => {
                              setRestoreError(null);
                              setRestoreTarget(account);
                            }}
                          >
                            Restore
                          </Button>
                        ) : (
                          <span className="text-xs text-muted-foreground">
                            —
                          </span>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          {/* Mobile Stacked Cards (<640px) */}
          <div className="space-y-3 sm:hidden">
            {accounts.map((account) => {
              const ownerName = userLookup.get(account.userId);
              return (
                <Card key={account.id} className="space-y-3 p-4">
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <span className="text-xs font-medium text-muted-foreground mono-num">
                          #{account.id}
                        </span>
                        <span className="truncate font-semibold text-foreground">
                          {account.name}
                        </span>
                      </div>
                      <p className="text-xs text-muted-foreground mono-num">
                        User #{account.userId}
                        {ownerName ? ` (@${ownerName})` : ''}
                      </p>
                    </div>
                    {account.isActive ? (
                      <Badge variant="income" icon={<CheckCircle2 />}>
                        Active
                      </Badge>
                    ) : (
                      <Badge variant="expense" icon={<ArchiveX />}>
                        Deleted
                      </Badge>
                    )}
                  </div>

                  <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border pt-2">
                    <Badge variant="transfer">
                      {ACCOUNT_TYPE_LABELS[account.type]}
                    </Badge>
                    <div className="text-right">
                      <div className="text-sm font-semibold text-foreground mono-num">
                        {formatMoney(account.currentBalance, account.currencyCode)}
                      </div>
                      <div className="text-xs text-muted-foreground mono-num">
                        Init:{' '}
                        {formatMoney(account.initialBalance, account.currencyCode)}
                      </div>
                    </div>
                  </div>

                  {!account.isActive && (
                    <Button
                      variant="secondary"
                      size="sm"
                      className="w-full"
                      leftIcon={<RotateCcw className="size-3.5" />}
                      onClick={() => {
                        setRestoreError(null);
                        setRestoreTarget(account);
                      }}
                    >
                      Restore Account
                    </Button>
                  )}
                </Card>
              );
            })}
          </div>
        </>
      )}

      {/* Restore Account Confirmation Modal */}
      <Modal
        open={restoreTarget !== null}
        onClose={() => {
          if (restoreMutation.isPending) return;
          setRestoreError(null);
          setRestoreTarget(null);
        }}
        size="sm"
        title={
          restoreTarget
            ? `Restore account "${restoreTarget.name}"?`
            : 'Restore account'
        }
        description={
          restoreTarget
            ? `Account #${restoreTarget.id} · Owner User #${restoreTarget.userId}`
            : undefined
        }
        footer={
          restoreTarget && (
            <>
              <Button
                variant="secondary"
                onClick={() => {
                  setRestoreError(null);
                  setRestoreTarget(null);
                }}
                disabled={restoreMutation.isPending}
              >
                Cancel
              </Button>
              <Button
                loading={restoreMutation.isPending}
                leftIcon={<RotateCcw className="size-4" />}
                onClick={() => restoreMutation.mutate(restoreTarget.id)}
              >
                Restore Account
              </Button>
            </>
          )
        }
      >
        {restoreTarget && (
          <div className="space-y-3 text-sm text-muted-foreground">
            {restoreError && (
              <div
                role="alert"
                className="rounded-md border border-destructive/40 bg-expense-subtle px-3.5 py-2.5 text-sm text-expense"
              >
                {restoreError}
              </div>
            )}
            <p>
              Restoring{' '}
              <span className="font-semibold text-foreground">
                {restoreTarget.name}
              </span>{' '}
              clears its soft-deletion timestamp and marks the account active
              again with current balance{' '}
              <span className="font-semibold text-foreground mono-num">
                {formatMoney(
                  restoreTarget.currentBalance,
                  restoreTarget.currencyCode,
                )}
              </span>
              .
            </p>
          </div>
        )}
      </Modal>
    </div>
  );
}
