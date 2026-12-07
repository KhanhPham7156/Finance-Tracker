import { ArrowLeftRight, HelpCircle, Keyboard } from 'lucide-react';
import { Button, Modal } from '@/components/ui';

export interface ShortcutsHelpModalProps {
  open: boolean;
  onClose: () => void;
}

const SHORTCUTS = [
  { keys: '/', description: 'Focus transaction search input' },
  { keys: 'N', description: 'Open Add Transaction modal (when not typing)' },
  { keys: '?', description: 'Open this Keyboard Shortcuts & Help dialog' },
  { keys: 'Esc', description: 'Close active modal, drawer, or blur search' },
  { keys: 'Ctrl+Z / ⌘Z', description: 'Undo recent deletion while Undo toast is visible' },
] as const;

export function ShortcutsHelpModal({ open, onClose }: ShortcutsHelpModalProps) {
  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Keyboard Shortcuts & Accounting Help"
      description="Navigate faster with keyboard controls and review how cashflow totals are calculated."
      size="md"
      footer={
        <Button variant="primary" size="sm" onClick={onClose}>
          Got it
        </Button>
      }
    >
      <div className="space-y-6">
        <section aria-labelledby="shortcuts-section-title">
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-foreground">
            <Keyboard className="size-4 text-accent" aria-hidden="true" />
            <h3 id="shortcuts-section-title">Keyboard Shortcuts</h3>
          </div>
          <ul className="divide-y divide-border rounded-md border border-border bg-background/50">
            {SHORTCUTS.map(({ keys, description }) => (
              <li
                key={keys}
                className="flex items-center justify-between gap-4 px-3.5 py-2.5 text-sm"
              >
                <span className="text-foreground">{description}</span>
                <kbd className="shrink-0 rounded-sm border border-input-border bg-card px-2 py-0.5 font-mono text-xs font-medium text-foreground">
                  {keys}
                </kbd>
              </li>
            ))}
          </ul>
        </section>

        <section
          aria-labelledby="accounting-notes-title"
          className="rounded-md border border-border bg-transfer-subtle/60 p-4"
        >
          <div className="mb-1.5 flex items-center gap-2 text-sm font-semibold text-transfer">
            <ArrowLeftRight className="size-4 shrink-0" aria-hidden="true" />
            <h3 id="accounting-notes-title">How Transfers Affect Totals</h3>
          </div>
          <p className="text-sm leading-relaxed text-foreground">
            Internal transfers between your own accounts move balances from one
            account to another without changing your net worth. They are excluded
            from monthly Income and Expense totals so spending and savings rate
            stay accurate.
          </p>
        </section>

        <div className="flex items-start gap-2 text-xs text-muted-foreground">
          <HelpCircle className="mt-0.5 size-3.5 shrink-0" aria-hidden="true" />
          <p>
            All monetary calculations use exact decimal arithmetic to prevent
            floating-point rounding drift.
          </p>
        </div>
      </div>
    </Modal>
  );
}
