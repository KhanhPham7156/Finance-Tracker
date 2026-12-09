import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import Decimal from 'decimal.js';

import {
  budgetPercentage,
  formatMoney,
  formatSignedMoney,
  largestRemainderPercentages,
  subtractMoney,
  sumMoney,
  toDecimal,
} from './money.ts';

describe('money helpers', () => {
  it('preserves backward-compatible toDecimal and formatMoney', () => {
    assert.equal(toDecimal('123.45').toString(), '123.45');
    assert.equal(toDecimal(new Decimal('0.1')).plus('0.2').toString(), '0.3');

    const usd = formatMoney('1250.5', 'USD', 'en-US');
    assert.equal(usd, '$1,250.50');

    const vnd = formatMoney('50000', 'VND', 'vi-VN');
    assert.ok(vnd.includes('50.000'));
  });

  it('formats signed money with explicit + and - signs', () => {
    assert.equal(formatSignedMoney('250.75', 'USD', 'en-US'), '+$250.75');
    assert.equal(formatSignedMoney('-80.5', 'USD', 'en-US'), '-$80.50');
    assert.equal(formatSignedMoney('0', 'USD', 'en-US'), '$0.00');
    assert.equal(
      formatSignedMoney('250.75', 'USD', 'en-US', { showPlus: false }),
      '$250.75',
    );
  });

  it('sums and subtracts monetary values with Decimal precision', () => {
    assert.equal(sumMoney([]).toString(), '0');
    assert.equal(sumMoney(['0.1', '0.2', 0.3]).toString(), '0.6');
    assert.equal(sumMoney(['100.50', '-25.25', '10.00']).toString(), '85.25');

    assert.equal(subtractMoney('0.3', '0.1').toString(), '0.2');
    assert.equal(subtractMoney('100.00', '125.50').toString(), '-25.5');
  });

  it('calculates budgetPercentage safely including zero/negative limits', () => {
    assert.equal(budgetPercentage('400', '1000'), 40);
    assert.equal(budgetPercentage('1250', '1000'), 125);
    assert.equal(budgetPercentage('333', '1000'), 33.3);
    assert.equal(budgetPercentage('100', '0'), 0);
    assert.equal(budgetPercentage('100', '-50'), 0);
    assert.equal(budgetPercentage('-20', '100'), 0);
  });

  it('computes largestRemainderPercentages summing exactly to 100', () => {
    assert.deepEqual(largestRemainderPercentages([]), []);
    assert.deepEqual(largestRemainderPercentages(['0', '0', '0']), [0, 0, 0]);

    const thirds = largestRemainderPercentages(['1', '1', '1']);
    assert.deepEqual(thirds, [34, 33, 33]);
    assert.equal(
      thirds.reduce((acc, n) => acc + n, 0),
      100,
    );

    const tenths = largestRemainderPercentages(['1', '1', '1'], 1);
    assert.deepEqual(tenths, [33.4, 33.3, 33.3]);
    assert.equal(sumMoney(tenths).toString(), '100');

    const mixed = largestRemainderPercentages(['50', '30', '20']);
    assert.deepEqual(mixed, [50, 30, 20]);
  });
});
