import { useEffect, useId, useMemo, useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import Decimal from 'decimal.js';
import { AlertTriangle, ChevronDown, ChevronUp, Trash2 } from 'lucide-react';
import { useForm, useWatch } from 'react-hook-form';
import { z } from 'zod';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Modal } from '@/components/ui/Modal';
import { Select } from '@/components/ui/Select';
import { extractApiErrorMessage } from '@/features/auth/schemas/authSchemas';
import { cn } from '@/lib/cn';
import { formatMoney } from '@/lib/money';
import { useToastStore } from '@/stores/toastStore';
import type {
  Account,
  Budget,
  Category,
  CategoryType,
  Transaction,
} from '@/types/domain';
import { transactionsApi } from '../api/transactionsApi';
import {
  computeModalHints,
  flattenCategories,
} from '../utils/transactionFilters';

const transactionFormSchema = z.object({
  type: z.enum(['EXPENSE', 'INCOME']),
  accountId: z.string().min(1, 'Please select an account'),
  categoryId: z.string().min(1, 'Please select a category'),
  amount: z
    .string()
    .trim()
    .min(1, 'Amount is required')
    .refine((val) => {
      try {
        const d = new Decimal(val);
        return d.isFinite() && d.gte('0.01');
      } catch {
        return false;
      }
    }, 'Amount must be at least 0.01'),
  transactionDate: z.string().min(1, 'Date is required'),
  merchant: z
    .string()
    .max(255, 'Merchant must not exceed 255 characters')
    .optional(),
  location: z
    .string()
    .max(255, 'Location must not exceed 255 characters')
    .optional(),
  description: z.string().optional(),
});

type TransactionFormValues = z.infer<typeof transactionFormSchema>;

export interface TransactionModalProps {
  open: boolean;
  transaction: Transaction | null;
  accounts: readonly Account[];
  categories: readonly Category[];
  budgets: readonly Budget[];
  defaultAccountId: number | null;
  defaultCategoryId: number | null;
  defaultType: CategoryType | '';
  onClose: () => void;
  onSaved: (savedId: number) => void;
  onRequestDelete: (transaction: Transaction) => Promise<void>;
}

