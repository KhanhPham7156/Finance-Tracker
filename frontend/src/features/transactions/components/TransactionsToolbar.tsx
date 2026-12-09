import { useEffect, useState, type RefObject } from 'react';
import {
  Download,
  Plus,
  Search,
  SlidersHorizontal,
  Trash2,
  X,
} from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import type { Account, Category, CategoryType } from '@/types/domain';
import {
  buildActiveFilterChips,
  flattenCategories,
  type ActiveFilterChip,
  type TransactionFilterState,
} from '../utils/transactionFilters';

export interface TransactionsToolbarProps {
  filters: TransactionFilterState;
  accounts: readonly Account[];
  categories: readonly Category[];
  selectedCount: number;
  isDeletingSelection?: boolean;
  hasTransactionsToExport: boolean;
  searchInputRef: RefObject<HTMLInputElement | null>;
  onFilterChange: (patch: Partial<TransactionFilterState>) => void;
  onClearFilterKey: (key: ActiveFilterChip['key']) => void;
  onClearAllFilters: () => void;
  onClearSelection: () => void;
  onDeleteSelected: () => void;
  onExportCsv: () => void;
  onAddTransaction: () => void;
}

export function TransactionsToolbar({
  filters,
  accounts,
  categories,
  selectedCount,
  isDeletingSelection = false,
  hasTransactionsToExport,
  searchInputRef,
  onFilterChange,
  onClearFilterKey,
  onClearAllFilters,
  onClearSelection,
  onDeleteSelected,
  onExportCsv,
  onAddTransaction,
}: TransactionsToolbarProps) {
  const [searchDraft, setSearchDraft] = useState(filters.search);
  const [showMoreFilters, setShowMoreFilters] = useState(() =>
    Boolean(
      filters.startDate ||
        filters.endDate ||
        filters.minAmount ||
        filters.maxAmount,
    ),
  );

  // Sync draft when URL search param changes externally (e.g. Clear Filters)
  useEffect(() => {
    setSearchDraft(filters.search);
  }, [filters.search]);

  // Debounce search input -> URL search params
  useEffect(() => {
    if (searchDraft === filters.search) return;
    const timer = window.setTimeout(() => {
      onFilterChange({ search: searchDraft, page: 0 });
    }, 250);
    return () => window.clearTimeout(timer);
  }, [searchDraft, filters.search, onFilterChange]);

  const flatCategories = flattenCategories(categories, filters.type);
  const chips = buildActiveFilterChips(filters, accounts, categories);
  const advancedFilterCount = [
    filters.startDate,
    filters.endDate,
    filters.minAmount,
    filters.maxAmount,
  ].filter(Boolean).length;

  return (
    <section
      aria-label="Transaction filters and actions"
      className="space-y-3 rounded-lg border border-border bg-card p-4 shadow-xs"
    >
      {/* Top Row: Search + Primary Actions */}
      <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div className="relative flex-1 lg:max-w-md">
          <Input
            ref={searchInputRef}
            type="search"
            value={searchDraft}
            onChange={(event) => setSearchDraft(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === 'Escape') {
                event.currentTarget.blur();
              }
            }}
            placeholder="Search merchant, notes..."
            aria-label="Search transactions"
            leftSlot={<Search />}
            rightSlot={
              searchDraft ? (
                <button
                  type="button"
                  onClick={() => {
                    setSearchDraft('');
                    onFilterChange({ search: '', page: 0 });
                  }}
                  aria-label="Clear search"
                  className="inline-flex min-h-11 min-w-11 -mr-2 items-center justify-center rounded-sm text-muted-foreground hover:bg-muted hover:text-foreground cursor-pointer focus-visible:outline-2 focus-visible:outline-ring sm:mr-0 sm:size-7 sm:min-h-7 sm:min-w-7"
                >
                  <X className="size-3.5" />
                </button>
              ) : (
                <kbd className="hidden sm:inline-flex items-center rounded-sm border border-input-border bg-muted px-1.5 py-0.5 font-mono text-[11px] font-medium text-muted-foreground">
                  /
                </kbd>
              )
            }
          />
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {selectedCount > 0 && (
            <>
              <Button
                variant="ghost"
                size="sm"
                onClick={onClearSelection}
                className="hidden sm:inline-flex"
              >
                Clear Selection
              </Button>
              <Button
                variant="destructive"
                size="sm"
                loading={isDeletingSelection}
                leftIcon={<Trash2 className="size-4" />}
                onClick={onDeleteSelected}
                className="hidden sm:inline-flex"
              >
                Delete Selected ({selectedCount})
              </Button>
            </>
          )}

          <Button
            variant="secondary"
            size="sm"
            disabled={!hasTransactionsToExport}
            leftIcon={<Download className="size-4" />}
            onClick={onExportCsv}
          >
            Export CSV
          </Button>

          <Button
            variant="primary"
            size="md"
            kbd="N"
            leftIcon={<Plus className="size-4" />}
            onClick={onAddTransaction}
          >
            Add Transaction
          </Button>
        </div>
      </div>

      {/* Primary Filter Row: Type, Always-Accessible Category (F2), Account, More Filters */}
      <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-4">
        <Select
          aria-label="Filter by transaction type"
          value={filters.type}
          onChange={(event) => {
            const nextType = event.target.value as CategoryType | '';
            onFilterChange({
              type: nextType,
              categoryId: null,
              page: 0,
            });
          }}
          options={[
            { value: '', label: 'All Types' },
            { value: 'EXPENSE', label: 'Expense' },
            { value: 'INCOME', label: 'Income' },
          ]}
        />

        <Select
          aria-label="Filter by category"
          value={filters.categoryId !== null ? String(filters.categoryId) : ''}
          onChange={(event) => {
            const raw = event.target.value;
            onFilterChange({
              categoryId: raw ? Number(raw) : null,
              page: 0,
            });
          }}
          options={[
            { value: '', label: 'All Categories' },
            ...flatCategories.map((cat) => ({
              value: String(cat.id),
              label: cat.label,
            })),
          ]}
        />

        <Select
          aria-label="Filter by account"
          value={filters.accountId !== null ? String(filters.accountId) : ''}
          onChange={(event) => {
            const raw = event.target.value;
            onFilterChange({
              accountId: raw ? Number(raw) : null,
              page: 0,
            });
          }}
          options={[
            { value: '', label: 'All Accounts' },
            ...accounts.map((acc) => ({
              value: String(acc.id),
              label: acc.name,
            })),
          ]}
        />

        <Button
          variant={showMoreFilters || advancedFilterCount > 0 ? 'navy' : 'secondary'}
          size="md"
          aria-expanded={showMoreFilters}
          aria-controls="transactions-advanced-filters"
          leftIcon={<SlidersHorizontal className="size-4" />}
          onClick={() => setShowMoreFilters((prev) => !prev)}
          className="w-full justify-center"
        >
          More Filters
          {advancedFilterCount > 0 ? ` (${advancedFilterCount})` : ''}
        </Button>
      </div>

      {/* Collapsible Advanced Filters: Date Range & Amount Range */}
      {showMoreFilters && (
        <div
          id="transactions-advanced-filters"
          className="grid grid-cols-1 gap-3 border-t border-border pt-3 sm:grid-cols-2 lg:grid-cols-4"
        >
          <Input
            type="date"
            label="Start Date"
            value={filters.startDate}
            onChange={(event) =>
              onFilterChange({ startDate: event.target.value, page: 0 })
            }
          />
          <Input
            type="date"
            label="End Date"
            value={filters.endDate}
            onChange={(event) =>
              onFilterChange({ endDate: event.target.value, page: 0 })
            }
          />
          <Input
            type="number"
            inputMode="decimal"
            min="0"
            step="0.01"
            label="Min Amount"
            placeholder="0.00"
            value={filters.minAmount}
            onChange={(event) =>
              onFilterChange({ minAmount: event.target.value, page: 0 })
            }
          />
          <Input
            type="number"
            inputMode="decimal"
            min="0"
            step="0.01"
            label="Max Amount"
            placeholder="0.00"
            value={filters.maxAmount}
            onChange={(event) =>
              onFilterChange({ maxAmount: event.target.value, page: 0 })
            }
          />
        </div>
      )}

      {/* Active Filter Chips */}
      {chips.length > 0 && (
        <div
          className="flex flex-wrap items-center gap-2 border-t border-border pt-3"
          aria-label="Active filters"
        >
          {chips.map((chip) => (
            <button
              key={chip.key}
              type="button"
              onClick={() => onClearFilterKey(chip.key)}
              className="inline-flex min-h-11 sm:min-h-8 items-center gap-1.5 rounded-sm border border-border bg-muted px-2.5 py-1 text-xs font-medium text-foreground hover:border-accent hover:bg-card cursor-pointer focus-visible:outline-2 focus-visible:outline-ring"
              aria-label={`Remove filter ${chip.label}`}
            >
              <span>{chip.label}</span>
              <X className="size-3.5 text-muted-foreground" aria-hidden="true" />
            </button>
          ))}
          <Button
            variant="ghost"
            size="sm"
            onClick={onClearAllFilters}
          >
            Clear Filters
          </Button>
        </div>
      )}
    </section>
  );
}
