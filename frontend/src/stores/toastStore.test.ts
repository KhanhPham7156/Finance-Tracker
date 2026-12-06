import assert from 'node:assert/strict';
import { afterEach, beforeEach, describe, it } from 'node:test';

import {
  DEFAULT_TOAST_DURATION_MS,
  DEFAULT_UNDO_DURATION_MS,
  useToastStore,
} from './toastStore.ts';

describe('toastStore', () => {
  beforeEach(() => {
    useToastStore.getState().clearAll();
  });

  afterEach(() => {
    useToastStore.getState().clearAll();
  });

  it('adds routine toast with default 3.5s duration and dismisses it on request', () => {
    const id = useToastStore.getState().showToast({
      message: 'Transaction saved',
      variant: 'success',
    });

    const { toasts } = useToastStore.getState();
    assert.equal(toasts.length, 1);
    assert.equal(toasts[0]?.id, id);
    assert.equal(toasts[0]?.message, 'Transaction saved');
    assert.equal(toasts[0]?.variant, 'success');
    assert.equal(toasts[0]?.durationMs, DEFAULT_TOAST_DURATION_MS);
    assert.equal(DEFAULT_TOAST_DURATION_MS, 3500);

    useToastStore.getState().dismissToast(id);
    assert.equal(useToastStore.getState().toasts.length, 0);
  });

  it('keeps routine info toasts decoupled from the deletion Undo toast', () => {
    let undone = false;
    useToastStore.getState().showUndoToast({
      message: 'Deleted 2 transactions',
      onUndo: () => {
        undone = true;
      },
    });

    useToastStore.getState().showToast({
      message: 'Filters cleared',
      variant: 'info',
    });

    const state = useToastStore.getState();
    assert.equal(state.toasts.length, 1);
    assert.equal(state.undoToast?.message, 'Deleted 2 transactions');
    assert.equal(state.undoToast?.durationMs, DEFAULT_UNDO_DURATION_MS);
    assert.equal(DEFAULT_UNDO_DURATION_MS, 9000);
    assert.equal(undone, false);
  });

  it('executes onUndo and clears undoToast when triggerUndo is called', () => {
    let undoCalls = 0;
    useToastStore.getState().showUndoToast({
      message: 'Deleted account',
      onUndo: () => {
        undoCalls += 1;
      },
    });

    const handled = useToastStore.getState().triggerUndo();
    assert.equal(handled, true);
    assert.equal(undoCalls, 1);
    assert.equal(useToastStore.getState().undoToast, null);

    // Calling triggerUndo again when no undo toast is active is a safe no-op
    assert.equal(useToastStore.getState().triggerUndo(), false);
    assert.equal(undoCalls, 1);
  });

  it('pauses and resumes Undo toast countdown cleanly', () => {
    useToastStore.getState().showUndoToast({
      message: 'Deleted budget',
      durationMs: 9000,
      onUndo: () => {},
    });

    useToastStore.getState().pauseUndoTimer();
    const paused = useToastStore.getState().undoToast;
    assert.ok(paused);
    assert.equal(paused.paused, true);
    assert.ok(paused.remainingMs > 0 && paused.remainingMs <= 9000);

    useToastStore.getState().resumeUndoTimer();
    const resumed = useToastStore.getState().undoToast;
    assert.ok(resumed);
    assert.equal(resumed.paused, false);
  });

  it('auto-dismisses routine toast after durationMs', async () => {
    useToastStore.getState().showToast({
      message: 'Quick notice',
      durationMs: 30,
    });

    assert.equal(useToastStore.getState().toasts.length, 1);
    await new Promise((resolve) => setTimeout(resolve, 60));
    assert.equal(useToastStore.getState().toasts.length, 0);
  });

  it('does not auto-dismiss Undo toast while paused', async () => {
    useToastStore.getState().showUndoToast({
      message: 'Deleted item',
      durationMs: 40,
      onUndo: () => {},
    });

    useToastStore.getState().pauseUndoTimer();
    await new Promise((resolve) => setTimeout(resolve, 70));
    assert.ok(useToastStore.getState().undoToast);

    useToastStore.getState().resumeUndoTimer();
    await new Promise((resolve) => setTimeout(resolve, 80));
    assert.equal(useToastStore.getState().undoToast, null);
  });
});
