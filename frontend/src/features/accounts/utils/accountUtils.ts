import Decimal from 'decimal.js';
import { z } from 'zod';
import { sumMoney, toDecimal } from '../../../lib/money.ts';
import type { Account, AccountType } from '../../../types/domain.ts';

export const ACCOUNT_TYPES: readonly AccountType[] = [
  'CASH',
  'BANK',
  'E_WALLET',
  'CREDIT_CARD',
] as const;

export const ACCOUNT_TYPE_LABELS: Record<AccountType, string> = {
  CASH: 'Cash',
  BANK: 'Bank',
  E_WALLET: 'E-Wallet',
  CREDIT_CARD: 'Credit Card',
};

const HEX_COLOR_REGEX = /^#([0-9A-Fa-f]{3}|[0-9A-Fa-f]{6})$/;
const CURRENCY_CODE_REGEX = /^[A-Za-z]{3}$/;

const optionalCurrencySchema = z
  .string()
  .trim()
  .refine(
    (val) => val === '' || CURRENCY_CODE_REGEX.test(val),
    'Currency code must be 3 letters (e.g. VND, USD)',
  )
  .transform((val) => (val === '' ? '' : val.toUpperCase()))
  .optional();

const optionalIconSchema = z
  .string()
  .trim()
  .max(50, 'Icon name must not exceed 50 characters')
  .optional();

const optionalColorSchema = z
  .string()
  .trim()
  .max(7, 'Color code must not exceed 7 characters')
  .refine(
    (val) => val === '' || HEX_COLOR_REGEX.test(val),
    'Color must be a valid hex code (e.g. #1D4ED8)',
  )
  .optional();

export const accountCreateSchema = z.object({
  name: z
    .string()
    .trim()
    .min(1, 'Account name is required')
    .max(100, 'Account name must not exceed 100 characters'),
  type: z.enum(['CASH', 'BANK', 'E_WALLET', 'CREDIT_CARD'], {
    required_error: 'Account type is required',
  }),
  currencyCode: optionalCurrencySchema,
  initialBalance: z
    .string()
    .trim()
    .min(1, 'Initial balance is required')
    .refine((val) => {
      try {
        const dec = new Decimal(val);
        return dec.isFinite() && dec.gte(0);
      } catch {
        return false;
      }
    }, 'Initial balance must be 0 or greater'),
  icon: optionalIconSchema,
  color: optionalColorSchema,
});

export type AccountCreateFormValues = z.infer<typeof accountCreateSchema>;

export const accountUpdateSchema = z.object({
  name: z
    .string()
    .trim()
    .min(1, 'Account name is required')
    .max(100, 'Account name must not exceed 100 characters'),
  type: z.enum(['CASH', 'BANK', 'E_WALLET', 'CREDIT_CARD'], {
    required_error: 'Account type is required',
  }),
  currencyCode: optionalCurrencySchema,
  icon: optionalIconSchema,
  color: optionalColorSchema,
  isActive: z.boolean(),
});

export type AccountUpdateFormValues = z.infer<typeof accountUpdateSchema>;

export type GroupedAccounts = Record<AccountType, Account[]>;

export function groupAccountsByType(
  accounts: readonly Account[],
): GroupedAccounts {
  const grouped: GroupedAccounts = {
    CASH: [],
    BANK: [],
    E_WALLET: [],
    CREDIT_CARD: [],
  };

  for (const account of accounts) {
    grouped[account.type].push(account);
  }

  return grouped;
}

export interface CurrencyBalanceSummary {
  currencyCode: string;
  totalBalance: Decimal;
  accountCount: number;
}

export function computeBalancesByCurrency(
  accounts: readonly Account[],
  fallbackCurrency = 'VND',
): CurrencyBalanceSummary[] {
  const activeAccounts = accounts.filter((account) => account.isActive);
  const buckets = new Map<
    string,
    { balances: Decimal[]; accountCount: number }
  >();

  for (const account of activeAccounts) {
    const code = (account.currencyCode || fallbackCurrency).toUpperCase();
    const existing = buckets.get(code);
    const balance = toDecimal(account.currentBalance);
    if (existing) {
      existing.balances.push(balance);
      existing.accountCount += 1;
    } else {
      buckets.set(code, { balances: [balance], accountCount: 1 });
    }
  }

  return Array.from(buckets.entries())
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([currencyCode, data]) => ({
      currencyCode,
      totalBalance: sumMoney(data.balances),
      accountCount: data.accountCount,
    }));
}

export function computeNetWorthForCurrency(
  accounts: readonly Account[],
  currencyCode: string,
): Decimal {
  const target = currencyCode.toUpperCase();
  const matchingBalances = accounts
    .filter(
      (account) =>
        account.isActive &&
        (account.currencyCode || '').toUpperCase() === target,
    )
    .map((account) => account.currentBalance);

  return sumMoney(matchingBalances);
}
