export interface PaginationSummaryInput {
  page: number;
  pageSize: number;
  totalPages: number;
  totalElements?: number;
}

export interface PaginationSummary {
  currentPageDisplay: number;
  totalPagesDisplay: number;
  canPrevious: boolean;
  canNext: boolean;
  startItem: number;
  endItem: number;
}

export function getPaginationSummary({
  page,
  pageSize,
  totalPages,
  totalElements,
}: PaginationSummaryInput): PaginationSummary {
  const safeTotalPages = Math.max(0, totalPages);
  const clampedPage =
    safeTotalPages === 0 ? 0 : Math.min(Math.max(0, page), safeTotalPages - 1);

  const totalPagesDisplay = Math.max(1, safeTotalPages);
  const currentPageDisplay = clampedPage + 1;
  const canPrevious = clampedPage > 0;
  const canNext = safeTotalPages > 0 && clampedPage < safeTotalPages - 1;

  if (totalElements === undefined || totalElements <= 0 || pageSize <= 0) {
    return {
      currentPageDisplay,
      totalPagesDisplay,
      canPrevious,
      canNext,
      startItem: 0,
      endItem: 0,
    };
  }

  const startItem = clampedPage * pageSize + 1;
  const endItem = Math.min(totalElements, (clampedPage + 1) * pageSize);

  return {
    currentPageDisplay,
    totalPagesDisplay,
    canPrevious,
    canNext,
    startItem,
    endItem,
  };
}
