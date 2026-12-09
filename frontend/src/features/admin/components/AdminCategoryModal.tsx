import { useEffect, useId, useMemo, useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Controller, useForm, useWatch } from 'react-hook-form';
import { Button, Input, Modal, Select } from '@/components/ui';
import { extractApiErrorMessage } from '@/features/auth/schemas/authSchemas';
import { useToastStore } from '@/stores/toastStore';
import type {
  AdminCategory,
  CategoryType,
  CreateCategoryRequest,
  UpdateCategoryRequest,
} from '@/types/domain';
import { adminApi } from '../api/adminApi';
import {
  adminCategorySchema,
  flattenAdminCategories,
  getEligibleAdminParentCategories,
  type AdminCategoryFormValues,
} from '../utils/adminUtils';

export interface AdminCategoryModalProps {
  open: boolean;
  editingCategory: AdminCategory | null;
  initialParent: AdminCategory | null;
  activeCategories: readonly AdminCategory[];
  deletedCategoryIds: ReadonlySet<number>;
  onClose: () => void;
}

export function AdminCategoryModal({
  open,
  editingCategory,
  initialParent,
  activeCategories,
  deletedCategoryIds,
  onClose,
}: AdminCategoryModalProps) {
  const formId = useId();
  const queryClient = useQueryClient();
  const showToast = useToastStore((state) => state.showToast);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const isEditing = editingCategory !== null;
  const isEditingSubcategory = Boolean(
    editingCategory && editingCategory.parentId !== null,
  );
  const isAddingSubcategory = !isEditing && initialParent !== null;

  const hasActiveChildren = useMemo(() => {
    if (!editingCategory) return false;
    const flat = flattenAdminCategories(activeCategories).map(
      (entry) => entry.category,
    );
    return flat.some(
      (item) =>
        item.parentId === editingCategory.id &&
        !deletedCategoryIds.has(item.id),
    );
  }, [editingCategory, activeCategories, deletedCategoryIds]);

  const {
    register,
    control,
    handleSubmit,
    reset,
    setValue,
    setError,
    formState: { errors, isDirty },
  } = useForm<AdminCategoryFormValues>({
    resolver: zodResolver(adminCategorySchema),
    mode: 'onBlur',
    reValidateMode: 'onChange',
    defaultValues: {
      name: '',
      type: 'EXPENSE',
      parent_category_id: null,
      icon: '',
      color: '',
    },
  });

  useEffect(() => {
    if (!open) return;
    setSubmitError(null);

    if (editingCategory) {
      reset({
        name: editingCategory.name,
        type: editingCategory.type,
        parent_category_id: editingCategory.parentId ?? null,
        icon: editingCategory.icon ?? '',
        color: editingCategory.color ?? '',
      });
    } else if (initialParent) {
      reset({
        name: '',
        type: initialParent.type,
        parent_category_id: initialParent.id,
        icon: '',
        color: initialParent.color ?? '',
      });
    } else {
      reset({
        name: '',
        type: 'EXPENSE',
        parent_category_id: null,
        icon: '',
        color: '',
      });
    }
  }, [open, editingCategory, initialParent, reset]);

  const watchedType: CategoryType = useWatch({
    control,
    name: 'type',
    defaultValue: 'EXPENSE',
  });

  const watchedParentId = useWatch({
    control,
    name: 'parent_category_id',
    defaultValue: null,
  });

  const eligibleParents = useMemo(
    () =>
      getEligibleAdminParentCategories(
        activeCategories,
        watchedType,
        editingCategory,
        deletedCategoryIds,
      ),
    [activeCategories, watchedType, editingCategory, deletedCategoryIds],
  );

  // Keep parent_category_id aligned with watchedType
  useEffect(() => {
    if (!open || isAddingSubcategory) return;
    if (watchedParentId === null || watchedParentId === undefined) {
      if (isEditingSubcategory && eligibleParents.length > 0) {
        setValue('parent_category_id', eligibleParents[0].id, {
          shouldDirty: false,
        });
      }
      return;
    }

    const stillValid = eligibleParents.some(
      (parent) => parent.id === watchedParentId,
    );
    if (!stillValid) {
      setValue(
        'parent_category_id',
        isEditingSubcategory ? (eligibleParents[0]?.id ?? null) : null,
        { shouldDirty: true },
      );
    }
  }, [
    open,
    isAddingSubcategory,
    isEditingSubcategory,
    watchedParentId,
    eligibleParents,
    setValue,
  ]);

  const saveMutation = useMutation({
    mutationFn: async (values: AdminCategoryFormValues) => {
      const normalizedIcon = values.icon?.trim() || undefined;
      const normalizedColor = values.color?.trim() || undefined;

      if (editingCategory) {
        const payload: UpdateCategoryRequest = {
          name: values.name,
          type: values.type,
          parent_category_id: isEditingSubcategory
            ? values.parent_category_id ?? editingCategory.parentId
            : (values.parent_category_id ?? null),
          icon: normalizedIcon,
          color: normalizedColor,
        };
        return adminApi.updateCategory(editingCategory.id, payload);
      }

      const payload: CreateCategoryRequest = {
        name: values.name,
        type: values.type,
        parent_category_id: values.parent_category_id ?? null,
        icon: normalizedIcon,
        color: normalizedColor,
      };
      return adminApi.createCategory(payload);
    },
    onSuccess: async (saved) => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['admin', 'categories'] }),
        queryClient.invalidateQueries({ queryKey: ['categories'] }),
      ]);
      showToast({
        message: editingCategory
          ? `Default category "${saved.name}" updated.`
          : `Default category "${saved.name}" created.`,
        variant: 'success',
      });
      onClose();
    },
    onError: (error) => {
      setSubmitError(
        extractApiErrorMessage(
          error,
          'Unable to save default category. Please check your input.',
        ),
      );
    },
  });

  const handleFormSubmit = handleSubmit((values) => {
    if (isEditingSubcategory && !values.parent_category_id) {
      setError('parent_category_id', {
        message: 'Select an active parent category of the same type.',
      });
      return;
    }
    setSubmitError(null);
    saveMutation.mutate(values);
  });

  const typeDisabled =
    isAddingSubcategory || (isEditing && hasActiveChildren);
  const parentDisabled =
    isAddingSubcategory || (isEditing && hasActiveChildren);

  const modalTitle = editingCategory
    ? `Edit Default Category`
    : initialParent
      ? `Add Subcategory under "${initialParent.name}"`
      : 'New Default Category';

  return (
    <Modal
      open={open}
      onClose={() => {
        if (saveMutation.isPending) return;
        onClose();
      }}
      isDirty={isDirty}
      size="md"
      title={modalTitle}
      description="System default categories are shared across all users and support up to 2 hierarchy levels."
      footer={
        <>
          <Button
            variant="secondary"
            onClick={onClose}
            disabled={saveMutation.isPending}
          >
            Cancel
          </Button>
          <Button
            type="submit"
            form={formId}
            loading={saveMutation.isPending}
          >
            {editingCategory ? 'Save Changes' : 'Create Category'}
          </Button>
        </>
      }
    >
      <form
        id={formId}
        noValidate
        onSubmit={handleFormSubmit}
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

        <Input
          label="Category Name"
          required
          placeholder="e.g. Dining & Coffee"
          error={errors.name?.message}
          {...register('name')}
        />

        <div className="grid gap-4 sm:grid-cols-2">
          <Select
            label="Type"
            required
            disabled={typeDisabled}
            hint={
              isAddingSubcategory
                ? 'Subcategory type must match its parent category.'
                : isEditing && hasActiveChildren
                  ? 'Categories with subcategories cannot change type.'
                  : undefined
            }
            error={errors.type?.message}
            options={[
              { value: 'EXPENSE', label: 'Expense' },
              { value: 'INCOME', label: 'Income' },
            ]}
            {...register('type')}
          />

          <Controller
            control={control}
            name="parent_category_id"
            render={({ field }) => (
              <Select
                label="Parent Category"
                disabled={parentDisabled}
                value={field.value === null || field.value === undefined ? '' : String(field.value)}
                onChange={(event) => {
                  const raw = event.target.value;
                  field.onChange(raw === '' ? null : Number(raw));
                }}
                onBlur={field.onBlur}
                error={errors.parent_category_id?.message}
                hint={
                  isEditingSubcategory
                    ? 'Subcategories can be moved to another parent category of the same type, but cannot be promoted to root.'
                    : isEditing && hasActiveChildren
                      ? 'Root categories with active subcategories cannot be nested.'
                      : 'Leave as root or choose an active root parent.'
                }
              >
                {!isEditingSubcategory && (
                  <option value="">None (Root Category)</option>
                )}
                {eligibleParents.map((parent) => (
                  <option key={parent.id} value={String(parent.id)}>
                    {parent.name}
                  </option>
                ))}
              </Select>
            )}
          />
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <Input
            label="Icon Name (optional)"
            placeholder="e.g. utensils"
            hint="Lucide icon identifier (max 50 chars)."
            error={errors.icon?.message}
            {...register('icon')}
          />
          <Input
            label="Color Hex (optional)"
            placeholder="e.g. #2563EB"
            className="mono-num"
            hint="Optional 3- or 6-digit hex color."
            error={errors.color?.message}
            {...register('color')}
          />
        </div>
      </form>
    </Modal>
  );
}
