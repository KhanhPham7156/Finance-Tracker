import { create } from 'zustand';

export type ToastVariant = 'info' | 'success' | 'warning' | 'error';

export const DEFAULT_TOAST_DURATION_MS = 3500;
export const DEFAULT_UNDO_DURATION_MS = 9000;

export interface ToastItem {
  id: string;
  message: string;
  variant: ToastVariant;
  durationMs: number;
}

export interface UndoToastItem {
  id: string;
  message: string;
  durationMs: number;
  remainingMs: number;
  startedAt: number;
  paused: boolean;
  onUndo: () => void | Promise<void>;
}

export interface ShowToastOptions {
  message: string;
  variant?: ToastVariant;
  durationMs?: number;
}

export interface ShowUndoToastOptions {
  message: string;
  onUndo: () => void | Promise<void>;
  durationMs?: number;
}

interface ToastState {
  toasts: ToastItem[];
  undoToast: UndoToastItem | null;
  showToast: (options: ShowToastOptions) => string;
  dismissToast: (id: string) => void;
  showUndoToast: (options: ShowUndoToastOptions) => string;
  dismissUndoToast: () => void;
  pauseUndoTimer: () => void;
  resumeUndoTimer: () => void;
  triggerUndo: () => boolean;
  clearAll: () => void;
}

let idCounter = 0;
const routineTimers = new Map<string, ReturnType<typeof setTimeout>>();
let undoTimer: ReturnType<typeof setTimeout> | null = null;

function nextToastId(prefix: string): string {
  idCounter += 1;
  return `${prefix}-${Date.now()}-${idCounter}`;
}

function clearRoutineTimer(id: string): void {
  const timer = routineTimers.get(id);
  if (timer !== undefined) {
    clearTimeout(timer);
    routineTimers.delete(id);
  }
}

function clearUndoTimer(): void {
  if (undoTimer !== null) {
    clearTimeout(undoTimer);
    undoTimer = null;
  }
}

export const useToastStore = create<ToastState>((set, get) => ({
  toasts: [],
  undoToast: null,

  showToast: ({ message, variant = 'info', durationMs = DEFAULT_TOAST_DURATION_MS }) => {
    const id = nextToastId('toast');
    const item: ToastItem = { id, message, variant, durationMs };

    set((state) => ({
      toasts: [...state.toasts.slice(-4), item],
    }));

    if (durationMs > 0) {
      const timer = setTimeout(() => {
        get().dismissToast(id);
      }, durationMs);
      routineTimers.set(id, timer);
    }

    return id;
  },

  dismissToast: (id) => {
    clearRoutineTimer(id);
    set((state) => ({
      toasts: state.toasts.filter((toast) => toast.id !== id),
    }));
  },

  showUndoToast: ({ message, onUndo, durationMs = DEFAULT_UNDO_DURATION_MS }) => {
    clearUndoTimer();
    const id = nextToastId('undo');
    const startedAt = Date.now();

    const item: UndoToastItem = {
      id,
      message,
      durationMs,
      remainingMs: durationMs,
      startedAt,
      paused: false,
      onUndo,
    };

    set({ undoToast: item });

    if (durationMs > 0) {
      undoTimer = setTimeout(() => {
        get().dismissUndoToast();
      }, durationMs);
    }

    return id;
  },

  dismissUndoToast: () => {
    clearUndoTimer();
    set({ undoToast: null });
  },

  pauseUndoTimer: () => {
    const current = get().undoToast;
    if (!current || current.paused) {
      return;
    }

    clearUndoTimer();
    const elapsed = Math.max(0, Date.now() - current.startedAt);
    const remainingMs = Math.max(0, current.remainingMs - elapsed);

    set({
      undoToast: {
        ...current,
        paused: true,
        remainingMs,
      },
    });
  },

  resumeUndoTimer: () => {
    const current = get().undoToast;
    if (!current || !current.paused) {
      return;
    }

    if (current.remainingMs <= 0) {
      get().dismissUndoToast();
      return;
    }

    const startedAt = Date.now();
    set({
      undoToast: {
        ...current,
        paused: false,
        startedAt,
      },
    });

    undoTimer = setTimeout(() => {
      get().dismissUndoToast();
    }, current.remainingMs);
  },

  triggerUndo: () => {
    const current = get().undoToast;
    if (!current) {
      return false;
    }

    const callback = current.onUndo;
    get().dismissUndoToast();
    void callback();
    return true;
  },

  clearAll: () => {
    for (const id of routineTimers.keys()) {
      clearRoutineTimer(id);
    }
    clearUndoTimer();
    set({ toasts: [], undoToast: null });
  },
}));
