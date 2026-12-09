import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  AlertCircle,
  Clock,
  Globe,
  Laptop,
  LogOut,
  Monitor,
  ShieldCheck,
  Smartphone,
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
import { Modal } from '@/components/ui/Modal';
import { Skeleton } from '@/components/ui/Skeleton';
import { authApi } from '@/features/auth/api/authApi';
import { extractApiErrorMessage } from '@/features/auth/schemas/authSchemas';
import { useToastStore } from '@/stores/toastStore';
import type { Session } from '@/types/domain';
import {
  isSessionExpiringSoon,
  parseUserAgentSummary,
} from '../utils/settingsSchemas';

function formatSessionTimestamp(value: string): string {
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(parsed);
}

function getDeviceIcon(userAgent: string | null, deviceName: string) {
  const source = `${userAgent ?? ''} ${deviceName}`;
  if (/iPhone|iPad|iPod|Android|Mobile/i.test(source)) {
    return <Smartphone className="size-4" aria-hidden="true" />;
  }
  if (/Mac|Windows|Linux|Laptop/i.test(source)) {
    return <Laptop className="size-4" aria-hidden="true" />;
  }
  return <Monitor className="size-4" aria-hidden="true" />;
}

export function ActiveSessionsCard() {
  const [sessionToRevoke, setSessionToRevoke] = useState<Session | null>(null);
  const [revokeError, setRevokeError] = useState<string | null>(null);

  const queryClient = useQueryClient();
  const showToast = useToastStore((state) => state.showToast);

  const sessionsQuery = useQuery({
    queryKey: ['auth', 'sessions'],
    queryFn: authApi.getSessions,
  });

  const revokeMutation = useMutation({
    mutationFn: (sessionId: number) => authApi.revokeSession(sessionId),
    onSuccess: async () => {
      setRevokeError(null);
      setSessionToRevoke(null);
      await queryClient.invalidateQueries({ queryKey: ['auth', 'sessions'] });
      showToast({
        message: 'Session revoked successfully.',
        variant: 'success',
      });
    },
    onError: (error) => {
      setRevokeError(
        extractApiErrorMessage(
          error,
          'Unable to revoke session. Please try again.',
        ),
      );
    },
  });

  const sessions = sessionsQuery.data ?? [];

  const closeModal = () => {
    if (revokeMutation.isPending) {
      return;
    }
    setSessionToRevoke(null);
    setRevokeError(null);
  };

  const confirmRevoke = () => {
    if (!sessionToRevoke) return;
    setRevokeError(null);
    revokeMutation.mutate(sessionToRevoke.id);
  };

  return (
    <>
      <Card>
        <CardHeader className="mb-5 flex-col gap-2 border-b border-border pb-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle className="flex items-center gap-2">
              <ShieldCheck
                className="size-5 text-muted-foreground"
                aria-hidden="true"
              />
              Active Sessions
            </CardTitle>
            <CardDescription className="mt-1">
              Devices currently signed in with an active refresh session.
            </CardDescription>
          </div>
          {!sessionsQuery.isPending && !sessionsQuery.isError && (
            <Badge variant="muted" className="mono-num w-fit">
              {sessions.length} active
            </Badge>
          )}
        </CardHeader>

        {sessionsQuery.isPending ? (
          <div
            aria-busy="true"
            aria-label="Loading active sessions"
            className="space-y-3"
          >
            {[0, 1, 2].map((idx) => (
              <div
                key={idx}
                className="flex flex-col gap-3 rounded-lg border border-border p-4 sm:flex-row sm:items-center sm:justify-between"
              >
                <div className="space-y-2">
                  <Skeleton className="h-4 w-48" />
                  <Skeleton className="h-3.5 w-64" />
                </div>
                <Skeleton className="h-9 w-24" />
              </div>
            ))}
          </div>
        ) : sessionsQuery.isError ? (
          <EmptyState
            variant="error"
            title="Could not load active sessions"
            description={extractApiErrorMessage(
              sessionsQuery.error,
              'An unexpected error occurred while fetching your sessions.',
            )}
            action={
              <Button
                variant="secondary"
                onClick={() => void sessionsQuery.refetch()}
              >
                Retry
              </Button>
            }
          />
        ) : sessions.length === 0 ? (
          <EmptyState
            title="No active sessions"
            description="There are no active refresh token sessions associated with your account."
          />
        ) : (
          <ul className="divide-y divide-border rounded-lg border border-border">
            {sessions.map((session) => {
              const summary = parseUserAgentSummary(
                session.userAgent,
                session.deviceName,
              );
              const deviceLabel =
                session.deviceName?.trim() || summary;
              const expiringSoon = isSessionExpiringSoon(session.expiresAt);

              return (
                <li
                  key={session.id}
                  className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="flex min-w-0 items-start gap-3">
                    <div className="mt-0.5 flex size-9 shrink-0 items-center justify-center rounded-md border border-border bg-muted text-muted-foreground">
                      {getDeviceIcon(session.userAgent, session.deviceName)}
                    </div>
                    <div className="min-w-0 space-y-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="truncate text-sm font-semibold text-foreground">
                          {deviceLabel}
                        </p>
                        {summary !== deviceLabel && (
                          <span className="text-xs text-muted-foreground">
                            {summary}
                          </span>
                        )}
                        {expiringSoon && (
                          <Badge
                            variant="warning"
                            icon={<Clock className="size-3.5" />}
                          >
                            Expiring soon
                          </Badge>
                        )}
                      </div>

                      <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-muted-foreground">
                        <span className="inline-flex items-center gap-1">
                          <Globe className="size-3.5 shrink-0" aria-hidden="true" />
                          <span className="mono-num">
                            {session.ipAddress || 'Unknown IP'}
                          </span>
                        </span>
                        <span>
                          Signed in:{' '}
                          <span className="mono-num">
                            {formatSessionTimestamp(session.createdAt)}
                          </span>
                        </span>
                        <span>
                          Expires:{' '}
                          <span className="mono-num">
                            {formatSessionTimestamp(session.expiresAt)}
                          </span>
                        </span>
                      </div>
                    </div>
                  </div>

                  <div className="flex shrink-0 justify-end">
                    <Button
                      variant="secondary"
                      size="sm"
                      leftIcon={<LogOut />}
                      onClick={() => {
                        setRevokeError(null);
                        setSessionToRevoke(session);
                      }}
                    >
                      Revoke
                    </Button>
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </Card>

      <Modal
        open={sessionToRevoke !== null}
        onClose={closeModal}
        title="Revoke active session"
        description={
          sessionToRevoke
            ? `This will immediately invalidate the session for ${
                sessionToRevoke.deviceName?.trim() ||
                parseUserAgentSummary(
                  sessionToRevoke.userAgent,
                  sessionToRevoke.deviceName,
                )
              } (${sessionToRevoke.ipAddress || 'Unknown IP'}).`
            : undefined
        }
        size="sm"
        footer={
          <>
            <Button
              variant="secondary"
              onClick={closeModal}
              disabled={revokeMutation.isPending}
            >
              Cancel
            </Button>
            <Button
              variant="destructive"
              loading={revokeMutation.isPending}
              onClick={confirmRevoke}
            >
              Revoke session
            </Button>
          </>
        }
      >
        {sessionToRevoke && (
          <div className="space-y-4">
            {revokeError && (
              <div
                role="alert"
                className="flex items-start gap-2.5 rounded-md border border-destructive/40 bg-expense-subtle px-3.5 py-2.5 text-sm text-expense"
              >
                <AlertCircle
                  className="mt-0.5 size-4 shrink-0"
                  aria-hidden="true"
                />
                <span>{revokeError}</span>
              </div>
            )}

            <div className="rounded-md border border-border bg-background p-3.5 text-sm space-y-1.5">
              <p className="font-medium text-foreground">
                {sessionToRevoke.deviceName?.trim() ||
                  parseUserAgentSummary(
                    sessionToRevoke.userAgent,
                    sessionToRevoke.deviceName,
                  )}
              </p>
              <p className="text-xs text-muted-foreground">
                Browser / OS:{' '}
                {parseUserAgentSummary(
                  sessionToRevoke.userAgent,
                  sessionToRevoke.deviceName,
                )}
              </p>
              <p className="text-xs text-muted-foreground">
                IP address:{' '}
                <span className="mono-num">
                  {sessionToRevoke.ipAddress || 'Unknown IP'}
                </span>
              </p>
            </div>
            <p className="text-xs text-muted-foreground">
              The device will need to sign in again when its current access token expires.
            </p>
          </div>
        )}
      </Modal>
    </>
  );
}
