import { useId, useMemo, useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Ban,
  CheckCircle2,
  RotateCcw,
  Search,
  ShieldAlert,
  Trash2,
  Users,
} from 'lucide-react';
import { useForm } from 'react-hook-form';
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
import { useAuthStore } from '@/stores/authStore';
import { useToastStore } from '@/stores/toastStore';
import type { AdminUser } from '@/types/domain';
import { adminApi } from '../api/adminApi';
import {
  filterAdminUsers,
  restoreUserIdSchema,
  type AdminUserStatusFilter,
  type RestoreUserIdFormInput,
  type RestoreUserIdFormOutput,
} from '../utils/adminUtils';

type PendingUserAction =
  | { type: 'disable'; user: AdminUser }
  | { type: 'enable'; user: AdminUser }
  | { type: 'delete'; user: AdminUser };

function formatDateTime(value: string | null): string {
  if (!value) {
    return 'Never';
  }
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  }).format(parsed);
}

export function AdminUsersTab() {
  const queryClient = useQueryClient();
  const currentUser = useAuthStore((state) => state.user);
  const showToast = useToastStore((state) => state.showToast);

  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<AdminUserStatusFilter>('ALL');
  const [pendingAction, setPendingAction] = useState<PendingUserAction | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const [restoreOpen, setRestoreOpen] = useState(false);
  const [restoreError, setRestoreError] = useState<string | null>(null);
  const restoreFormId = useId();

  const usersQuery = useQuery({
    queryKey: ['admin', 'users'],
    queryFn: adminApi.getUsers,
  });

  const filteredUsers = useMemo(
    () => filterAdminUsers(usersQuery.data ?? [], search, statusFilter),
    [usersQuery.data, search, statusFilter],
  );

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isDirty },
  } = useForm<RestoreUserIdFormInput, unknown, RestoreUserIdFormOutput>({
    resolver: zodResolver(restoreUserIdSchema),
    mode: 'onBlur',
    reValidateMode: 'onChange',
    defaultValues: { userId: '' },
  });

  const userMutation = useMutation({
    mutationFn: async (action: PendingUserAction) => {
      if (action.type === 'disable') {
        await adminApi.disableUser(action.user.id);
      } else if (action.type === 'enable') {
        await adminApi.enableUser(action.user.id);
      } else {
        await adminApi.deleteUser(action.user.id);
      }
      return action;
    },
    onSuccess: async (action) => {
      await queryClient.invalidateQueries({ queryKey: ['admin', 'users'] });
      setPendingAction(null);
      setActionError(null);
      const verb =
        action.type === 'disable'
          ? 'disabled'
          : action.type === 'enable'
            ? 'enabled'
            : 'soft-deleted';
      showToast({
        message: `User "${action.user.username}" has been ${verb}.`,
        variant: 'success',
      });
    },
    onError: (error) => {
      setActionError(
        extractApiErrorMessage(error, 'Failed to update user status.'),
      );
    },
  });

  const restoreMutation = useMutation({
    mutationFn: async (userId: number) => {
      await adminApi.restoreUser(userId);
      return userId;
    },
    onSuccess: async (userId) => {
      await queryClient.invalidateQueries({ queryKey: ['admin', 'users'] });
      reset({ userId: '' });
      setRestoreError(null);
      setRestoreOpen(false);
      showToast({
        message: `User #${userId} has been restored and reactivated.`,
        variant: 'success',
      });
    },
    onError: (error) => {
      setRestoreError(
        extractApiErrorMessage(error, 'Failed to restore user. Verify the user ID exists.'),
      );
    },
  });

  const openActionModal = (action: PendingUserAction) => {
    setActionError(null);
    setPendingAction(action);
  };

  const closeActionModal = () => {
    if (userMutation.isPending) return;
    setActionError(null);
    setPendingAction(null);
  };

  const openRestoreModal = () => {
    setRestoreError(null);
    reset({ userId: '' });
    setRestoreOpen(true);
  };

  const closeRestoreModal = () => {
    if (restoreMutation.isPending) return;
    setRestoreError(null);
    reset({ userId: '' });
    setRestoreOpen(false);
  };

  const totalCount = usersQuery.data?.length ?? 0;
  const activeCount = useMemo(
    () => (usersQuery.data ?? []).filter((user) => user.isActive).length,
    [usersQuery.data],
  );
  const disabledCount = totalCount - activeCount;

  return (
    <div className="space-y-4">
      <Card>
        <div className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
          <div className="grid flex-1 gap-3 sm:grid-cols-2 lg:max-w-2xl">
            <Input
              label="Search users"
              placeholder="Search by ID, username, email, or name..."
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              leftSlot={<Search className="size-4" aria-hidden="true" />}
            />
            <Select
              label="Status"
              value={statusFilter}
              onChange={(event) =>
                setStatusFilter(event.target.value as AdminUserStatusFilter)
              }
              options={[
                { value: 'ALL', label: `All active & disabled (${totalCount})` },
                { value: 'ACTIVE', label: `Active (${activeCount})` },
                { value: 'DISABLED', label: `Disabled (${disabledCount})` },
              ]}
            />
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <Button
              variant="secondary"
              onClick={openRestoreModal}
              leftIcon={<RotateCcw className="size-4" />}
            >
              Restore User by ID
            </Button>
          </div>
        </div>
      </Card>

      {usersQuery.isLoading ? (
        <SkeletonTableRows rows={5} columns={6} />
      ) : usersQuery.isError ? (
        <EmptyState
          variant="error"
          title="Unable to load users"
          description={extractApiErrorMessage(
            usersQuery.error,
            'An error occurred while fetching system users.',
          )}
          action={
            <Button onClick={() => void usersQuery.refetch()}>Retry</Button>
          }
        />
      ) : filteredUsers.length === 0 ? (
        <EmptyState
          icon={<Users className="size-6" />}
          title={
            totalCount === 0 ? 'No users found' : 'No users match your filters'
          }
          description={
            totalCount === 0
              ? 'Soft-deleted users can still be restored using their numeric user ID.'
              : 'Try adjusting your search query or status filter.'
          }
          action={
            totalCount > 0 ? (
              <Button
                variant="secondary"
                onClick={() => {
                  setSearch('');
                  setStatusFilter('ALL');
                }}
              >
                Clear Filters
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
                System users management table
              </caption>
              <thead className="border-b border-border bg-muted/50 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                <tr>
                  <th scope="col" className="px-4 py-3">
                    ID
                  </th>
                  <th scope="col" className="px-4 py-3">
                    User
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Role
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Currency
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Status
                  </th>
                  <th scope="col" className="px-4 py-3">
                    Last Login
                  </th>
                  <th scope="col" className="px-4 py-3 text-right">
                    Actions
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {filteredUsers.map((user) => {
                  const isSelf = user.id === currentUser?.id;
                  const isAdmin = user.role.toUpperCase().includes('ADMIN');

                  return (
                    <tr
                      key={user.id}
                      className="transition-colors hover:bg-muted/30"
                    >
                      <td className="px-4 py-3 font-medium text-muted-foreground mono-num">
                        #{user.id}
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex flex-wrap items-center gap-1.5">
                          <span className="font-semibold text-foreground">
                            {user.username}
                          </span>
                          {isSelf && (
                            <Badge variant="transfer">You</Badge>
                          )}
                        </div>
                        <div className="text-xs text-muted-foreground">
                          {user.fullName ? `${user.fullName} · ` : ''}
                          {user.email}
                        </div>
                      </td>
                      <td className="px-4 py-3">
                        <Badge variant={isAdmin ? 'transfer' : 'muted'}>
                          {user.role}
                        </Badge>
                      </td>
                      <td className="px-4 py-3 font-medium text-foreground mono-num">
                        {user.defaultCurrency}
                      </td>
                      <td className="px-4 py-3">
                        {user.isActive ? (
                          <Badge variant="income" icon={<CheckCircle2 />}>
                            Active
                          </Badge>
                        ) : (
                          <Badge variant="warning" icon={<Ban />}>
                            Disabled
                          </Badge>
                        )}
                      </td>
                      <td className="px-4 py-3 text-xs text-muted-foreground mono-num">
                        {formatDateTime(user.lastLoginAt)}
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex items-center justify-end gap-2">
                          {user.isActive ? (
                            <Button
                              variant="secondary"
                              size="sm"
                              disabled={isSelf}
                              title={
                                isSelf
                                  ? 'Cannot disable your own signed-in admin account'
                                  : undefined
                              }
                              leftIcon={<Ban className="size-3.5" />}
                              onClick={() =>
                                openActionModal({ type: 'disable', user })
                              }
                            >
                              Disable
                            </Button>
                          ) : (
                            <Button
                              variant="secondary"
                              size="sm"
                              leftIcon={<CheckCircle2 className="size-3.5" />}
                              onClick={() =>
                                openActionModal({ type: 'enable', user })
                              }
                            >
                              Enable
                            </Button>
                          )}
                          <Button
                            variant="destructive"
                            size="sm"
                            disabled={isSelf}
                            title={
                              isSelf
                                ? 'Cannot soft-delete your own signed-in admin account'
                                : undefined
                            }
                            leftIcon={<Trash2 className="size-3.5" />}
                            onClick={() =>
                              openActionModal({ type: 'delete', user })
                            }
                          >
                            Soft Delete
                          </Button>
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
            {filteredUsers.map((user) => {
              const isSelf = user.id === currentUser?.id;
              const isAdmin = user.role.toUpperCase().includes('ADMIN');

              return (
                <Card key={user.id} className="space-y-3 p-4">
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <span className="text-xs font-medium text-muted-foreground mono-num">
                          #{user.id}
                        </span>
                        <span className="truncate font-semibold text-foreground">
                          {user.username}
                        </span>
                        {isSelf && <Badge variant="transfer">You</Badge>}
                      </div>
                      <p className="truncate text-xs text-muted-foreground">
                        {user.email}
                      </p>
                      {user.fullName && (
                        <p className="truncate text-xs text-muted-foreground">
                          {user.fullName}
                        </p>
                      )}
                    </div>
                    {user.isActive ? (
                      <Badge variant="income" icon={<CheckCircle2 />}>
                        Active
                      </Badge>
                    ) : (
                      <Badge variant="warning" icon={<Ban />}>
                        Disabled
                      </Badge>
                    )}
                  </div>

                  <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
                    <Badge variant={isAdmin ? 'transfer' : 'muted'}>
                      {user.role}
                    </Badge>
                    <span className="mono-num">
                      Currency: {user.defaultCurrency}
                    </span>
                    <span className="mono-num">
                      Last login: {formatDateTime(user.lastLoginAt)}
                    </span>
                  </div>

                  <div className="flex flex-wrap gap-2 pt-1">
                    {user.isActive ? (
                      <Button
                        variant="secondary"
                        size="sm"
                        className="flex-1"
                        disabled={isSelf}
                        title={
                          isSelf
                            ? 'Cannot disable your own signed-in admin account'
                            : undefined
                        }
                        leftIcon={<Ban className="size-3.5" />}
                        onClick={() =>
                          openActionModal({ type: 'disable', user })
                        }
                      >
                        Disable
                      </Button>
                    ) : (
                      <Button
                        variant="secondary"
                        size="sm"
                        className="flex-1"
                        leftIcon={<CheckCircle2 className="size-3.5" />}
                        onClick={() =>
                          openActionModal({ type: 'enable', user })
                        }
                      >
                        Enable
                      </Button>
                    )}
                    <Button
                      variant="destructive"
                      size="sm"
                      className="flex-1"
                      disabled={isSelf}
                      title={
                        isSelf
                          ? 'Cannot soft-delete your own signed-in admin account'
                          : undefined
                      }
                      leftIcon={<Trash2 className="size-3.5" />}
                      onClick={() => openActionModal({ type: 'delete', user })}
                    >
                      Soft Delete
                    </Button>
                  </div>
                </Card>
              );
            })}
          </div>
        </>
      )}

      {/* User Status / Delete Confirmation Modal */}
      <Modal
        open={pendingAction !== null}
        onClose={closeActionModal}
        size="sm"
        title={
          pendingAction?.type === 'disable'
            ? `Disable user "${pendingAction.user.username}"?`
            : pendingAction?.type === 'enable'
              ? `Enable user "${pendingAction.user.username}"?`
              : pendingAction
                ? `Soft-delete user "${pendingAction.user.username}"?`
                : 'Confirm action'
        }
        description={
          pendingAction
            ? `Account #${pendingAction.user.id} (${pendingAction.user.email})`
            : undefined
        }
        footer={
          pendingAction && (
            <>
              <Button
                variant="secondary"
                onClick={closeActionModal}
                disabled={userMutation.isPending}
              >
                Cancel
              </Button>
              <Button
                variant={
                  pendingAction.type === 'enable' ? 'primary' : 'destructive'
                }
                loading={userMutation.isPending}
                onClick={() => userMutation.mutate(pendingAction)}
              >
                {pendingAction.type === 'disable'
                  ? 'Disable User'
                  : pendingAction.type === 'enable'
                    ? 'Enable User'
                    : 'Soft Delete User'}
              </Button>
            </>
          )
        }
      >
        {pendingAction && (
          <div className="space-y-3 text-sm text-foreground">
            {actionError && (
              <div
                role="alert"
                className="rounded-md border border-destructive/40 bg-expense-subtle px-3.5 py-2.5 text-sm text-expense"
              >
                {actionError}
              </div>
            )}

            {pendingAction.type === 'disable' && (
              <p className="text-muted-foreground">
                Disabling{' '}
                <span className="font-semibold text-foreground">
                  {pendingAction.user.username}
                </span>{' '}
                immediately revokes all active refresh tokens and prevents new
                sign-ins until re-enabled.
              </p>
            )}

            {pendingAction.type === 'enable' && (
              <p className="text-muted-foreground">
                Enabling{' '}
                <span className="font-semibold text-foreground">
                  {pendingAction.user.username}
                </span>{' '}
                restores their ability to sign in to the application.
              </p>
            )}

            {pendingAction.type === 'delete' && (
              <div className="flex items-start gap-2.5 rounded-md border border-destructive/40 bg-expense-subtle p-3 text-expense">
                <ShieldAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
                <p>
                  Soft-deleting{' '}
                  <span className="font-semibold">
                    {pendingAction.user.username}
                  </span>{' '}
                  deactivates the user, revokes all refresh tokens, and removes
                  them from the active user list. You can recover them later via{' '}
                  <span className="font-semibold">Restore User by ID</span>.
                </p>
              </div>
            )}
          </div>
        )}
      </Modal>

      {/* Restore User by ID Modal */}
      <Modal
        open={restoreOpen}
        onClose={closeRestoreModal}
        isDirty={isDirty}
        size="sm"
        title="Restore User by ID"
        description="Restore a soft-deleted user account and reactivate access."
        footer={
          <>
            <Button
              variant="secondary"
              onClick={closeRestoreModal}
              disabled={restoreMutation.isPending}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              form={restoreFormId}
              loading={restoreMutation.isPending}
              leftIcon={<RotateCcw className="size-4" />}
            >
              Restore User
            </Button>
          </>
        }
      >
        <form
          id={restoreFormId}
          noValidate
          onSubmit={handleSubmit((data) => {
            setRestoreError(null);
            restoreMutation.mutate(data.userId);
          })}
          className="space-y-4"
        >
          {restoreError && (
            <div
              role="alert"
              className="rounded-md border border-destructive/40 bg-expense-subtle px-3.5 py-2.5 text-sm text-expense"
            >
              {restoreError}
            </div>
          )}

          <Input
            label="User ID"
            required
            inputMode="numeric"
            placeholder="e.g. 42"
            className="mono-num"
            hint="Enter the numeric ID of the soft-deleted user (soft-deleted users are excluded from GET /admin/users)."
            error={errors.userId?.message}
            {...register('userId')}
          />
        </form>
      </Modal>
    </div>
  );
}
