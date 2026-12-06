import type { ReactNode } from 'react';
import { AlertCircle, Inbox } from 'lucide-react';
import { cn } from '@/lib/cn';

export interface EmptyStateProps {
  title: string;
  description?: string;
  icon?: ReactNode;
  variant?: 'empty' | 'error';
  action?: ReactNode;
  secondaryAction?: ReactNode;
  className?: string;
}

export function EmptyState({
  title,
  description,
  icon,
  variant = 'empty',
  action,
  secondaryAction,
  className,
}: EmptyStateProps) {
  const isError = variant === 'error';
  const resolvedIcon =
    icon ??
    (isError ? (
      <AlertCircle className="size-6" />
    ) : (
      <Inbox className="size-6" />
    ));

  return (
    <div
      role={isError ? 'alert' : 'status'}
      className={cn(
        'flex flex-col items-center justify-center rounded-md border border-border bg-card px-6 py-12 text-center',
        isError && 'border-expense/40',
        className,
      )}
    >
      <div
        className={cn(
          'mb-3 inline-flex size-12 items-center justify-center rounded-full [&>svg]:size-6',
          isError
            ? 'bg-expense-subtle text-expense'
            : 'bg-muted text-muted-foreground',
        )}
        aria-hidden="true"
      >
        {resolvedIcon}
      </div>
      <h3 className="text-base font-semibold text-card-foreground">{title}</h3>
      {description && (
        <p className="mt-1.5 max-w-md text-sm text-muted-foreground">
          {description}
        </p>
      )}
      {(action || secondaryAction) && (
        <div className="mt-5 flex flex-wrap items-center justify-center gap-2.5">
          {action}
          {secondaryAction}
        </div>
      )}
    </div>
  );
}
