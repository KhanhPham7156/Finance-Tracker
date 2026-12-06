import { ChevronLeft, ChevronRight } from 'lucide-react';
import { cn } from '@/lib/cn';
import { Button } from './Button';
import { Select } from './Select';
import { getPaginationSummary } from './paginationUtils';

export interface PaginationProps {
  page: number;
  totalPages: number;
  pageSize: number;
  totalElements?: number;
  pageSizeOptions?: number[];
  onPageChange: (nextPage: number) => void;
  onPageSizeChange?: (nextPageSize: number) => void;
  disabled?: boolean;
  className?: string;
}

const DEFAULT_PAGE_SIZE_OPTIONS = [10, 20, 50];

export function Pagination({
  page,
  totalPages,
  pageSize,
  totalElements,
  pageSizeOptions = DEFAULT_PAGE_SIZE_OPTIONS,
  onPageChange,
  onPageSizeChange,
  disabled = false,
  className,
}: PaginationProps) {
  const {
    currentPageDisplay,
    totalPagesDisplay,
    canPrevious,
    canNext,
    startItem,
    endItem,
  } = getPaginationSummary({ page, pageSize, totalPages, totalElements });

  return (
    <nav
      aria-label="Pagination"
      className={cn(
        'flex flex-wrap items-center justify-between gap-3 pt-4 text-sm text-muted-foreground',
        className,
      )}
    >
      <div className="flex items-center gap-3">
        {totalElements !== undefined && (
          <span className="mono-num text-xs sm:text-sm">
            {totalElements > 0
              ? `Showing ${startItem}–${endItem} of ${totalElements}`
              : 'Showing 0 results'}
          </span>
        )}
        {onPageSizeChange && (
          <div className="flex items-center gap-2">
            <span className="text-xs text-muted-foreground">Rows</span>
            <Select
              aria-label="Rows per page"
              value={String(pageSize)}
              disabled={disabled}
              onChange={(event) => onPageSizeChange(Number(event.target.value))}
              wrapperClassName="w-20"
              className="min-h-11 sm:min-h-8 py-1 pl-2.5 pr-7 text-xs sm:text-xs"
              options={pageSizeOptions.map((size) => ({
                value: String(size),
                label: String(size),
              }))}
            />
          </div>
        )}
      </div>

      <div className="flex items-center gap-2">
        <Button
          variant="secondary"
          size="sm"
          disabled={disabled || !canPrevious}
          onClick={() => onPageChange(page - 1)}
          leftIcon={<ChevronLeft />}
          aria-label="Previous page"
        >
          Previous
        </Button>
        <span className="mono-num px-2 text-xs sm:text-sm text-foreground" aria-live="polite">
          Page {currentPageDisplay} of {totalPagesDisplay}
        </span>
        <Button
          variant="secondary"
          size="sm"
          disabled={disabled || !canNext}
          onClick={() => onPageChange(page + 1)}
          rightIcon={<ChevronRight />}
          aria-label="Next page"
        >
          Next
        </Button>
      </div>
    </nav>
  );
}
