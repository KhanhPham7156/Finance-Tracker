import { useId, type Ref, type SelectHTMLAttributes } from 'react';
import { ChevronDown } from 'lucide-react';
import { cn } from '@/lib/cn';

export interface SelectOption {
  value: string;
  label: string;
  disabled?: boolean;
}

export interface SelectProps extends SelectHTMLAttributes<HTMLSelectElement> {
  label?: string;
  error?: string;
  hint?: string;
  options?: SelectOption[];
  placeholder?: string;
  wrapperClassName?: string;
  ref?: Ref<HTMLSelectElement>;
}

export function Select({
  id,
  label,
  error,
  hint,
  options,
  placeholder,
  wrapperClassName,
  className,
  children,
  'aria-invalid': ariaInvalid,
  'aria-describedby': ariaDescribedBy,
  ref,
  ...props
}: SelectProps) {
  const generatedId = useId();
  const selectId = id ?? generatedId;
  const errorId = error ? `${selectId}-error` : undefined;
  const hintId = hint ? `${selectId}-hint` : undefined;

  const describedBy =
    [ariaDescribedBy, errorId, hintId].filter(Boolean).join(' ') || undefined;
  const isInvalid = Boolean(error) || ariaInvalid === true || ariaInvalid === 'true';

  return (
    <div className={cn('w-full', wrapperClassName)}>
      {label && (
        <label
          htmlFor={selectId}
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
      <div className="relative">
        <select
          ref={ref}
          id={selectId}
          aria-invalid={isInvalid || undefined}
          aria-describedby={describedBy}
          className={cn(
            'w-full min-w-0 min-h-11 sm:min-h-10 appearance-none rounded-lg border border-input-border bg-card py-2 pl-3.5 pr-9 text-base sm:text-[15px] text-foreground cursor-pointer',
            'transition-[border-color,box-shadow] duration-180 ease-out',
            'focus-visible:border-ring focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring',
            'disabled:cursor-not-allowed disabled:bg-muted disabled:text-muted-foreground',
            isInvalid && 'border-destructive focus-visible:border-destructive',
            className,
          )}
          {...props}
        >
          {placeholder !== undefined && (
            <option value="">{placeholder}</option>
          )}
          {options
            ? options.map((opt) => (
                <option key={opt.value} value={opt.value} disabled={opt.disabled}>
                  {opt.label}
                </option>
              ))
            : children}
        </select>
        <ChevronDown
          className="pointer-events-none absolute right-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground"
          aria-hidden="true"
        />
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
