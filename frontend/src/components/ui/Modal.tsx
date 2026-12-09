import {
  useCallback,
  useEffect,
  useId,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import { createPortal } from 'react-dom';
import { AlertTriangle, X } from 'lucide-react';
import { cn } from '@/lib/cn';
import { Button } from './Button';

export interface ModalProps {
  open: boolean;
  onClose: () => void;
  title: string;
  description?: string;
  isDirty?: boolean;
  size?: 'sm' | 'md' | 'lg';
  footer?: ReactNode | ((helpers: { requestClose: () => void }) => ReactNode);
  children: ReactNode;
  className?: string;
}

const sizeClasses = {
  sm: 'max-w-md',
  md: 'max-w-lg',
  lg: 'max-w-2xl',
};

const FOCUSABLE_SELECTOR = [
  'a[href]',
  'button:not([disabled])',
  'input:not([disabled]):not([type="hidden"])',
  'select:not([disabled])',
  'textarea:not([disabled])',
  '[tabindex]:not([tabindex="-1"])',
].join(', ');

let openModalCount = 0;

function lockBackground(lock: boolean): void {
  const root = document.getElementById('root');
  if (lock) {
    openModalCount += 1;
    if (openModalCount === 1) {
      if (root) {
        root.setAttribute('inert', '');
      }
      document.body.style.overflow = 'hidden';
    }
  } else {
    openModalCount = Math.max(0, openModalCount - 1);
    if (openModalCount === 0) {
      if (root) {
        root.removeAttribute('inert');
      }
      document.body.style.overflow = '';
    }
  }
}

function isElementVisible(el: HTMLElement): boolean {
  return el.isConnected && el.getClientRects().length > 0;
}

export function Modal({
  open,
  onClose,
  title,
  description,
  isDirty = false,
  size = 'md',
  footer,
  children,
  className,
}: ModalProps) {
  const titleId = useId();
  const descriptionId = useId();
  const panelRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLElement | null>(null);
  const [showDirtyGuard, setShowDirtyGuard] = useState(false);

  const handleCloseAttempt = useCallback(() => {
    if (isDirty && !showDirtyGuard) {
      setShowDirtyGuard(true);
      return;
    }
    setShowDirtyGuard(false);
    onClose();
  }, [isDirty, showDirtyGuard, onClose]);

  const handleDiscard = useCallback(() => {
    setShowDirtyGuard(false);
    onClose();
  }, [onClose]);

  useEffect(() => {
    if (!open) {
      setShowDirtyGuard(false);
      return;
    }

    const active = document.activeElement;
    triggerRef.current = active instanceof HTMLElement ? active : null;
    lockBackground(true);

    const frame = requestAnimationFrame(() => {
      const panel = panelRef.current;
      if (!panel) return;
      const focusables = panel.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR);
      const firstFocusable = focusables[0];
      if (firstFocusable) {
        firstFocusable.focus();
      } else {
        panel.focus();
      }
    });

    return () => {
      cancelAnimationFrame(frame);
      lockBackground(false);
      const trigger = triggerRef.current;
      if (trigger && isElementVisible(trigger)) {
        trigger.focus();
      }
      triggerRef.current = null;
    };
  }, [open]);

  useEffect(() => {
    if (!open) return;

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        event.stopPropagation();
        if (isDirty && !showDirtyGuard) {
          setShowDirtyGuard(true);
        } else {
          // Second Esc while dirtyGuard is visible exits cleanly (F10).
          setShowDirtyGuard(false);
          onClose();
        }
        return;
      }

      if (event.key !== 'Tab') return;
      const panel = panelRef.current;
      if (!panel) return;

      const focusables = Array.from(
        panel.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR),
      ).filter((el) => isElementVisible(el));

      if (focusables.length === 0) {
        event.preventDefault();
        panel.focus();
        return;
      }

      const first = focusables[0];
      const last = focusables[focusables.length - 1];
      const activeElement = document.activeElement;

      if (event.shiftKey) {
        if (activeElement === first || !panel.contains(activeElement)) {
          event.preventDefault();
          last.focus();
        }
      } else if (activeElement === last || !panel.contains(activeElement)) {
        event.preventDefault();
        first.focus();
      }
    };

    document.addEventListener('keydown', handleKeyDown, true);
    return () => {
      document.removeEventListener('keydown', handleKeyDown, true);
    };
  }, [open, isDirty, showDirtyGuard, onClose]);

  if (!open || typeof document === 'undefined') {
    return null;
  }

  return createPortal(
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-backdrop p-4 backdrop-blur-[4px]"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) {
          handleCloseAttempt();
        }
      }}
    >
      <div
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        aria-describedby={description ? descriptionId : undefined}
        tabIndex={-1}
        className={cn(
          'relative flex max-h-[90vh] w-full flex-col rounded-xl border border-border bg-card text-card-foreground shadow-xl outline-none',
          sizeClasses[size],
          className,
        )}
      >
        <div className="flex items-start justify-between gap-4 border-b border-border px-6 py-4">
          <div className="min-w-0">
            <h2
              id={titleId}
              className="text-lg font-semibold leading-snug text-card-foreground"
            >
              {title}
            </h2>
            {description && (
              <p
                id={descriptionId}
                className="mt-1 text-sm text-muted-foreground"
              >
                {description}
              </p>
            )}
          </div>
          <Button
            variant="ghost"
            size="icon"
            onClick={handleCloseAttempt}
            aria-label="Close modal"
            className="-mr-2 -mt-1 shrink-0"
          >
            <X className="size-4" />
          </Button>
        </div>

        {showDirtyGuard && (
          <div
            role="alert"
            className="mx-6 mt-4 flex flex-wrap items-center justify-between gap-3 rounded-md border border-warning bg-warning-subtle px-4 py-3 text-sm text-warning"
          >
            <div className="flex items-center gap-2 font-medium">
              <AlertTriangle className="size-4 shrink-0" aria-hidden="true" />
              <span>You have unsaved changes. Press Esc again or discard to close.</span>
            </div>
            <div className="flex items-center gap-2">
              <Button
                variant="secondary"
                size="sm"
                onClick={() => setShowDirtyGuard(false)}
              >
                Keep Editing
              </Button>
              <Button
                variant="destructive"
                size="sm"
                onClick={handleDiscard}
              >
                Discard
              </Button>
            </div>
          </div>
        )}

        <div className="overflow-y-auto px-6 py-5">{children}</div>

        {footer && (
          <div className="flex flex-wrap items-center justify-end gap-2.5 border-t border-border px-6 py-4">
            {typeof footer === 'function'
              ? footer({ requestClose: handleCloseAttempt })
              : footer}
          </div>
        )}
      </div>
    </div>,
    document.body,
  );
}
