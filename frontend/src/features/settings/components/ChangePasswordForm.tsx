import { useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { AlertCircle, Eye, EyeOff, KeyRound, Lock } from 'lucide-react';
import { Button } from '@/components/ui/Button';
import {
  Card,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/Card';
import { Input } from '@/components/ui/Input';
import { extractApiErrorMessage } from '@/features/auth/schemas/authSchemas';
import { useToastStore } from '@/stores/toastStore';
import type { ChangePasswordRequest } from '@/types/domain';
import { usersApi } from '../api/usersApi';
import {
  changePasswordSchema,
  type ChangePasswordFormValues,
} from '../utils/settingsSchemas';

interface ErrorWithStatus {
  response?: {
    status?: number;
  };
}

function getHttpStatus(error: unknown): number | undefined {
  if (typeof error === 'object' && error !== null && 'response' in error) {
    return (error as ErrorWithStatus).response?.status;
  }
  return undefined;
}

export function ChangePasswordForm() {
  const [showCurrent, setShowCurrent] = useState(false);
  const [showNew, setShowNew] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  const showToast = useToastStore((state) => state.showToast);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ChangePasswordFormValues>({
    resolver: zodResolver(changePasswordSchema),
    mode: 'onBlur',
    reValidateMode: 'onChange',
    defaultValues: {
      currentPassword: '',
      newPassword: '',
      confirmPassword: '',
    },
  });

  const changePasswordMutation = useMutation({
    mutationFn: (payload: ChangePasswordRequest) =>
      usersApi.changePassword(payload),
    onSuccess: () => {
      setServerError(null);
      reset();
      showToast({
        message: 'Password updated successfully.',
        variant: 'success',
      });
    },
    onError: (error) => {
      if (getHttpStatus(error) === 401) {
        setServerError('Current password is incorrect');
        return;
      }
      setServerError(
        extractApiErrorMessage(
          error,
          'Unable to update password. Please check your inputs and try again.',
        ),
      );
    },
  });

  const onSubmit = async (values: ChangePasswordFormValues) => {
    setServerError(null);
    try {
      await changePasswordMutation.mutateAsync({
        currentPassword: values.currentPassword,
        newPassword: values.newPassword,
        confirmPassword: values.confirmPassword,
      });
    } catch {
      // Inline error banner is set in changePasswordMutation.onError.
    }
  };

  const isPending = isSubmitting || changePasswordMutation.isPending;

  return (
    <Card>
      <CardHeader className="mb-5 border-b border-border pb-4">
        <div>
          <CardTitle className="flex items-center gap-2">
            <KeyRound className="size-5 text-muted-foreground" aria-hidden="true" />
            Change Password
          </CardTitle>
          <CardDescription className="mt-1">
            Use a strong password between 6 and 128 characters.
          </CardDescription>
        </div>
      </CardHeader>

      {serverError && (
        <div
          role="alert"
          className="mb-5 flex items-start gap-2.5 rounded-md border border-destructive/40 bg-expense-subtle px-3.5 py-2.5 text-sm text-expense"
        >
          <AlertCircle className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
          <span>{serverError}</span>
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
        <Input
          label="Current password"
          type={showCurrent ? 'text' : 'password'}
          autoComplete="current-password"
          placeholder="Enter current password"
          required
          leftSlot={<Lock />}
          error={errors.currentPassword?.message}
          rightSlot={
            <button
              type="button"
              onClick={() => setShowCurrent((prev) => !prev)}
              aria-label={
                showCurrent ? 'Hide current password' : 'Show current password'
              }
              aria-pressed={showCurrent}
              className="inline-flex size-8 items-center justify-center rounded-sm text-muted-foreground transition-colors hover:bg-muted hover:text-foreground focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring cursor-pointer"
            >
              {showCurrent ? (
                <EyeOff className="size-4" aria-hidden="true" />
              ) : (
                <Eye className="size-4" aria-hidden="true" />
              )}
            </button>
          }
          {...register('currentPassword')}
        />

        <Input
          label="New password"
          type={showNew ? 'text' : 'password'}
          autoComplete="new-password"
          placeholder="At least 6 characters"
          required
          leftSlot={<Lock />}
          error={errors.newPassword?.message}
          rightSlot={
            <button
              type="button"
              onClick={() => setShowNew((prev) => !prev)}
              aria-label={
                showNew ? 'Hide new password' : 'Show new password'
              }
              aria-pressed={showNew}
              className="inline-flex size-8 items-center justify-center rounded-sm text-muted-foreground transition-colors hover:bg-muted hover:text-foreground focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring cursor-pointer"
            >
              {showNew ? (
                <EyeOff className="size-4" aria-hidden="true" />
              ) : (
                <Eye className="size-4" aria-hidden="true" />
              )}
            </button>
          }
          {...register('newPassword')}
        />

        <Input
          label="Confirm new password"
          type={showConfirm ? 'text' : 'password'}
          autoComplete="new-password"
          placeholder="Re-enter new password"
          required
          leftSlot={<Lock />}
          error={errors.confirmPassword?.message}
          rightSlot={
            <button
              type="button"
              onClick={() => setShowConfirm((prev) => !prev)}
              aria-label={
                showConfirm ? 'Hide confirm password' : 'Show confirm password'
              }
              aria-pressed={showConfirm}
              className="inline-flex size-8 items-center justify-center rounded-sm text-muted-foreground transition-colors hover:bg-muted hover:text-foreground focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring cursor-pointer"
            >
              {showConfirm ? (
                <EyeOff className="size-4" aria-hidden="true" />
              ) : (
                <Eye className="size-4" aria-hidden="true" />
              )}
            </button>
          }
          {...register('confirmPassword')}
        />

        <div className="flex justify-end border-t border-border pt-4">
          <Button
            type="submit"
            variant="primary"
            leftIcon={<KeyRound />}
            loading={isPending}
          >
            Update password
          </Button>
        </div>
      </form>
    </Card>
  );
}
