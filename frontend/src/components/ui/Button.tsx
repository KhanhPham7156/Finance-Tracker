import type { ButtonHTMLAttributes, ReactNode, Ref } from 'react';
import { Loader2 } from 'lucide-react';
import { cn } from '@/lib/cn';

export type ButtonVariant =
  | 'primary'
  | 'navy'
  | 'secondary'
  | 'destructive'
  | 'ghost';

export type ButtonSize = 'sm' | 'md' | 'icon';

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: ButtonSize;
  kbd?: string;
  loading?: boolean;
  leftIcon?: ReactNode;
  rightIcon?: ReactNode;
  ref?: Ref<HTMLButtonElement>;
}

const variantClasses: Record<ButtonVariant, string> = {
  primary:
    'bg-accent text-on-accent border-transparent hover:enabled:opacity-92 hover:enabled:-translate-y-px active:enabled:translate-y-0 active:enabled:opacity-88',
  navy: 'bg-primary text-on-primary border-transparent hover:enabled:opacity-90 active:enabled:opacity-88',
  secondary:
    'bg-transparent text-foreground border-input-border hover:enabled:bg-muted active:enabled:opacity-88',
  destructive:
    'bg-destructive text-on-destructive border-transparent hover:enabled:opacity-90 active:enabled:opacity-88',
  ghost:
    'bg-transparent text-muted-foreground border-transparent hover:enabled:bg-muted hover:enabled:text-foreground active:enabled:opacity-88',
};

const sizeClasses: Record<ButtonSize, string> = {
  sm: 'min-h-11 sm:min-h-8 px-3 py-1.5 text-[13px] gap-1.5',
  md: 'min-h-11 sm:min-h-9 px-4 py-2 text-sm gap-2',
  icon: 'min-h-11 min-w-11 sm:min-h-9 sm:min-w-9 p-2',
};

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
      className={cn(
        'inline-flex items-center justify-center rounded-sm border font-semibold whitespace-nowrap select-none cursor-pointer',
        'transition-[opacity,background-color,border-color,color,transform] duration-180 ease-out',
        'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring',
        'disabled:cursor-not-allowed disabled:bg-muted disabled:text-muted-foreground disabled:border-border disabled:opacity-100 disabled:transform-none',
        '[@media(pointer:coarse)]:min-h-11 [@media(pointer:coarse)]:min-w-11',
        variantClasses[variant],
        sizeClasses[size],
        className,
      )}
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
