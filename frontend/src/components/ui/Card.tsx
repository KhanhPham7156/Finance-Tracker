import type { ButtonHTMLAttributes, HTMLAttributes, Ref } from 'react';
import { cn } from '@/lib/cn';

export interface CardProps extends HTMLAttributes<HTMLDivElement> {
  active?: boolean;
  ref?: Ref<HTMLDivElement>;
}

export interface InteractiveCardProps
  extends ButtonHTMLAttributes<HTMLButtonElement> {
  active?: boolean;
  ref?: Ref<HTMLButtonElement>;
}

const baseCardClasses =
  'bg-card text-card-foreground border border-border rounded-md p-5 transition-[border-color,box-shadow,background-color] duration-200 ease-out';

const activeCardClasses =
  'border-accent ring-1 ring-accent bg-transfer-subtle/40';

export function Card({
  active = false,
  className,
  ref,
  ...props
}: CardProps) {
  return (
    <div
      ref={ref}
      className={cn(baseCardClasses, active && activeCardClasses, className)}
      {...props}
    />
  );
}

export function CardButton({
  active = false,
  type = 'button',
  className,
  ref,
  ...props
}: InteractiveCardProps) {
  return (
    <button
      ref={ref}
      type={type}
      aria-pressed={active}
      className={cn(
        baseCardClasses,
        'block w-full text-left cursor-pointer hover:border-accent hover:shadow-md',
        'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring',
        'disabled:cursor-not-allowed disabled:opacity-60',
        active && activeCardClasses,
        className,
      )}
      {...props}
    />
  );
}

export function CardHeader({
  className,
  ...props
}: HTMLAttributes<HTMLDivElement>) {
  return (
    <div
      className={cn('flex items-start justify-between gap-3 mb-3', className)}
      {...props}
    />
  );
}

export function CardTitle({
  className,
  ...props
}: HTMLAttributes<HTMLHeadingElement>) {
  return (
    <h3
      className={cn('text-lg font-semibold text-card-foreground leading-snug', className)}
      {...props}
    />
  );
}

export function CardDescription({
  className,
  ...props
}: HTMLAttributes<HTMLParagraphElement>) {
  return (
    <p className={cn('text-sm text-muted-foreground', className)} {...props} />
  );
}
