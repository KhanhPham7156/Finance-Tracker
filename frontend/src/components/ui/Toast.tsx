import { useEffect } from 'react';
import {
  AlertCircle,
  AlertTriangle,
  CheckCircle2,
  Info,
  RotateCcw,
  X,
} from 'lucide-react';
import { cn } from '@/lib/cn';
import { useToastStore, type ToastVariant } from '@/stores/toastStore';
import { Button } from './Button';

const variantStyles: Record<ToastVariant, string> = {
  info: 'border-border bg-card text-card-foreground',
  success: 'border-income/40 bg-card text-card-foreground',
  warning: 'border-warning/40 bg-card text-card-foreground',
  error: 'border-expense/40 bg-card text-card-foreground',
};

const variantIconStyles: Record<ToastVariant, string> = {
  info: 'text-transfer',
  success: 'text-income',
  warning: 'text-warning',
  error: 'text-expense',
};

function ToastIcon({ variant }: { variant: ToastVariant }) {
  const iconClass = cn('size-4 shrink-0', variantIconStyles[variant]);
  switch (variant) {
    case 'success':
      return <CheckCircle2 className={iconClass} aria-hidden="true" />;
    case 'warning':
      return <AlertTriangle className={iconClass} aria-hidden="true" />;
    case 'error':
      return <AlertCircle className={iconClass} aria-hidden="true" />;
    case 'info':
    default:
      return <Info className={iconClass} aria-hidden="true" />;
  }
}

function isEditableElement(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) {
    return false;
  }
  const tagName = target.tagName;
  return (
    tagName === 'INPUT' ||
    tagName === 'TEXTAREA' ||
    tagName === 'SELECT' ||
    target.isContentEditable
  );
}

export function ToastViewport() {
  const toasts = useToastStore((state) => state.toasts);
  const undoToast = useToastStore((state) => state.undoToast);
  const dismissToast = useToastStore((state) => state.dismissToast);
  const dismissUndoToast = useToastStore((state) => state.dismissUndoToast);
  const pauseUndoTimer = useToastStore((state) => state.pauseUndoTimer);
  const resumeUndoTimer = useToastStore((state) => state.resumeUndoTimer);
  const triggerUndo = useToastStore((state) => state.triggerUndo);

  useEffect(() => {
    if (!undoToast) return;

    const handleKeyDown = (event: KeyboardEvent) => {
      if (isEditableElement(event.target)) {
        return;
      }
      if ((event.ctrlKey || event.metaKey) && !event.shiftKey && event.key.toLowerCase() === 'z') {
        event.preventDefault();
        triggerUndo();
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => {
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [undoToast, triggerUndo]);

  if (toasts.length === 0 && !undoToast) {
    return null;
  }

  return (
    <div
      aria-label="Notifications"
      className="pointer-events-none fixed top-20 right-4 z-50 flex w-[calc(100vw-2rem)] max-w-sm flex-col gap-2.5 sm:top-auto sm:bottom-4"
    >
      {toasts.map((toast) => (
        <div
          key={toast.id}
          role={toast.variant === 'error' ? 'alert' : 'status'}
          aria-live={toast.variant === 'error' ? 'assertive' : 'polite'}
          className={cn(
            'pointer-events-auto flex items-center justify-between gap-3 rounded-md border px-4 py-3 text-sm shadow-lg',
            variantStyles[toast.variant],
          )}
        >
          <div className="flex min-w-0 items-center gap-2.5">
            <ToastIcon variant={toast.variant} />
            <span className="break-words line-clamp-3 font-medium">{toast.message}</span>
          </div>
          <Button
            variant="ghost"
            size="icon"
            onClick={() => dismissToast(toast.id)}
            aria-label="Dismiss notification"
            className="min-h-11 min-w-11 shrink-0 p-1 sm:size-8 sm:min-h-8 sm:min-w-8"
          >
            <X className="size-3.5" />
          </Button>
        </div>
      ))}

      {undoToast && (
        <div
          role="status"
          aria-live="polite"
          onMouseEnter={pauseUndoTimer}
          onMouseLeave={resumeUndoTimer}
          onFocus={pauseUndoTimer}
          onBlur={(event) => {
            if (!event.currentTarget.contains(event.relatedTarget)) {
              resumeUndoTimer();
            }
          }}
          className="pointer-events-auto flex items-center justify-between gap-3 rounded-md border border-primary/20 bg-primary px-4 py-3 text-sm text-on-primary shadow-lg"
        >
          <span className="min-w-0 break-words line-clamp-3 font-medium">{undoToast.message}</span>
          <div className="flex shrink-0 items-center gap-1.5">
            <Button
              variant="secondary"
              size="sm"
              onClick={triggerUndo}
              leftIcon={<RotateCcw />}
              kbd="Ctrl+Z"
              className="border-on-primary/30 bg-on-primary/10 text-on-primary hover:enabled:bg-on-primary/20"
            >
              Undo
            </Button>
            <Button
              variant="ghost"
              size="icon"
              onClick={dismissUndoToast}
              aria-label="Dismiss undo notification"
              className="min-h-11 min-w-11 p-1 text-on-primary/80 hover:enabled:bg-on-primary/15 hover:enabled:text-on-primary sm:size-8 sm:min-h-8 sm:min-w-8"
            >
              <X className="size-3.5" />
            </Button>
          </div>
        </div>
      )}
    </div>
  );
}
