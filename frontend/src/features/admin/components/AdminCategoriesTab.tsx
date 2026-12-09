import { useMemo, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  AlertTriangle,
  CornerDownRight,
  FolderPlus,
  Pencil,
  Plus,
  RotateCcw,
  Shield,
  Sparkles,
  Tags,
  Trash2,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  EmptyState,
  Modal,
  Select,
  SkeletonTableRows,
} from '@/components/ui';
import { extractApiErrorMessage } from '@/features/auth/schemas/authSchemas';
import { cn } from '@/lib/cn';
import { useToastStore } from '@/stores/toastStore';
import type { AdminCategory, CategoryType } from '@/types/domain';
import { adminApi } from '../api/adminApi';
import {
  collectDeletedCategoryIds,
  flattenAdminCategories,
} from '../utils/adminUtils';
import { AdminCategoryModal } from './AdminCategoryModal';

type CategoryTypeFilter = 'ALL' | CategoryType;
type CategoryViewMode = 'tree' | 'flat';

export function AdminCategoriesTab() {
  const queryClient = useQueryClient();
  const showToast = useToastStore((state) => state.showToast);

  const [typeFilter, setTypeFilter] = useState<CategoryTypeFilter>('ALL');
  const [viewMode, setViewMode] = useState<CategoryViewMode>('tree');
  const [includeDeleted, setIncludeDeleted] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingCategory, setEditingCategory] = useState<AdminCategory | null>(
    null,
  );
  const [initialParent, setInitialParent] = useState<AdminCategory | null>(
    null,
  );

  const [deleteTarget, setDeleteTarget] = useState<{
    category: AdminCategory;
    childCount: number;
  } | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const [restoreTarget, setRestoreTarget] = useState<AdminCategory | null>(
    null,
  );
  const [restoreError, setRestoreError] = useState<string | null>(null);

  const [seedModalOpen, setSeedModalOpen] = useState(false);
  const [seedOverride, setSeedOverride] = useState(false);
  const [seedError, setSeedError] = useState<string | null>(null);

  const queryParams = useMemo(
    () => ({
      type: typeFilter === 'ALL' ? undefined : typeFilter,
      tree: viewMode === 'tree',
      includeDeleted,
    }),
    [typeFilter, viewMode, includeDeleted],
  );

  const categoriesQuery = useQuery({
    queryKey: ['admin', 'categories', queryParams],
    queryFn: () => adminApi.getCategories(queryParams),
  });

  // Always fetch non-deleted default categories for:
  // 1) Identifying deleted rows when includeDeleted === true (DTO omits deletedAt)
  // 2) Supplying only active root categories as eligible parents in AdminCategoryModal
  const activeCategoriesQuery = useQuery({
    queryKey: [
      'admin',
      'categories',
      { type: undefined, tree: false, includeDeleted: false },
    ],
    queryFn: () =>
      adminApi.getCategories({ tree: false, includeDeleted: false }),
  });

  const deletedCategoryIds = useMemo(() => {
    if (
      !includeDeleted ||
      !categoriesQuery.data ||
      !activeCategoriesQuery.data
    ) {
      return new Set<number>();
    }
    return collectDeletedCategoryIds(
      categoriesQuery.data,
      activeCategoriesQuery.data,
    );
  }, [includeDeleted, categoriesQuery.data, activeCategoriesQuery.data]);

  const rows = useMemo(
    () => flattenAdminCategories(categoriesQuery.data ?? []),
    [categoriesQuery.data],
  );

  const activeCategoryNameById = useMemo(() => {
    const map = new Map<number, string>();
    for (const item of activeCategoriesQuery.data ?? []) {
      map.set(item.id, item.name);
    }
    for (const entry of rows) {
      if (!map.has(entry.category.id)) {
        map.set(entry.category.id, entry.category.name);
      }
    }
    return map;
  }, [activeCategoriesQuery.data, rows]);

  const activeChildCountByParentId = useMemo(() => {
    const counts = new Map<number, number>();
    for (const item of activeCategoriesQuery.data ?? []) {
      if (item.parentId !== null) {
        counts.set(item.parentId, (counts.get(item.parentId) ?? 0) + 1);
      }
    }
    return counts;
  }, [activeCategoriesQuery.data]);

  const invalidateCategories = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['admin', 'categories'] }),
      queryClient.invalidateQueries({ queryKey: ['categories'] }),
    ]);
  };

  const deleteMutation = useMutation({
    mutationFn: async (categoryId: number) => {
      await adminApi.deleteCategory(categoryId);
    },
    onSuccess: async () => {
      await invalidateCategories();
      const name = deleteTarget?.category.name ?? 'Category';
      setDeleteTarget(null);
      setDeleteError(null);
      showToast({
        message: `Default category "${name}" soft-deleted.`,
        variant: 'success',
      });
    },
    onError: (error) => {
      setDeleteError(
        extractApiErrorMessage(error, 'Failed to delete default category.'),
      );
    },
  });

  const restoreMutation = useMutation({
    mutationFn: async (categoryId: number) => {
      await adminApi.restoreCategory(categoryId);
    },
    onSuccess: async () => {
      await invalidateCategories();
      const name = restoreTarget?.name ?? 'Category';
      setRestoreTarget(null);
      setRestoreError(null);
      showToast({
        message: `Default category "${name}" restored.`,
        variant: 'success',
      });
    },
    onError: (error) => {
      setRestoreError(
        extractApiErrorMessage(error, 'Failed to restore default category.'),
      );
    },
  });

  const seedMutation = useMutation({
    mutationFn: (override: boolean) => adminApi.seedCategories(override),
    onSuccess: async (result) => {
      await invalidateCategories();
      setSeedModalOpen(false);
      setSeedOverride(false);
      setSeedError(null);
      showToast({
        message: `${result.message} (${result.count} categories seeded/updated).`,
        variant: 'success',
      });
    },
    onError: (error) => {
      setSeedError(
        extractApiErrorMessage(error, 'Failed to seed default categories.'),
      );
    },
  });

  const openCreateRoot = () => {
    setEditingCategory(null);
    setInitialParent(null);
    setModalOpen(true);
  };

  const openAddSubcategory = (parent: AdminCategory) => {
    setEditingCategory(null);
    setInitialParent(parent);
    setModalOpen(true);
  };

  const openEdit = (category: AdminCategory) => {
    setEditingCategory(category);
    setInitialParent(null);
    setModalOpen(true);
  };

  return (
    <div className="space-y-4">
      <Card>
        <div className="flex flex-col gap-4 xl:flex-row xl:items-end xl:justify-between">
          <div className="flex flex-col gap-3 sm:flex-row sm:flex-wrap sm:items-end">
            <Select
              label="Type"
              wrapperClassName="sm:w-44"
              value={typeFilter}
              onChange={(event) =>
                setTypeFilter(event.target.value as CategoryTypeFilter)
              }
              options={[
                { value: 'ALL', label: 'All types' },
                { value: 'EXPENSE', label: 'Expense' },
                { value: 'INCOME', label: 'Income' },
              ]}
            />

            <Select
              label="Layout"
              wrapperClassName="sm:w-40"
              value={viewMode}
              onChange={(event) =>
                setViewMode(event.target.value as CategoryViewMode)
              }
              options={[
                { value: 'tree', label: 'Tree view' },
                { value: 'flat', label: 'Flat list' },
              ]}
            />

            <label className="inline-flex min-h-11 sm:min-h-10 cursor-pointer items-center gap-2 rounded-lg border border-border bg-background px-3.5 py-2 text-sm font-medium text-foreground select-none">
              <input
                type="checkbox"
                checked={includeDeleted}
                onChange={(event) => setIncludeDeleted(event.target.checked)}
                className="size-4 accent-accent cursor-pointer"
              />
              <span>Include deleted</span>
            </label>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <Button
              variant="secondary"
              leftIcon={<Sparkles className="size-4" />}
              onClick={() => {
                setSeedError(null);
                setSeedOverride(false);
                setSeedModalOpen(true);
              }}
            >
              Seed Defaults
            </Button>
            <Button
              leftIcon={<Plus className="size-4" />}
              onClick={openCreateRoot}
            >
              New Default Category
            </Button>
          </div>
        </div>
      </Card>

      {categoriesQuery.isLoading ||
      (includeDeleted && activeCategoriesQuery.isLoading) ? (
        <SkeletonTableRows rows={6} columns={5} />
      ) : categoriesQuery.isError ? (
        <EmptyState
          variant="error"
          title="Unable to load default categories"
          description={extractApiErrorMessage(
            categoriesQuery.error,
            'An error occurred while fetching system default categories.',
          )}
          action={
            <Button onClick={() => void categoriesQuery.refetch()}>Retry</Button>
          }
        />
      ) : rows.length === 0 ? (
        <EmptyState
          icon={<Tags className="size-6" />}
          title="No default categories found"
          description="Seed the built-in system defaults or create a new default category."
          action={
            <Button
              leftIcon={<Sparkles className="size-4" />}
              onClick={() => {
                setSeedError(null);
                setSeedOverride(false);
                setSeedModalOpen(true);
              }}
            >
              Seed Defaults
            </Button>
          }
          secondaryAction={
            <Button variant="secondary" onClick={openCreateRoot}>
              New Default Category
            </Button>
          }
        />
      ) : (
        <>
          {/* Desktop Table */}
          <div className="hidden overflow-x-auto rounded-md border border-border bg-card sm:block">
            <table className="w-full border-collapse text-left text-sm">
              <caption className="sr-only">
                System default categories administration table
              </caption>
              <thead className="border-b border-border bg-muted/50 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                <tr>
                  <th scope="col" className="px-4 py-3">
                    ID
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Category
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Type
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Hierarchy &amp; Status
                  </th>
                  <th scope="col" className="px-4 py-3 text-right">
                    Actions
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {rows.map(({ category, depth, parentName }) => {
                  const isDeleted = deletedCategoryIds.has(category.id);
                  const isSubcategory = category.parentId !== null;
                  const resolvedParentName =
                    parentName ??
                    (category.parentId !== null
                      ? activeCategoryNameById.get(category.parentId) ??
                        `Parent #${category.parentId}`
                      : null);
                  const childCount =
                    activeChildCountByParentId.get(category.id) ?? 0;

                  return (
                    <tr
                      key={category.id}
                      className={cn(
                        'transition-colors hover:bg-muted/30',
                        isDeleted && 'bg-expense-subtle/20',
                      )}
                    >
                      <td className="px-4 py-3 font-medium text-muted-foreground mono-num">
                        #{category.id}
                      </td>
                      <td className="px-4 py-3">
                        <div
                          className={cn(
                            'flex items-center gap-2',
                            viewMode === 'tree' && depth === 1 && 'pl-6',
                          )}
                        >
                          {viewMode === 'tree' && depth === 1 && (
                            <CornerDownRight
                              className="size-4 shrink-0 text-muted-foreground"
                              aria-hidden="true"
                            />
                          )}
                          {category.color && (
                            <span
                              className="size-2.5 shrink-0 rounded-full border border-border"
                              style={{ backgroundColor: category.color }}
                              aria-hidden="true"
                            />
                          )}
                          <span
                            className={cn(
                              'font-semibold text-foreground',
                              isDeleted && 'line-through text-muted-foreground',
                            )}
                          >
                            {category.name}
                          </span>
                          {category.icon && (
                            <span className="rounded bg-muted px-1.5 py-0.5 font-mono text-[11px] text-muted-foreground">
                              {category.icon}
                            </span>
                          )}
                        </div>
                        {viewMode === 'flat' && resolvedParentName && (
                          <div className="mt-0.5 text-xs text-muted-foreground">
                            Parent: {resolvedParentName}
                          </div>
                        )}
                      </td>
                      <td className="px-4 py-3">
                        <Badge
                          variant={
                            category.type === 'INCOME' ? 'income' : 'expense'
                          }
                        >
                          {category.type === 'INCOME' ? 'Income' : 'Expense'}
                        </Badge>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex flex-wrap items-center gap-1.5">
                          <Badge variant="transfer" icon={<Shield />}>
                            Default
                          </Badge>
                          <Badge variant="muted">
                            {isSubcategory ? 'Subcategory' : 'Root'}
                          </Badge>
                          {isDeleted && (
                            <Badge variant="expense" icon={<Trash2 />}>
                              Deleted
                            </Badge>
                          )}
                        </div>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex items-center justify-end gap-2">
                          {isDeleted ? (
                            <Button
                              variant="secondary"
                              size="sm"
                              leftIcon={<RotateCcw className="size-3.5" />}
                              onClick={() => {
                                setRestoreError(null);
                                setRestoreTarget(category);
                              }}
                            >
                              Restore
                            </Button>
                          ) : (
                            <>
                              {!isSubcategory && (
                                <Button
                                  variant="secondary"
                                  size="sm"
                                  leftIcon={<FolderPlus className="size-3.5" />}
                                  onClick={() => openAddSubcategory(category)}
                                >
                                  Add Subcategory
                                </Button>
                              )}
                              <Button
                                variant="secondary"
                                size="sm"
                                leftIcon={<Pencil className="size-3.5" />}
                                onClick={() => openEdit(category)}
                              >
                                Edit
                              </Button>
                              <Button
                                variant="destructive"
                                size="sm"
                                leftIcon={<Trash2 className="size-3.5" />}
                                onClick={() => {
                                  setDeleteError(null);
                                  setDeleteTarget({ category, childCount });
                                }}
                              >
                                Delete
                              </Button>
                            </>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          {/* Mobile Stacked Cards (<640px) */}
          <div className="space-y-3 sm:hidden">
            {rows.map(({ category, depth, parentName }) => {
              const isDeleted = deletedCategoryIds.has(category.id);
              const isSubcategory = category.parentId !== null;
              const resolvedParentName =
                parentName ??
                (category.parentId !== null
                  ? activeCategoryNameById.get(category.parentId) ??
                    `Parent #${category.parentId}`
                  : null);
              const childCount =
                activeChildCountByParentId.get(category.id) ?? 0;

              return (
                <Card
                  key={category.id}
                  className={cn(
                    'space-y-3 p-4',
                    viewMode === 'tree' && depth === 1 && 'ml-4',
                    isDeleted && 'border-expense/40',
                  )}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <span className="text-xs font-medium text-muted-foreground mono-num">
                          #{category.id}
                        </span>
                        {category.color && (
                          <span
                            className="size-2.5 shrink-0 rounded-full border border-border"
                            style={{ backgroundColor: category.color }}
                            aria-hidden="true"
                          />
                        )}
                        <span
                          className={cn(
                            'font-semibold text-foreground',
                            isDeleted && 'line-through text-muted-foreground',
                          )}
                        >
                          {category.name}
                        </span>
                      </div>
                      {resolvedParentName && (
                        <p className="mt-0.5 text-xs text-muted-foreground">
                          Parent: {resolvedParentName}
                        </p>
                      )}
                    </div>
                    <Badge
                      variant={
                        category.type === 'INCOME' ? 'income' : 'expense'
                      }
                    >
                      {category.type === 'INCOME' ? 'Income' : 'Expense'}
                    </Badge>
                  </div>

                  <div className="flex flex-wrap items-center gap-1.5">
                    <Badge variant="transfer" icon={<Shield />}>
                      Default
                    </Badge>
                    <Badge variant="muted">
                      {isSubcategory ? 'Subcategory' : 'Root'}
                    </Badge>
                    {isDeleted && (
                      <Badge variant="expense" icon={<Trash2 />}>
                        Deleted
                      </Badge>
                    )}
                  </div>

                  <div className="flex flex-wrap gap-2 pt-1">
                    {isDeleted ? (
                      <Button
                        variant="secondary"
                        size="sm"
                        className="w-full"
                        leftIcon={<RotateCcw className="size-3.5" />}
                        onClick={() => {
                          setRestoreError(null);
                          setRestoreTarget(category);
                        }}
                      >
                        Restore
                      </Button>
                    ) : (
                      <>
                        {!isSubcategory && (
                          <Button
                            variant="secondary"
                            size="sm"
                            className="flex-1"
                            leftIcon={<FolderPlus className="size-3.5" />}
                            onClick={() => openAddSubcategory(category)}
                          >
                            Subcategory
                          </Button>
                        )}
                        <Button
                          variant="secondary"
                          size="sm"
                          className="flex-1"
                          leftIcon={<Pencil className="size-3.5" />}
                          onClick={() => openEdit(category)}
                        >
                          Edit
                        </Button>
                        <Button
                          variant="destructive"
                          size="sm"
                          className="flex-1"
                          leftIcon={<Trash2 className="size-3.5" />}
                          onClick={() => {
                            setDeleteError(null);
                            setDeleteTarget({ category, childCount });
                          }}
                        >
                          Delete
                        </Button>
                      </>
                    )}
                  </div>
                </Card>
              );
            })}
          </div>
        </>
      )}

      {/* Create / Edit Default Category Modal */}
      <AdminCategoryModal
        open={modalOpen}
        editingCategory={editingCategory}
        initialParent={initialParent}
        activeCategories={activeCategoriesQuery.data ?? []}
        deletedCategoryIds={deletedCategoryIds}
        onClose={() => setModalOpen(false)}
      />

      {/* Delete Default Category Confirmation Modal */}
      <Modal
        open={deleteTarget !== null}
        onClose={() => {
          if (deleteMutation.isPending) return;
          setDeleteError(null);
          setDeleteTarget(null);
        }}
        size="sm"
        title={
          deleteTarget
            ? `Delete default category "${deleteTarget.category.name}"?`
            : 'Delete default category'
        }
        description={
          deleteTarget
            ? `Category #${deleteTarget.category.id} · ${deleteTarget.category.type}`
            : undefined
        }
        footer={
          deleteTarget && (
            <>
              <Button
                variant="secondary"
                onClick={() => {
                  setDeleteError(null);
                  setDeleteTarget(null);
                }}
                disabled={deleteMutation.isPending}
              >
                Cancel
              </Button>
              <Button
                variant="destructive"
                loading={deleteMutation.isPending}
                leftIcon={<Trash2 className="size-4" />}
                onClick={() => deleteMutation.mutate(deleteTarget.category.id)}
              >
                Delete Category
              </Button>
            </>
          )
        }
      >
        {deleteTarget && (
          <div className="space-y-3 text-sm">
            {deleteError && (
              <div
                role="alert"
                className="rounded-md border border-destructive/40 bg-expense-subtle px-3.5 py-2.5 text-sm text-expense"
              >
                {deleteError}
              </div>
            )}

            <div className="flex items-start gap-2.5 rounded-md border border-destructive/40 bg-expense-subtle p-3 text-expense">
              <AlertTriangle
                className="mt-0.5 size-4 shrink-0"
                aria-hidden="true"
              />
              <p>
                Soft-deleting{' '}
                <span className="font-semibold">
                  {deleteTarget.category.name}
                </span>{' '}
                {deleteTarget.childCount > 0 ? (
                  <>
                    will also cascade and soft-delete{' '}
                    <span className="font-semibold mono-num">
                      {deleteTarget.childCount}
                    </span>{' '}
                    active{' '}
                    {deleteTarget.childCount === 1
                      ? 'subcategory'
                      : 'subcategories'}
                    .
                  </>
                ) : deleteTarget.category.parentId === null ? (
                  'will cascade and soft-delete any subcategories belonging to it.'
                ) : (
                  'hides this default subcategory from users until restored.'
                )}
              </p>
            </div>
          </div>
        )}
      </Modal>

      {/* Restore Default Category Confirmation Modal */}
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
            ? `Restore default category "${restoreTarget.name}"?`
            : 'Restore default category'
        }
        description={
          restoreTarget
            ? `Category #${restoreTarget.id} · ${restoreTarget.type}`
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
                Restore Category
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
              makes this default category active again
              {restoreTarget.parentId === null
                ? ' and also restores its subcategories.'
                : '.'}
            </p>
          </div>
        )}
      </Modal>

      {/* Seed Default Categories Modal */}
      <Modal
        open={seedModalOpen}
        onClose={() => {
          if (seedMutation.isPending) return;
          setSeedError(null);
          setSeedModalOpen(false);
        }}
        size="sm"
        title="Seed Default Categories"
        description="Populate built-in system income and expense categories."
        footer={
          <>
            <Button
              variant="secondary"
              onClick={() => {
                setSeedError(null);
                setSeedModalOpen(false);
              }}
              disabled={seedMutation.isPending}
            >
              Cancel
            </Button>
            <Button
              loading={seedMutation.isPending}
              leftIcon={<Sparkles className="size-4" />}
              onClick={() => seedMutation.mutate(seedOverride)}
            >
              Run Seed
            </Button>
          </>
        }
      >
        <div className="space-y-4 text-sm">
          {seedError && (
            <div
              role="alert"
              className="rounded-md border border-destructive/40 bg-expense-subtle px-3.5 py-2.5 text-sm text-expense"
            >
              {seedError}
            </div>
          )}

          <p className="text-muted-foreground">
            Missing system default categories and subcategories will be created
            automatically.
          </p>

          <label className="flex min-h-11 cursor-pointer items-start gap-2.5 rounded-md border border-border bg-background p-3 text-foreground select-none">
            <input
              type="checkbox"
              checked={seedOverride}
              onChange={(event) => setSeedOverride(event.target.checked)}
              className="mt-0.5 size-4 shrink-0 accent-accent cursor-pointer"
            />
            <span>
              <span className="block font-medium">
                Overwrite existing default category icons and colors
              </span>
              <span className="mt-0.5 block text-xs text-muted-foreground">
                When enabled, existing default categories also update their icon
                and color to seed defaults.
              </span>
            </span>
          </label>
        </div>
      </Modal>
    </div>
  );
}
