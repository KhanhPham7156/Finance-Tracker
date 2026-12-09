import { cn } from '@/lib/cn';

export type ButtonVariant =
  | 'primary'
  | 'navy'
  | 'secondary'
  | 'destructive'
  | 'ghost';

export type ButtonSize = 'sm' | 'md' | 'icon';

export const buttonVariantClasses: Record<ButtonVariant, string> = {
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

export const buttonSizeClasses: Record<ButtonSize, string> = {
  sm: 'min-h-11 sm:min-h-8 px-3 py-1.5 text-[13px] gap-1.5',
  md: 'min-h-11 sm:min-h-9 px-4 py-2 text-sm gap-2',
  icon: 'min-h-11 min-w-11 sm:min-h-9 sm:min-w-9 p-2',
};

export function getButtonClasses({
  variant = 'primary',
  size = 'md',
  className,
}: {
  variant?: ButtonVariant;
  size?: ButtonSize;
  className?: string;
} = {}): string {
  return cn(
    'inline-flex items-center justify-center rounded-sm border font-semibold whitespace-nowrap select-none cursor-pointer',
    'transition-[opacity,background-color,border-color,color,transform] duration-180 ease-out',
    'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring',
    'disabled:cursor-not-allowed disabled:bg-muted disabled:text-muted-foreground disabled:border-border disabled:opacity-100 disabled:transform-none',
    '[@media(pointer:coarse)]:min-h-11 [@media(pointer:coarse)]:min-w-11',
    buttonVariantClasses[variant],
    buttonSizeClasses[size],
    className,
  );
}
