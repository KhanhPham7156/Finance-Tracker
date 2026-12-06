import { useId, type InputHTMLAttributes, type ReactNode, type Ref } from 'react';
import { cn } from '@/lib/cn';

export interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  label?: string;
  error?: string;
  hint?: string;
  leftSlot?: ReactNode;
  rightSlot?: ReactNode;
  wrapperClassName?: string;
  ref?: Ref<HTMLInputElement>;
}

export function Input({
  id,
  label,
  error,
  hint,
  leftSlot,
  rightSlot,
  wrapperClassName,
  className,
  'aria-invalid': ariaInvalid,
  'aria-describedby': ariaDescribedBy,
  ref,
  ...props
}: InputProps) {
  const generatedId = useId();
  const inputId = id ?? generatedId;
  const errorId = error ? `${inputId}-error` : undefined;
  const hintId = hint ? `${inputId}-hint` : undefined;

  const describedBy =
    [ariaDescribedBy, errorId, hintId].filter(Boolean).join(' ') || undefined;
  const isInvalid = Boolean(error) || ariaInvalid === true || ariaInvalid === 'true';

  return (
    <div className={cn('w-full', wrapperClassName)}>
      {label && (
        <label
          htmlFor={inputId}
          className="mb-1.5 block text-sm font-medium text-foreground"
        >
          {label}
          {props.required && (
            <span className="ml-0.5 text-expense" aria-hidden="true">
              *
            </span>
          )}
        </label>
      )}
      <div className="relative flex items-center">
        {leftSlot && (
          <div className="pointer-events-none absolute left-3 inline-flex items-center text-muted-foreground [&>svg]:size-4">
            {leftSlot}
          </div>
        )}
        <input
          ref={ref}
          id={inputId}
          aria-invalid={isInvalid || undefined}
          aria-describedby={describedBy}
          className={cn(
            'w-full min-w-0 min-h-11 sm:min-h-10 rounded-lg border border-input-border bg-card px-3.5 py-2 text-base sm:text-[15px] text-foreground placeholder:text-muted-foreground',
            'transition-[border-color,box-shadow] duration-180 ease-out',
            'focus-visible:border-ring focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring',
            'disabled:cursor-not-allowed disabled:bg-muted disabled:text-muted-foreground',
            isInvalid && 'border-destructive focus-visible:border-destructive',
            leftSlot ? 'pl-9' : undefined,
            rightSlot ? 'pr-9' : undefined,
            className,
          )}
          {...props}
        />
        {rightSlot && (
          <div className="absolute right-2.5 inline-flex items-center">
            {rightSlot}
          </div>
        )}
      </div>
      {error && (
        <p id={errorId} role="alert" className="field-error mt-1 text-xs text-expense">
          {error}
        </p>
      )}
      {hint && (
        <p id={hintId} className="field-hint mt-1 text-xs text-muted-foreground">
          {hint}
        </p>
      )}
    </div>
  );
}
