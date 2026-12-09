import Decimal from 'decimal.js';

import { budgetPercentage, toDecimal } from '../../../lib/money.ts';
import type {
  Account,
  Budget,
  Category,
  CategoryType,
  Transaction,
  TransactionQueryParams,
} from '../../../types/domain.ts';

export type TransactionSortField = 'transactionDate' | 'amount';
export type TransactionSortDir = 'asc' | 'desc';

export interface TransactionFilterState {
  search: string;
  type: CategoryType | '';
  categoryId: number | null;
  accountId: number | null;
  startDate: string;
  endDate: string;
  minAmount: string;
  maxAmount: string;
  page: number;
  size: number;
  sortBy: TransactionSortField;
  sortDir: TransactionSortDir;
  openNew: boolean;
}

export interface ActiveFilterChip {
  key: keyof Pick<
    TransactionFilterState,
    | 'search'
    | 'type'
    | 'categoryId'
    | 'accountId'
    | 'startDate'
    | 'endDate'
    | 'minAmount'
    | 'maxAmount'
  >;
  label: string;
}

export interface FlatCategoryOption {
  id: number;
  name: string;
  label: string;
  type: CategoryType;
  parentId: number | null;
  isDefault: boolean;
}

export interface ModalHintsInput {
  account?: Pick<Account, 'id' | 'name' | 'currentBalance' | 'currencyCode'>;
  amount: string;
  type: CategoryType;
  categoryId: number | null;
  budgets: readonly Pick<
    Budget,
    | 'id'
    | 'name'
    | 'categoryId'
    | 'limitAmount'
    | 'spentAmount'
    | 'remainingAmount'
    | 'currencyCode'
    | 'isActive'
  >[];
  editingTransaction?: Pick<
    Transaction,
    'id' | 'accountId' | 'categoryId' | 'categoryType' | 'amount'
  > | null;
}

export interface ModalHintsResult {
  accountCurrency: string | null;
  currentAccountBalance: Decimal | null;
  projectedAccountBalance: Decimal | null;
  budgetName: string | null;
  budgetCurrency: string | null;
  budgetLimit: Decimal | null;
  projectedBudgetRemaining: Decimal | null;
  projectedBudgetPercentage: number | null;
}

const DEFAULT_PAGE = 0;
const DEFAULT_SIZE = 20;
const ALLOWED_PAGE_SIZES = new Set([10, 20, 50]);

