import Decimal from 'decimal.js';

export type MoneyInput = string | number | Decimal;

/**
 * Safely parse a monetary value from backend BigDecimal (string/number)
 * without floating-point precision loss.
 */
export function toDecimal(value: MoneyInput): Decimal {
  return new Decimal(value);
}

/**
 * Format a monetary value for display using Intl.NumberFormat.
 */
export function formatMoney(
  value: MoneyInput,
  currency = 'VND',
  locale = 'vi-VN',
): string {
  const numeric = toDecimal(value).toNumber();
  return new Intl.NumberFormat(locale, {
    style: 'currency',
    currency,
    maximumFractionDigits: currency === 'VND' ? 0 : 2,
  }).format(numeric);
}
