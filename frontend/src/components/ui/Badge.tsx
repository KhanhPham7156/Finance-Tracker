import type { HTMLAttributes, ReactNode } from 'react';
import { cn } from '@/lib/cn';

export type BadgeVariant =
  | 'income'
  | 'expense'
  | 'warning'
  | 'transfer'
  | 'muted';

export interface BadgeProps extends HTMLAttributes<HTMLSpanElement> {
  variant?: BadgeVariant;
  icon?: ReactNode;
}

const variantClasses: Record<BadgeVariant, string> = {
  income: 'bg-income-subtle text-income',
  expense: 'bg-expense-subtle text-expense',
  warning: 'bg-warning-subtle text-warning',
  transfer: 'bg-transfer-subtle text-transfer',
  muted: 'bg-muted text-muted-foreground',
};

export function Badge({
  variant = 'muted',
  icon,
  className,
  children,
  ...props
}: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 rounded-sm border border-transparent px-2.5 py-0.5 text-xs font-semibold tabular-nums whitespace-nowrap',
        variantClasses[variant],
        className,
      )}
      {...props}
    >
      {icon && (
        <span className="inline-flex shrink-0 items-center [&>svg]:size-3.5" aria-hidden="true">
          {icon}
        </span>
      )}
      {children}
    </span>
  );
}
