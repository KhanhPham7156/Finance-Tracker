import type { ButtonHTMLAttributes, ReactNode, Ref } from 'react';
import { Loader2 } from 'lucide-react';
import { cn } from '@/lib/cn';
import {
  getButtonClasses,
  type ButtonSize,
  type ButtonVariant,
} from './buttonStyles';

export type { ButtonSize, ButtonVariant };

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: ButtonSize;
  kbd?: string;
  loading?: boolean;
  leftIcon?: ReactNode;
  rightIcon?: ReactNode;
  ref?: Ref<HTMLButtonElement>;
}

const kbdVariantClasses: Record<ButtonVariant, string> = {
  primary: 'bg-on-accent/15 text-on-accent border-on-accent/35',
  navy: 'bg-on-primary/15 text-on-primary border-on-primary/35',
  secondary: 'bg-muted text-foreground border-input-border',
  destructive: 'bg-on-destructive/15 text-on-destructive border-on-destructive/35',
  ghost: 'bg-muted text-foreground border-border',
};

export function Button({
  variant = 'primary',
  size = 'md',
  kbd,
  loading = false,
  leftIcon,
  rightIcon,
  disabled,
  type = 'button',
  className,
  children,
  ref,
  ...props
}: ButtonProps) {
  const isDisabled = disabled || loading;

  return (
    <button
      ref={ref}
      type={type}
      disabled={isDisabled}
      aria-busy={loading || undefined}
      className={getButtonClasses({ variant, size, className })}
      {...props}
    >
      {loading ? (
        <Loader2 className="size-4 shrink-0 animate-spin motion-reduce:animate-none" aria-hidden="true" />
      ) : (
        leftIcon && (
          <span className="inline-flex shrink-0 items-center [&>svg]:size-4" aria-hidden="true">
            {leftIcon}
          </span>
        )
      )}
      {children}
      {!loading && rightIcon && (
        <span className="inline-flex shrink-0 items-center [&>svg]:size-4" aria-hidden="true">
          {rightIcon}
        </span>
      )}
      {kbd && (
        <kbd
          className={cn(
            'hidden sm:inline-flex items-center justify-center rounded-sm border px-1.5 py-0.5 font-mono text-[11px] font-medium leading-none',
            kbdVariantClasses[variant],
          )}
        >
          {kbd}
        </kbd>
      )}
    </button>
  );
}