function parsePositiveInt(raw: string | null): number | null {
  if (!raw) return null;
  const parsed = Number.parseInt(raw, 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
}

function parseNonNegativeInt(raw: string | null, fallback: number): number {
  if (!raw) return fallback;
  const parsed = Number.parseInt(raw, 10);
  return Number.isFinite(parsed) && parsed >= 0 ? parsed : fallback;
}

function parseCategoryType(raw: string | null): CategoryType | '' {
  if (raw === 'INCOME' || raw === 'EXPENSE') {
    return raw;
  }
  return '';
}

function parseDecimalInput(raw: string | null): string {
  if (!raw) return '';
  const trimmed = raw.trim();
  if (!trimmed) return '';
  try {
    const dec = new Decimal(trimmed);
    return dec.isFinite() && dec.gte(0) ? trimmed : '';
  } catch {
    return '';
  }
}

export function parseTransactionSearchParams(
  params: URLSearchParams,
): TransactionFilterState {
  const rawSize = parsePositiveInt(params.get('size'));
  const size = rawSize && ALLOWED_PAGE_SIZES.has(rawSize) ? rawSize : DEFAULT_SIZE;
  const sortByRaw = params.get('sortBy');
  const sortDirRaw = params.get('sortDir')?.toLowerCase();

  return {
    search: params.get('search') ?? '',
    type: parseCategoryType(params.get('type')),
    categoryId: parsePositiveInt(params.get('categoryId')),
    accountId: parsePositiveInt(params.get('accountId')),
    startDate: params.get('startDate') ?? '',
    endDate: params.get('endDate') ?? '',
    minAmount: parseDecimalInput(params.get('minAmount')),
    maxAmount: parseDecimalInput(params.get('maxAmount')),
    page: parseNonNegativeInt(params.get('page'), DEFAULT_PAGE),
    size,
    sortBy: sortByRaw === 'amount' ? 'amount' : 'transactionDate',
    sortDir: sortDirRaw === 'asc' ? 'asc' : 'desc',
    openNew: params.get('new') === '1',
  };
}

export function serializeTransactionSearchParams(
  state: TransactionFilterState,
): URLSearchParams {
  const next = new URLSearchParams();

  if (state.search.trim()) next.set('search', state.search.trim());
  if (state.type) next.set('type', state.type);
  if (state.categoryId !== null) next.set('categoryId', String(state.categoryId));
  if (state.accountId !== null) next.set('accountId', String(state.accountId));
  if (state.startDate) next.set('startDate', state.startDate);
  if (state.endDate) next.set('endDate', state.endDate);
  if (state.minAmount.trim()) next.set('minAmount', state.minAmount.trim());
  if (state.maxAmount.trim()) next.set('maxAmount', state.maxAmount.trim());
  if (state.page !== DEFAULT_PAGE) next.set('page', String(state.page));
  if (state.size !== DEFAULT_SIZE) next.set('size', String(state.size));
  if (state.sortBy !== 'transactionDate') next.set('sortBy', state.sortBy);
  if (state.sortDir !== 'desc') next.set('sortDir', state.sortDir);

  return next;
}

export function toTransactionQueryParams(
  state: TransactionFilterState,
): TransactionQueryParams {
  return {
    search: state.search.trim() || undefined,
    type: state.type || undefined,
    categoryId: state.categoryId ?? undefined,
    accountId: state.accountId ?? undefined,
    startDate: state.startDate || undefined,
    endDate: state.endDate || undefined,
    minAmount: state.minAmount.trim() || undefined,
    maxAmount: state.maxAmount.trim() || undefined,
    page: state.page,
    size: state.size,
    sortBy: state.sortBy,
    sortDir: state.sortDir,
  };
}

export function flattenCategories(
  categories: readonly Pick<
    Category,
    'id' | 'name' | 'type' | 'parentId' | 'isDefault' | 'subcategories'
  >[],
  filterType?: CategoryType | '',
): FlatCategoryOption[] {
  const options: FlatCategoryOption[] = [];
  const seen = new Set<number>();

  const appendNode = (
    node: Pick<
      Category,
      'id' | 'name' | 'type' | 'parentId' | 'isDefault' | 'subcategories'
    >,
    parentLabel?: string,
  ) => {
    if (seen.has(node.id)) return;
    seen.add(node.id);

    const label = parentLabel ? `${parentLabel} > ${node.name}` : node.name;
    if (!filterType || node.type === filterType) {
      options.push({
        id: node.id,
        name: node.name,
        label,
        type: node.type,
        parentId: node.parentId,
        isDefault: node.isDefault,
      });
    }

    if (node.subcategories && node.subcategories.length > 0) {
      for (const child of node.subcategories) {
        appendNode(child, label);
      }
    }
  };

  for (const category of categories) {
    appendNode(category);
  }

  return options;
}

export function buildActiveFilterChips(
  state: TransactionFilterState,
  accounts: readonly Pick<Account, 'id' | 'name'>[],
  categories: readonly Pick<
    Category,
    'id' | 'name' | 'type' | 'parentId' | 'subcategories'
  >[],
): ActiveFilterChip[] {
  const chips: ActiveFilterChip[] = [];

  if (state.search.trim()) {
    chips.push({ key: 'search', label: `Search: "${state.search.trim()}"` });
  }
  if (state.type) {
    chips.push({
      key: 'type',
      label: `Type: ${state.type === 'INCOME' ? 'Income' : 'Expense'}`,
    });
  }
  if (state.accountId !== null) {
    const account = accounts.find((a) => a.id === state.accountId);
    chips.push({
      key: 'accountId',
      label: `Account: ${account ? account.name : `#${state.accountId}`}`,
    });
  }
  if (state.categoryId !== null) {
    const flat = flattenCategories(
      categories.map((c) => ({ ...c, isDefault: false })),
    );
    const match = flat.find((c) => c.id === state.categoryId);
    chips.push({
      key: 'categoryId',
      label: `Category: ${match ? match.label : `#${state.categoryId}`}`,
    });
  }
  if (state.startDate) {
    chips.push({ key: 'startDate', label: `From: ${state.startDate}` });
  }
  if (state.endDate) {
    chips.push({ key: 'endDate', label: `To: ${state.endDate}` });
  }
  if (state.minAmount.trim()) {
    chips.push({ key: 'minAmount', label: `Min: ${state.minAmount.trim()}` });
  }
  if (state.maxAmount.trim()) {
    chips.push({ key: 'maxAmount', label: `Max: ${state.maxAmount.trim()}` });
  }

  return chips;
}

function tryParsePositiveDecimal(raw: string): Decimal | null {
  const trimmed = raw.trim();
  if (!trimmed) return null;
  try {
    const dec = new Decimal(trimmed);
    return dec.isFinite() && dec.gt(0) ? dec : null;
  } catch {
    return null;
  }
}

export function computeModalHints({
  account,
  amount,
  type,
  categoryId,
  budgets,
  editingTransaction,
}: ModalHintsInput): ModalHintsResult {
  const parsedAmount = tryParsePositiveDecimal(amount);

  let currentAccountBalance: Decimal | null = null;
  let projectedAccountBalance: Decimal | null = null;

  if (account) {
    currentAccountBalance = toDecimal(account.currentBalance);
    if (parsedAmount) {
      let baseBalance = currentAccountBalance;
      if (editingTransaction && editingTransaction.accountId === account.id) {
        const prevAmount = toDecimal(editingTransaction.amount);
        baseBalance =
          editingTransaction.categoryType === 'INCOME'
            ? baseBalance.minus(prevAmount)
            : baseBalance.plus(prevAmount);
      }
      projectedAccountBalance =
        type === 'INCOME'
          ? baseBalance.plus(parsedAmount)
          : baseBalance.minus(parsedAmount);
    }
  }

  let budgetName: string | null = null;
  let budgetCurrency: string | null = null;
  let budgetLimit: Decimal | null = null;
  let projectedBudgetRemaining: Decimal | null = null;
  let projectedBudgetPercentage: number | null = null;

  if (type === 'EXPENSE' && categoryId !== null) {
    const matchingBudget = budgets.find(
      (b) => b.isActive && b.categoryId === categoryId,
    );
    if (matchingBudget) {
      budgetName = matchingBudget.name;
      budgetCurrency = matchingBudget.currencyCode;
      budgetLimit = toDecimal(matchingBudget.limitAmount);

      let baseSpent = toDecimal(matchingBudget.spentAmount);
      if (
        editingTransaction &&
        editingTransaction.categoryType === 'EXPENSE' &&
        editingTransaction.categoryId === categoryId
      ) {
        baseSpent = Decimal.max(
          0,
          baseSpent.minus(toDecimal(editingTransaction.amount)),
        );
      }

      const nextSpent = parsedAmount ? baseSpent.plus(parsedAmount) : baseSpent;
      projectedBudgetRemaining = budgetLimit.minus(nextSpent);
      projectedBudgetPercentage = budgetPercentage(nextSpent, budgetLimit);
    }
  }

  return {
    accountCurrency: account?.currencyCode ?? null,
    currentAccountBalance,
    projectedAccountBalance,
    budgetName,
    budgetCurrency,
    budgetLimit,
    projectedBudgetRemaining,
    projectedBudgetPercentage,
  };
}
