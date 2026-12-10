import { cn } from '@/lib/cn';

export interface ValenceLogoProps {
  className?: string;
}

/**
 * Valence brand mark: nested geometric V chevrons representing value and balance.
 */
export function ValenceLogo({ className }: ValenceLogoProps) {
  return (
    <svg
      viewBox="0 0 32 32"
      fill="none"
      className={cn('size-5', className)}
      aria-hidden="true"
    >
      <path
        d="M7.5 9.5L16 23.5L24.5 9.5"
        stroke="currentColor"
        strokeWidth="2.4"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M11.5 9.5L16 17L20.5 9.5"
        stroke="#93C5FD"
        strokeWidth="2.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}
