import { useEffect, useId, useMemo, useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { AlertTriangle, Info, Trash2 } from 'lucide-react';
import { useForm, useWatch } from 'react-hook-form';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Modal } from '@/components/ui/Modal';
import { Select } from '@/components/ui/Select';
import { extractApiErrorMessage } from '@/features/auth/schemas/authSchemas';
import { useToastStore } from '@/stores/toastStore';
import type {
  Budget,
  Category,
  CreateBudgetRequest,
  UpdateBudgetRequest,
} from '@/types/domain';
import { budgetsApi } from '../api/budgetsApi';
import {
  budgetFormSchema,
  flattenExpenseCategories,
  type BudgetFormValues,
} from '../utils/budgetUtils';

export interface BudgetModalProps {
  open: boolean;
  budget: Budget | null;
  categories: readonly Category[];
  defaultCurrency: string;
  onClose: () => void;
}

function getTodayIsoDate(): string {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function BudgetModal({
  open,
  budget,
  categories,
  defaultCurrency,
  onClose,
}: BudgetModalProps) {
  const formId = useId();
  const queryClient = useQueryClient();
  const showToast = useToastStore((state) => state.showToast);

  const [submitError, setSubmitError] = useState<string | null>(null);
  const [confirmingDelete, setConfirmingDelete] = useState(false);

  const isEditing = budget !== null;
  const todayIso = getTodayIsoDate();

  const expenseCategories = useMemo(
    () => flattenExpenseCategories(categories),
    [categories],
  );

  const initialValues = useMemo<BudgetFormValues>(() => {
    if (budget) {
      return {
        name: budget.name,
        limitAmount: String(budget.limitAmount),
        period: budget.period,
        categoryId: budget.categoryId !== null ? String(budget.categoryId) : '',
        currencyCode: budget.currencyCode || defaultCurrency,
        startDate: budget.startDate ? budget.startDate.slice(0, 10) : '',
        endDate: budget.endDate ? budget.endDate.slice(0, 10) : '',
        isActive: budget.isActive,
      };
    }

    return {
      name: '',
      limitAmount: '',
      period: 'MONTHLY',
      categoryId: '',
      currencyCode: defaultCurrency,
      startDate: '',
      endDate: '',
      isActive: true,
    };
  }, [budget, defaultCurrency]);

  const {
    register,
    handleSubmit,
    reset,
    control,
    formState: { errors, isDirty },
  } = useForm<BudgetFormValues>({
    resolver: zodResolver(budgetFormSchema),
    mode: 'onBlur',
    reValidateMode: 'onChange',
    defaultValues: initialValues,
  });

  useEffect(() => {
    if (open) {
      reset(initialValues);
      setSubmitError(null);
      setConfirmingDelete(false);
    }
  }, [open, initialValues, reset]);

  const watchedIsActive = useWatch({ control, name: 'isActive' });
  const watchedEndDate = useWatch({ control, name: 'endDate' });

  const willBeHiddenFromActiveList =
    watchedIsActive === false ||
    Boolean(watchedEndDate && watchedEndDate < todayIso);

  const invalidateBudgetQueries = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['budgets'] }),
      queryClient.invalidateQueries({ queryKey: ['analytics'] }),
    ]);
  };

  const saveMutation = useMutation({
    mutationFn: async (values: BudgetFormValues) => {
      const normalizedCurrency = values.currencyCode.trim().toUpperCase();
      const basePayload = {
        name: values.name.trim(),
        limitAmount: values.limitAmount.trim(),
        period: values.period,
        categoryId: values.categoryId ? Number(values.categoryId) : null,
        currencyCode: normalizedCurrency || undefined,
        startDate: values.startDate || undefined,
        isActive: values.isActive,
      };

      if (budget) {
        const updatePayload: UpdateBudgetRequest = {
          ...basePayload,
          endDate: values.endDate ? values.endDate : null,
        };
        return budgetsApi.updateBudget(budget.id, updatePayload);
      }

      const createPayload: CreateBudgetRequest = {
        ...basePayload,
        endDate: values.endDate ? values.endDate : undefined,
      };
      return budgetsApi.createBudget(createPayload);
    },
    onSuccess: async () => {
      await invalidateBudgetQueries();
      showToast({
        message: isEditing ? 'Budget updated' : 'Budget created',
        variant: 'success',
      });
      onClose();
    },
    onError: (error) => {
      setSubmitError(
        extractApiErrorMessage(
          error,
          isEditing
            ? 'Could not update budget. Please check your inputs.'
            : 'Could not create budget. Please check your inputs.',
        ),
      );
    },
  });

  const deleteMutation = useMutation({
    mutationFn: async (id: number) => {
      await budgetsApi.deleteBudget(id);
    },
    onSuccess: async () => {
      await invalidateBudgetQueries();
      showToast({
        message: 'Budget deleted',
        variant: 'success',
      });
      onClose();
    },
    onError: (error) => {
      setSubmitError(
        extractApiErrorMessage(error, 'Could not delete budget.'),
      );
      setConfirmingDelete(false);
    },
  });

  const isBusy = saveMutation.isPending || deleteMutation.isPending;

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={isEditing ? 'Edit Budget' : 'Create Budget'}
      description={
        isEditing
          ? 'Adjust spending limits, timeframe, or deactivate this budget.'
          : 'Set a spending limit for an expense category or overall spending.'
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
                disabled={isBusy}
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
              disabled={isBusy}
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
              disabled={deleteMutation.isPending}
            >
              {isEditing ? 'Save Changes' : 'Create Budget'}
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

        {isEditing && confirmingDelete && budget && (
          <div
            role="alertdialog"
            aria-label={`Confirm deletion of budget ${budget.name}`}
            className="flex flex-col gap-3 rounded-md border border-destructive/40 bg-expense-subtle p-3.5 sm:flex-row sm:items-center sm:justify-between"
          >
            <div className="flex items-start gap-2.5 text-sm text-foreground">
              <AlertTriangle
                className="mt-0.5 size-4 shrink-0 text-expense"
                aria-hidden="true"
              />
              <div>
                <p className="font-semibold">
                  Delete budget &ldquo;{budget.name}&rdquo;?
                </p>
                <p className="text-xs text-muted-foreground">
                  This removes the budget from active tracking. Existing
                  transactions will not be affected.
                </p>
              </div>
            </div>
            <div className="flex shrink-0 items-center gap-2">
              <Button
                variant="secondary"
                size="sm"
                disabled={deleteMutation.isPending}
                onClick={() => setConfirmingDelete(false)}
              >
                Keep Editing
              </Button>
              <Button
                variant="destructive"
                size="sm"
                loading={deleteMutation.isPending}
                onClick={() => deleteMutation.mutate(budget.id)}
              >
                Confirm Delete
              </Button>
            </div>
          </div>
        )}

        <Input
          label="Budget Name"
          required
          placeholder="e.g. Monthly Groceries"
          error={errors.name?.message}
          {...register('name')}
        />

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Select
            label="Expense Category"
            hint="Only expense categories can have budgets."
            error={errors.categoryId?.message}
            options={[
              { value: '', label: 'All Expense Categories (Overall)' },
              ...expenseCategories.map((cat) => ({
                value: String(cat.id),
                label: cat.label,
              })),
            ]}
            {...register('categoryId')}
          />

          <Select
            label="Period"
            required
            error={errors.period?.message}
            options={[
              { value: 'DAILY', label: 'Daily' },
              { value: 'WEEKLY', label: 'Weekly' },
              { value: 'MONTHLY', label: 'Monthly' },
              { value: 'YEARLY', label: 'Yearly' },
            ]}
            {...register('period')}
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label="Limit Amount"
            required
            type="number"
            inputMode="decimal"
            step="0.01"
            min="0.01"
            placeholder="0.00"
            className="mono-num"
            error={errors.limitAmount?.message}
            {...register('limitAmount')}
          />

          <Input
            label="Currency Code"
            maxLength={3}
            placeholder={defaultCurrency}
            hint="3-letter ISO code (defaults to your profile currency)."
            className="uppercase mono-num"
            error={errors.currencyCode?.message}
            {...register('currencyCode')}
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label="Start Date"
            type="date"
            hint="Optional. Defaults to today on creation."
            error={errors.startDate?.message}
            {...register('startDate')}
          />

          <Input
            label="End Date"
            type="date"
            hint="Optional. Defaults to end of period on creation."
            error={errors.endDate?.message}
            {...register('endDate')}
          />
        </div>

        <div className="flex items-start gap-3 rounded-md border border-border bg-muted/30 px-3.5 py-3">
          <input
            id={`${formId}-isActive`}
            type="checkbox"
            className="mt-0.5 size-4 cursor-pointer rounded-xs border-input-border accent-accent focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
            {...register('isActive')}
          />
          <label
            htmlFor={`${formId}-isActive`}
            className="cursor-pointer text-sm leading-snug text-foreground"
          >
            <span className="font-medium">Active budget</span>
            <span className="block text-xs text-muted-foreground">
              Uncheck to pause this budget without deleting it.
            </span>
          </label>
        </div>

        {willBeHiddenFromActiveList && (
          <div
            role="status"
            className="flex items-start gap-2.5 rounded-md border border-warning/40 bg-warning-subtle px-3.5 py-2.5 text-xs text-warning"
          >
            <Info className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
            <p>
              Inactive budgets or budgets with an end date before today (
              <span className="mono-num">{todayIso}</span>) will not appear in
              the active budgets list.
            </p>
          </div>
        )}
      </form>
    </Modal>
  );
}
