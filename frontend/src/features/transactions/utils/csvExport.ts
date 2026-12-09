import { toDecimal } from '../../../lib/money.ts';
import type { Transaction } from '../../../types/domain.ts';

const FORMULA_PREFIX_RE = /^[=+\-@\t\r]/;
const CSV_QUOTE_NEEDED_RE = /[",\r\n]/;

/**
 * Neutralize spreadsheet formula injection and apply RFC-4180 CSV quoting.
 */
export function escapeCsvCell(value: unknown): string {
  if (value === null || value === undefined) {
    return '';
  }

  let text = String(value);
  const trimmedStart = text.replace(/^[ ]+/, '');
  if (FORMULA_PREFIX_RE.test(text) || FORMULA_PREFIX_RE.test(trimmedStart)) {
    text = `'${text}`;
  }

  if (CSV_QUOTE_NEEDED_RE.test(text)) {
    return `"${text.replace(/"/g, '""')}"`;
  }

  return text;
}

/**
 * Build a UTF-8 BOM CSV string for a list of transactions with exact Decimal amounts.
 */
export function buildTransactionsCsv(
  transactions: readonly Transaction[],
): string {
  const header = [
    'Date',
    'Type',
    'Category',
    'Account',
    'Merchant',
    'Description',
    'Amount',
    'Currency',
    'Location',
  ].join(',');

  const rows = transactions.map((tx) => {
    const rawAmount = toDecimal(tx.amount);
    const signedAmount =
      tx.categoryType === 'EXPENSE'
        ? rawAmount.negated().toFixed(2)
        : rawAmount.toFixed(2);

    return [
      escapeCsvCell(tx.transactionDate),
      escapeCsvCell(tx.categoryType),
      escapeCsvCell(tx.categoryName),
      escapeCsvCell(tx.accountName),
      escapeCsvCell(tx.merchant),
      escapeCsvCell(tx.description),
      escapeCsvCell(signedAmount),
      escapeCsvCell(tx.currencyCode),
      escapeCsvCell(tx.location),
    ].join(',');
  });

  return `\uFEFF${[header, ...rows].join('\r\n')}`;
}

/**
 * Trigger a browser CSV file download for the provided transactions.
 */
export function downloadTransactionsCsv(
  transactions: readonly Transaction[],
  filename = `transactions-${new Date().toISOString().slice(0, 10)}.csv`,
): void {
  const csv = buildTransactionsCsv(transactions);
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);

  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.style.display = 'none';
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
