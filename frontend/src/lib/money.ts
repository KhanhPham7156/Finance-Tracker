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

export interface FormatSignedMoneyOptions {
  showPlus?: boolean;
}

/**
 * Format a monetary value with an explicit `+` or `-` prefix for non-zero amounts.
 */
export function formatSignedMoney(
  value: MoneyInput,
  currency = 'VND',
  locale = 'vi-VN',
  options: FormatSignedMoneyOptions = {},
): string {
  const { showPlus = true } = options;
  const amount = toDecimal(value);

  if (amount.isZero()) {
    return formatMoney(amount, currency, locale);
  }

  const formattedAbs = formatMoney(amount.abs(), currency, locale);
  if (amount.isNegative()) {
    return `-${formattedAbs}`;
  }

  return showPlus ? `+${formattedAbs}` : formattedAbs;
}

/**
 * Sum a list of monetary values using Decimal precision.
 */
export function sumMoney(values: readonly MoneyInput[]): Decimal {
  return values.reduce<Decimal>(
    (acc, current) => acc.plus(toDecimal(current)),
    new Decimal(0),
  );
}

/**
 * Subtract subtrahend from minuend using Decimal precision.
 */
export function subtractMoney(
  minuend: MoneyInput,
  subtrahend: MoneyInput,
): Decimal {
  return toDecimal(minuend).minus(toDecimal(subtrahend));
}

/**
 * Compute budget utilization percentage rounded to 1 decimal place.
 * Returns 0 when limit <= 0 or spent <= 0.
 */
export function budgetPercentage(
  spent: MoneyInput,
  limit: MoneyInput,
): number {
  const spentDecimal = toDecimal(spent);
  const limitDecimal = toDecimal(limit);

  if (limitDecimal.lte(0) || spentDecimal.lte(0)) {
    return 0;
  }

  return spentDecimal
    .div(limitDecimal)
    .times(100)
    .toDecimalPlaces(1, Decimal.ROUND_HALF_UP)
    .toNumber();
}

/**
 * Compute percentages using the largest-remainder (Hamilton) method so that
 * all returned percentages sum to exactly 100 at the requested decimal precision.
 */
export function largestRemainderPercentages(
  values: readonly MoneyInput[],
  precision = 0,
): number[] {
  if (values.length === 0) {
    return [];
  }

  const decimals = values.map((value) => {
    const parsed = toDecimal(value);
    return parsed.isNegative() ? new Decimal(0) : parsed;
  });

  const total = decimals.reduce(
    (acc, current) => acc.plus(current),
    new Decimal(0),
  );

  if (total.lte(0)) {
    return decimals.map(() => 0);
  }

  const scale = new Decimal(10).pow(precision);
  const targetUnits = new Decimal(100).times(scale);

  const shares = decimals.map((value, index) => {
    const exactUnits = value.div(total).times(targetUnits);
    const floored = exactUnits.floor();
    const remainder = exactUnits.minus(floored);
    return { index, floored, remainder };
  });

  const allocatedUnits = shares.reduce(
    (acc, item) => acc.plus(item.floored),
    new Decimal(0),
  );
  const remainingUnits = targetUnits.minus(allocatedUnits).toNumber();

  const sortedByRemainder = [...shares].sort((a, b) => {
    const cmp = b.remainder.comparedTo(a.remainder);
    return cmp !== 0 ? cmp : a.index - b.index;
  });

  const resultUnits = shares.map((item) => item.floored);
  for (let i = 0; i < remainingUnits; i += 1) {
    const target = sortedByRemainder[i];
    if (target) {
      resultUnits[target.index] = resultUnits[target.index].plus(1);
    }
  }

  return resultUnits.map((units) => units.div(scale).toNumber());
}