function getTodayIsoDate(): string {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function TransactionModal({
  open,
  transaction,
  accounts,
  categories,
  budgets,
  defaultAccountId,
  defaultCategoryId,
  defaultType,
  onClose,
  onSaved,
  onRequestDelete,
}: TransactionModalProps) {
  const formId = useId();
  const queryClient = useQueryClient();
  const showToast = useToastStore((state) => state.showToast);

  const [submitError, setSubmitError] = useState<string | null>(null);
  const [confirmingDelete, setConfirmingDelete] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);
  const [showMoreDetails, setShowMoreDetails] = useState(false);

  const isEditing = transaction !== null;

  const initialValues = useMemo<TransactionFormValues>(() => {
    if (transaction) {
      return {
        type: transaction.categoryType,
        accountId: String(transaction.accountId),
        categoryId: String(transaction.categoryId),
        amount: String(transaction.amount),
        transactionDate: transaction.transactionDate.slice(0, 10),
        merchant: transaction.merchant ?? '',
        location: transaction.location ?? '',
        description: transaction.description ?? '',
      };
    }

    const activeAccounts = accounts.filter((a) => a.isActive);
    const resolvedAccountId =
      defaultAccountId !== null &&
      activeAccounts.some((a) => a.id === defaultAccountId)
        ? String(defaultAccountId)
        : activeAccounts[0]
          ? String(activeAccounts[0].id)
          : '';

    const allFlat = flattenCategories(categories);
    const prefilledCategory =
      defaultCategoryId !== null
        ? allFlat.find((c) => c.id === defaultCategoryId)
        : undefined;

    const resolvedType: CategoryType =
      prefilledCategory?.type ??
      (defaultType === 'INCOME' ? 'INCOME' : 'EXPENSE');

    return {
      type: resolvedType,
      accountId: resolvedAccountId,
      categoryId: prefilledCategory ? String(prefilledCategory.id) : '',
      amount: '',
      transactionDate: getTodayIsoDate(),
      merchant: '',
      location: '',
      description: '',
    };
  }, [
    transaction,
    accounts,
    categories,
    defaultAccountId,
    defaultCategoryId,
    defaultType,
  ]);

  const {
    register,
    handleSubmit,
    reset,
    setValue,
    control,
    formState: { errors, isDirty },
  } = useForm<TransactionFormValues>({
    resolver: zodResolver(transactionFormSchema),
    mode: 'onBlur',
    defaultValues: initialValues,
  });

  useEffect(() => {
    if (open) {
      reset(initialValues);
      setSubmitError(null);
      setConfirmingDelete(false);
      setIsDeleting(false);
      setShowMoreDetails(
        Boolean(
          transaction?.merchant ||
            transaction?.location ||
            transaction?.description,
        ),
      );
    }
  }, [open, initialValues, reset, transaction]);

  const watchedType = useWatch({ control, name: 'type' });
  const watchedAccountId = useWatch({ control, name: 'accountId' });
  const watchedCategoryId = useWatch({ control, name: 'categoryId' });
  const watchedAmount = useWatch({ control, name: 'amount' });

  const availableCategories = useMemo(
    () => flattenCategories(categories, watchedType),
    [categories, watchedType],
  );

  const selectedAccount = useMemo(
    () => accounts.find((a) => String(a.id) === watchedAccountId),
    [accounts, watchedAccountId],
  );

  const hints = useMemo(
    () =>
      computeModalHints({
        account: selectedAccount,
        amount: watchedAmount ?? '',
        type: watchedType ?? 'EXPENSE',
        categoryId: watchedCategoryId ? Number(watchedCategoryId) : null,
        budgets,
        editingTransaction: transaction,
      }),
    [
      selectedAccount,
      watchedAmount,
      watchedType,
      watchedCategoryId,
      budgets,
      transaction,
    ],
  );

  const invalidateLedgerQueries = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['transactions'] }),
      queryClient.invalidateQueries({ queryKey: ['accounts'] }),
      queryClient.invalidateQueries({ queryKey: ['budgets'] }),
      queryClient.invalidateQueries({ queryKey: ['analytics'] }),
    ]);
  };

  const saveMutation = useMutation({
    mutationFn: async (values: TransactionFormValues) => {
      const account = accounts.find((a) => String(a.id) === values.accountId);
      const payload = {
        accountId: Number(values.accountId),
        categoryId: Number(values.categoryId),
        amount: values.amount.trim(),
        currencyCode: account?.currencyCode,
        merchant: values.merchant?.trim() || undefined,
        location: values.location?.trim() || undefined,
        description: values.description?.trim() || undefined,
        transactionDate: values.transactionDate,
      };

      if (transaction) {
        return transactionsApi.updateTransaction(transaction.id, payload);
      }
      return transactionsApi.createTransaction(payload);
    },
    onSuccess: async (saved) => {
      await invalidateLedgerQueries();
      showToast({
        message: isEditing ? 'Transaction updated' : 'Transaction added',
        variant: 'success',
      });
      onSaved(saved.id);
      onClose();
    },
    onError: (error) => {
      setSubmitError(
        extractApiErrorMessage(
          error,
          isEditing
            ? 'Could not update transaction. Please check your inputs.'
            : 'Could not create transaction. Please check your inputs.',
        ),
      );
    },
  });

  const handleDeleteConfirm = async () => {
    if (!transaction) return;
    setIsDeleting(true);
    setSubmitError(null);
    try {
      await onRequestDelete(transaction);
      onClose();
    } catch (error) {
      setSubmitError(
        extractApiErrorMessage(error, 'Could not delete transaction.'),
      );
      setConfirmingDelete(false);
    } finally {
      setIsDeleting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={isEditing ? 'Edit Transaction' : 'Add Transaction'}
      description={
        isEditing
          ? 'Update transaction details or remove it from your ledger.'
          : 'Record a new income or expense transaction.'
      }
      isDirty={isDirty}
      size="lg"
      footer={({ requestClose }) => (
        <div className="flex w-full flex-col-reverse gap-2 sm:flex-row sm:items-center sm:justify-between">
          <div>
            {isEditing && !confirmingDelete && (
              <Button
                variant="destructive"
                size="sm"
                leftIcon={<Trash2 className="size-4" />}
                disabled={saveMutation.isPending || isDeleting}
                onClick={() => setConfirmingDelete(true)}
              >
                Delete
              </Button>
            )}
          </div>
          <div className="flex items-center justify-end gap-2">
            <Button
              variant="secondary"
              size="md"
              disabled={saveMutation.isPending || isDeleting}
              onClick={requestClose}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              form={formId}
              variant="primary"
              size="md"
              loading={saveMutation.isPending}
              disabled={isDeleting}
            >
              {isEditing ? 'Save Changes' : 'Save Transaction'}
            </Button>
          </div>
        </div>
      )}
    >
      <form
        id={formId}
        noValidate
        onSubmit={handleSubmit((values) => {
          setSubmitError(null);
          saveMutation.mutate(values);
        })}
        className="space-y-4"
      >
        {submitError && (
          <div
            role="alert"
            className="rounded-md border border-destructive/40 bg-expense-subtle px-3.5 py-2.5 text-sm text-expense"
          >
            {submitError}
          </div>
        )}

        {/* Inline Delete Confirmation (preserves unsaved form edits on Cancel) */}
        {isEditing && confirmingDelete && (
          <div
            role="alertdialog"
            aria-label="Confirm transaction deletion"
            className="flex flex-col gap-3 rounded-md border border-destructive/40 bg-expense-subtle p-3.5 sm:flex-row sm:items-center sm:justify-between"
          >
            <div className="flex items-start gap-2.5 text-sm text-foreground">
              <AlertTriangle
                className="mt-0.5 size-4 shrink-0 text-expense"
                aria-hidden="true"
              />
              <div>
                <p className="font-semibold">Delete this transaction?</p>
                <p className="text-xs text-muted-foreground">
                  Account balance and budget totals will recalculate automatically.
                </p>
              </div>
            </div>
            <div className="flex shrink-0 items-center gap-2">
              <Button
                variant="secondary"
                size="sm"
                disabled={isDeleting}
                onClick={() => setConfirmingDelete(false)}
              >
                Keep Editing
              </Button>
              <Button
                variant="destructive"
                size="sm"
                loading={isDeleting}
                onClick={handleDeleteConfirm}
              >
                Confirm Delete
              </Button>
            </div>
          </div>
        )}

        {/* Type Toggle */}
        <div>
          <span className="mb-1.5 block text-sm font-medium text-foreground">
            Transaction Type
          </span>
          <div
            role="group"
            aria-label="Transaction type"
            className="grid grid-cols-2 gap-2 rounded-lg border border-border bg-muted/40 p-1"
          >
            {(['EXPENSE', 'INCOME'] as const).map((option) => {
              const active = watchedType === option;
              return (
                <button
                  key={option}
                  type="button"
                  aria-pressed={active}
                  onClick={() => {
                    setValue('type', option, { shouldDirty: true });
                    setValue('categoryId', '', { shouldDirty: true });
                  }}
                  className={cn(
                    'min-h-11 sm:min-h-9 rounded-md px-3 text-sm font-semibold transition-colors cursor-pointer focus-visible:outline-2 focus-visible:outline-ring',
                    active
                      ? option === 'INCOME'
                        ? 'bg-income-subtle text-income shadow-xs'
                        : 'bg-expense-subtle text-expense shadow-xs'
                      : 'text-muted-foreground hover:text-foreground',
                  )}
                >
                  {option === 'EXPENSE' ? 'Expense' : 'Income'}
                </button>
              );
            })}
          </div>
        </div>

        {/* Account & Category */}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Select
            label="Account"
            required
            placeholder="Select account"
            error={errors.accountId?.message}
            options={accounts
              .filter((a) => a.isActive || String(a.id) === watchedAccountId)
              .map((acc) => ({
                value: String(acc.id),
                label: `${acc.name} (${acc.currencyCode})`,
              }))}
            {...register('accountId')}
          />

          <Select
            label="Category"
            required
            placeholder="Select category"
            error={errors.categoryId?.message}
            options={availableCategories.map((cat) => ({
              value: String(cat.id),
              label: cat.label,
            }))}
            {...register('categoryId')}
          />
        </div>

        {/* Amount & Date */}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label="Amount"
            required
            type="number"
            inputMode="decimal"
            step="0.01"
            min="0.01"
            placeholder="0.00"
            className="mono-num"
            error={errors.amount?.message}
            {...register('amount')}
          />

          <Input
            label="Date"
            required
            type="date"
            error={errors.transactionDate?.message}
            {...register('transactionDate')}
          />
        </div>

        {/* Live Account & Budget Hints (aria-live="polite") */}
        <div
          aria-live="polite"
          className="space-y-1.5 rounded-md border border-border bg-muted/35 px-3.5 py-2.5 text-xs text-muted-foreground"
        >
          {hints.currentAccountBalance !== null && hints.accountCurrency && (
            <p id="modalAccountHint" className="flex flex-wrap items-center justify-between gap-2">
              <span>Account balance:</span>
              <span className="font-medium text-foreground mono-num">
                {formatMoney(hints.currentAccountBalance, hints.accountCurrency)}
                {hints.projectedAccountBalance !== null && (
                  <>
                    {' → '}
                    <span
                      className={
                        hints.projectedAccountBalance.isNegative()
                          ? 'text-expense'
                          : 'text-foreground'
                      }
                    >
                      {formatMoney(
                        hints.projectedAccountBalance,
                        hints.accountCurrency,
                      )}
                    </span>
                  </>
                )}
              </span>
            </p>
          )}

          {hints.budgetName &&
            hints.projectedBudgetRemaining !== null &&
            hints.budgetCurrency && (
              <p id="modalBudgetHint" className="flex flex-wrap items-center justify-between gap-2">
                <span>Budget ({hints.budgetName}):</span>
                <span
                  className={cn(
                    'font-medium mono-num',
                    hints.projectedBudgetRemaining.isNegative()
                      ? 'text-expense'
                      : hints.projectedBudgetPercentage !== null &&
                          hints.projectedBudgetPercentage >= 80
                        ? 'text-warning'
                        : 'text-income',
                  )}
                >
                  {hints.projectedBudgetRemaining.isNegative()
                    ? `${formatMoney(hints.projectedBudgetRemaining.abs(), hints.budgetCurrency)} over`
                    : `${formatMoney(hints.projectedBudgetRemaining, hints.budgetCurrency)} left`}
                  {hints.projectedBudgetPercentage !== null &&
                    ` (${hints.projectedBudgetPercentage}%)`}
                </span>
              </p>
            )}

          {hints.currentAccountBalance === null && !hints.budgetName && (
            <p>Select an account and enter an amount to preview balance impact.</p>
          )}
        </div>

        {/* Progressive Disclosure Toggle for Optional Details */}
        <div>
          <button
            type="button"
            aria-expanded={showMoreDetails}
            onClick={() => setShowMoreDetails((prev) => !prev)}
            className="inline-flex min-h-9 items-center gap-1.5 rounded-sm px-1 text-xs font-semibold text-muted-foreground transition-colors hover:text-foreground cursor-pointer focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
          >
            {showMoreDetails ? (
              <ChevronUp className="size-3.5" aria-hidden="true" />
            ) : (
              <ChevronDown className="size-3.5" aria-hidden="true" />
            )}
            <span>More details</span>
          </button>
        </div>

        {showMoreDetails && (
          <div className="space-y-4">
            {/* Merchant & Location */}
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Input
                label="Merchant"
                placeholder="e.g. Highlands Coffee"
                error={errors.merchant?.message}
                {...register('merchant')}
              />
              <Input
                label="Location"
                placeholder="e.g. District 1, HCMC"
                error={errors.location?.message}
                {...register('location')}
              />
            </div>

            {/* Description */}
            <div>
              <label
                htmlFor={`${formId}-description`}
                className="mb-1.5 block text-sm font-medium text-foreground"
              >
                Notes / Description
              </label>
              <textarea
                id={`${formId}-description`}
                rows={2}
                placeholder="Optional details about this transaction..."
                className="w-full rounded-lg border border-input-border bg-card px-3.5 py-2 text-base sm:text-[15px] text-foreground placeholder:text-muted-foreground transition-[border-color,box-shadow] duration-180 ease-out focus-visible:border-ring focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                {...register('description')}
              />
            </div>
          </div>
        )}
      </form>
    </Modal>
  );
}
