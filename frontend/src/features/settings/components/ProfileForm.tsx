import { useEffect, useMemo, useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import {
  AlertCircle,
  CheckCircle2,
  Globe,
  Mail,
  Moon,
  Phone,
  Save,
  Shield,
  Sun,
  User,
} from 'lucide-react';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import {
  Card,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/Card';
import { EmptyState } from '@/components/ui/EmptyState';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import { Skeleton, SkeletonText } from '@/components/ui/Skeleton';
import { extractApiErrorMessage } from '@/features/auth/schemas/authSchemas';
import { useAuthStore } from '@/stores/authStore';
import { useThemeStore } from '@/stores/themeStore';
import { useToastStore } from '@/stores/toastStore';
import type { UpdateProfileRequest, UserProfile } from '@/types/domain';
import { usersApi } from '../api/usersApi';
import {
  CURRENCY_OPTIONS,
  LANGUAGE_OPTIONS,
  TIMEZONE_OPTIONS,
  mergeSelectOptionsWithCustom,
  profileSchema,
  toAuthUser,
  type ProfileFormValues,
} from '../utils/settingsSchemas';

function formatRoleLabel(role: string): string {
  const normalized = role.replace(/^ROLE_/i, '').trim().toUpperCase();
  if (normalized === 'ADMIN') return 'Administrator';
  if (normalized === 'USER') return 'Member';
  return role;
}

function getProfileFormDefaults(profile: UserProfile): ProfileFormValues {
  return {
    fullName: profile.fullName ?? '',
    phoneNumber: profile.phoneNumber ?? '',
    avatarUrl: profile.avatarUrl ?? '',
    defaultCurrency: profile.defaultCurrency || 'VND',
    language: profile.language ?? 'en',
    timezone: profile.timezone ?? 'Asia/Ho_Chi_Minh',
  };
}

export function ProfileForm() {
  const [serverError, setServerError] = useState<string | null>(null);
  const [avatarLoadError, setAvatarLoadError] = useState(false);

  const queryClient = useQueryClient();
  const theme = useThemeStore((state) => state.theme);
  const setTheme = useThemeStore((state) => state.setTheme);
  const showToast = useToastStore((state) => state.showToast);

  const profileQuery = useQuery({
    queryKey: ['users', 'me'],
    queryFn: usersApi.getMe,
  });

  const {
    register,
    handleSubmit,
    reset,
    watch,
    formState: { errors, isDirty, isSubmitting },
  } = useForm<ProfileFormValues>({
    resolver: zodResolver(profileSchema),
    mode: 'onBlur',
    reValidateMode: 'onChange',
    defaultValues: {
      fullName: '',
      phoneNumber: '',
      avatarUrl: '',
      defaultCurrency: 'VND',
      language: 'en',
      timezone: 'Asia/Ho_Chi_Minh',
    },
  });

  useEffect(() => {
    if (profileQuery.data) {
      reset(getProfileFormDefaults(profileQuery.data));
      setAvatarLoadError(false);
    }
  }, [profileQuery.data, reset]);

  const avatarUrlValue = watch('avatarUrl');
  useEffect(() => {
    setAvatarLoadError(false);
  }, [avatarUrlValue]);

  const updateMutation = useMutation({
    mutationFn: (payload: UpdateProfileRequest) => usersApi.updateMe(payload),
    onSuccess: async (updated) => {
      setServerError(null);
      const currentUser = useAuthStore.getState().user;
      useAuthStore.getState().setUser(toAuthUser(updated, currentUser));
      reset(getProfileFormDefaults(updated));

      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['users', 'me'] }),
        queryClient.invalidateQueries({ queryKey: ['accounts'] }),
        queryClient.invalidateQueries({ queryKey: ['budgets'] }),
        queryClient.invalidateQueries({ queryKey: ['analytics'] }),
      ]);

      showToast({
        message: 'Profile and preferences updated.',
        variant: 'success',
      });
    },
    onError: (error) => {
      setServerError(
        extractApiErrorMessage(
          error,
          'Unable to update profile. Please try again.',
        ),
      );
    },
  });

  const profile = profileQuery.data;

  const currencyOptions = useMemo(
    () =>
      mergeSelectOptionsWithCustom(CURRENCY_OPTIONS, profile?.defaultCurrency),
    [profile?.defaultCurrency],
  );

  const languageOptions = useMemo(
    () => mergeSelectOptionsWithCustom(LANGUAGE_OPTIONS, profile?.language),
    [profile?.language],
  );

  const timezoneOptions = useMemo(
    () => mergeSelectOptionsWithCustom(TIMEZONE_OPTIONS, profile?.timezone),
    [profile?.timezone],
  );

  const onSubmit = async (values: ProfileFormValues) => {
    setServerError(null);
    const payload: UpdateProfileRequest = {
      fullName: values.fullName ?? '',
      phoneNumber: values.phoneNumber ?? '',
      avatarUrl: values.avatarUrl ?? '',
      defaultCurrency: values.defaultCurrency || undefined,
      language: values.language || undefined,
      timezone: values.timezone || undefined,
    };
    try {
      await updateMutation.mutateAsync(payload);
    } catch {
      // Inline error banner is set in updateMutation.onError.
    }
  };

  if (profileQuery.isPending) {
    return (
      <Card aria-busy="true" aria-label="Loading profile settings">
        <div className="space-y-5">
          <div className="flex items-center gap-4">
            <Skeleton className="size-14 rounded-full" />
            <div className="flex-1 space-y-2">
              <Skeleton className="h-5 w-44" />
              <Skeleton className="h-4 w-64" />
            </div>
          </div>
          <SkeletonText lines={5} />
        </div>
      </Card>
    );
  }

  if (profileQuery.isError || !profile) {
    return (
      <EmptyState
        variant="error"
        title="Could not load profile"
        description={extractApiErrorMessage(
          profileQuery.error,
          'An unexpected error occurred while loading your profile.',
        )}
        action={
          <Button
            variant="secondary"
            onClick={() => void profileQuery.refetch()}
          >
            Retry
          </Button>
        }
      />
    );
  }

  const trimmedAvatar = avatarUrlValue?.trim() || profile.avatarUrl?.trim() || '';
  const canRenderAvatar =
    !avatarLoadError &&
    (trimmedAvatar.startsWith('https://') ||
      trimmedAvatar.startsWith('http://'));
  const displayName = profile.fullName?.trim() || profile.username;
  const isAdmin = profile.role.toUpperCase().includes('ADMIN');

  return (
    <Card>
      <CardHeader className="mb-5 flex-col gap-4 border-b border-border pb-5 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex min-w-0 items-center gap-3.5">
          <div className="flex size-13 shrink-0 items-center justify-center overflow-hidden rounded-full border border-border bg-muted text-muted-foreground">
            {canRenderAvatar ? (
              <img
                src={trimmedAvatar}
                alt={`${displayName} avatar`}
                className="size-full object-cover"
                onError={() => setAvatarLoadError(true)}
              />
            ) : (
              <User className="size-6" aria-hidden="true" />
            )}
          </div>
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <CardTitle className="truncate">{displayName}</CardTitle>
              <Badge
                variant={isAdmin ? 'transfer' : 'muted'}
                icon={
                  isAdmin ? (
                    <Shield className="size-3.5" />
                  ) : (
                    <User className="size-3.5" />
                  )
                }
              >
                {formatRoleLabel(profile.role)}
              </Badge>
              <Badge
                variant={profile.emailVerified ? 'income' : 'warning'}
                icon={
                  profile.emailVerified ? (
                    <CheckCircle2 className="size-3.5" />
                  ) : (
                    <AlertCircle className="size-3.5" />
                  )
                }
              >
                {profile.emailVerified ? 'Email verified' : 'Email unverified'}
              </Badge>
            </div>
            <CardDescription className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-1">
              <span className="mono-num">@{profile.username}</span>
              <span className="inline-flex items-center gap-1 truncate">
                <Mail className="size-3.5 shrink-0" aria-hidden="true" />
                {profile.email}
              </span>
            </CardDescription>
          </div>
        </div>
      </CardHeader>

      {/* Appearance / Theme Switch */}
      <div className="mb-6 flex flex-col gap-3 rounded-lg border border-border bg-background p-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <p className="text-sm font-semibold text-foreground">Appearance</p>
          <p className="text-xs text-muted-foreground">
            Choose between Light and Dark theme for the application.
          </p>
        </div>
        <div
          role="group"
          aria-label="Color theme"
          className="inline-flex w-fit rounded-md border border-border bg-card p-1"
        >
          <button
            type="button"
            aria-pressed={theme === 'light'}
            onClick={() => setTheme('light')}
            className={`inline-flex min-h-11 sm:min-h-8 items-center gap-1.5 rounded-sm px-3 text-xs font-semibold transition-colors cursor-pointer focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring ${
              theme === 'light'
                ? 'bg-accent text-on-accent shadow-sm'
                : 'text-muted-foreground hover:text-foreground'
            }`}
          >
            <Sun className="size-3.5" aria-hidden="true" />
            Light
          </button>
          <button
            type="button"
            aria-pressed={theme === 'dark'}
            onClick={() => setTheme('dark')}
            className={`inline-flex min-h-11 sm:min-h-8 items-center gap-1.5 rounded-sm px-3 text-xs font-semibold transition-colors cursor-pointer focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring ${
              theme === 'dark'
                ? 'bg-accent text-on-accent shadow-sm'
                : 'text-muted-foreground hover:text-foreground'
            }`}
          >
            <Moon className="size-3.5" aria-hidden="true" />
            Dark
          </button>
        </div>
      </div>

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
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label="Full name"
            type="text"
            autoComplete="name"
            placeholder="Your full name"
            leftSlot={<User />}
            error={errors.fullName?.message}
            {...register('fullName')}
          />
          <Input
            label="Phone number"
            type="tel"
            autoComplete="tel"
            placeholder="+84 901 234 567"
            leftSlot={<Phone />}
            error={errors.phoneNumber?.message}
            {...register('phoneNumber')}
          />
        </div>

        <Input
          label="Avatar URL"
          type="url"
          placeholder="https://example.com/avatar.png"
          leftSlot={<Globe />}
          hint="Optional image URL starting with http:// or https://."
          error={errors.avatarUrl?.message}
          {...register('avatarUrl')}
        />

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Select
            label="Default currency"
            options={currencyOptions}
            error={errors.defaultCurrency?.message}
            {...register('defaultCurrency')}
          />
          <Select
            label="Language"
            options={languageOptions}
            error={errors.language?.message}
            {...register('language')}
          />
          <div className="sm:col-span-2">
            <Select
              label="Timezone"
              options={timezoneOptions}
              error={errors.timezone?.message}
              {...register('timezone')}
            />
          </div>
        </div>

        <div className="flex flex-wrap items-center justify-end gap-2.5 border-t border-border pt-4">
          {isDirty && (
            <Button
              type="button"
              variant="secondary"
              disabled={isSubmitting || updateMutation.isPending}
              onClick={() => {
                setServerError(null);
                reset(getProfileFormDefaults(profile));
              }}
            >
              Reset
            </Button>
          )}
          <Button
            type="submit"
            variant="primary"
            leftIcon={<Save />}
            loading={isSubmitting || updateMutation.isPending}
            disabled={!isDirty}
          >
            Save profile
          </Button>
        </div>
      </form>
    </Card>
  );
}
