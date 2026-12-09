import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import Decimal from 'decimal.js';
import type { Account } from '../../../types/domain.ts';
import {
  accountCreateSchema,
  accountUpdateSchema,
  computeBalancesByCurrency,
  computeNetWorthForCurrency,
  groupAccountsByType,
} from './accountUtils.ts';

function makeAccount(overrides: Partial<Account> = {}): Account {
  return {
    id: 1,
    userId: 10,
    name: 'Main Bank',
    type: 'BANK',
    currencyCode: 'VND',
    initialBalance: '1000000',
    currentBalance: '1250000',
    icon: null,
    color: null,
    isActive: true,
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    ...overrides,
  };
}

describe('accountCreateSchema', () => {
  it('accepts a valid create account payload', () => {
    const parsed = accountCreateSchema.safeParse({
      name: '  Vietcombank  ',
      type: 'BANK',
      currencyCode: 'vnd',
      initialBalance: '5000000.50',
      icon: 'landmark',
      color: '#1D4ED8',
    });

    assert.equal(parsed.success, true);
    if (parsed.success) {
      assert.equal(parsed.data.name, 'Vietcombank');
      assert.equal(parsed.data.currencyCode, 'VND');
    }
  });

  it('allows zero initialBalance and optional color/icon/currencyCode', () => {
    const parsed = accountCreateSchema.safeParse({
      name: 'Wallet',
      type: 'CASH',
      currencyCode: '',
      initialBalance: '0',
      icon: '',
      color: '',
    });
    assert.equal(parsed.success, true);
  });

  it('rejects negative initialBalance and invalid name or color', () => {
    assert.equal(
      accountCreateSchema.safeParse({
        name: '   ',
        type: 'CASH',
        initialBalance: '100',
      }).success,
      false,
    );

    assert.equal(
      accountCreateSchema.safeParse({
        name: 'Cash',
        type: 'CASH',
        initialBalance: '-10',
      }).success,
      false,
    );

    assert.equal(
      accountCreateSchema.safeParse({
        name: 'Cash',
        type: 'CASH',
        initialBalance: 'not-a-number',
      }).success,
      false,
    );

    assert.equal(
      accountCreateSchema.safeParse({
        name: 'Cash',
        type: 'CASH',
        initialBalance: '0',
        color: 'blue',
      }).success,
      false,
    );

    assert.equal(
      accountCreateSchema.safeParse({
        name: 'Cash',
        type: 'CASH',
        initialBalance: '0',
        currencyCode: 'US',
      }).success,
      false,
    );
  });
});

describe('accountUpdateSchema', () => {
  it('accepts a valid update payload without initialBalance', () => {
    const parsed = accountUpdateSchema.safeParse({
      name: 'Savings Card',
      type: 'CREDIT_CARD',
      currencyCode: 'USD',
      icon: 'credit-card',
      color: '#047857',
      isActive: false,
    });
    assert.equal(parsed.success, true);
  });

  it('rejects name exceeding 100 chars or invalid hex color', () => {
    assert.equal(
      accountUpdateSchema.safeParse({
        name: 'A'.repeat(101),
        type: 'BANK',
        isActive: true,
      }).success,
      false,
    );

    assert.equal(
      accountUpdateSchema.safeParse({
        name: 'Valid',
        type: 'BANK',
        color: '#12345',
        isActive: true,
      }).success,
      false,
    );
  });
});

describe('groupAccountsByType', () => {
  it('groups accounts under all four AccountType buckets', () => {
    const accounts: Account[] = [
      makeAccount({ id: 1, type: 'CASH', name: 'Cash' }),
      makeAccount({ id: 2, type: 'BANK', name: 'VCB' }),
      makeAccount({ id: 3, type: 'E_WALLET', name: 'MoMo' }),
      makeAccount({ id: 4, type: 'BANK', name: 'TCB' }),
    ];

    const grouped = groupAccountsByType(accounts);
    assert.equal(grouped.CASH.length, 1);
    assert.equal(grouped.BANK.length, 2);
    assert.equal(grouped.E_WALLET.length, 1);
    assert.equal(grouped.CREDIT_CARD.length, 0);
    assert.deepEqual(
      grouped.BANK.map((a) => a.name),
      ['VCB', 'TCB'],
    );
  });
});

describe('computeBalancesByCurrency', () => {
  it('sums active account balances per currency using Decimal precision', () => {
    const accounts: Account[] = [
      makeAccount({
        id: 1,
        currencyCode: 'VND',
        currentBalance: '1000000',
        isActive: true,
      }),
      makeAccount({
        id: 2,
        currencyCode: 'VND',
        currentBalance: '250000',
        isActive: true,
      }),
      makeAccount({
        id: 3,
        currencyCode: 'USD',
        currentBalance: '0.1',
        isActive: true,
      }),
      makeAccount({
        id: 4,
        currencyCode: 'USD',
        currentBalance: '0.2',
        isActive: true,
      }),
      makeAccount({
        id: 5,
        currencyCode: 'USD',
        currentBalance: '999.99',
        isActive: false,
      }),
    ];

    const summaries = computeBalancesByCurrency(accounts);
    const usd = summaries.find((s) => s.currencyCode === 'USD');
    const vnd = summaries.find((s) => s.currencyCode === 'VND');

    assert.ok(usd);
    assert.ok(vnd);
    assert.equal(usd.totalBalance.eq(new Decimal('0.3')), true);
    assert.equal(usd.accountCount, 2);
    assert.equal(vnd.totalBalance.eq(new Decimal('1250000')), true);
    assert.equal(vnd.accountCount, 2);
  });

  it('computes single currency net worth accurately', () => {
    const accounts: Account[] = [
      makeAccount({ id: 1, currencyCode: 'USD', currentBalance: '120.55', isActive: true }),
      makeAccount({ id: 2, currencyCode: 'USD', currentBalance: '-20.05', isActive: true }),
      makeAccount({ id: 3, currencyCode: 'VND', currentBalance: '500000', isActive: true }),
    ];

    const usdNet = computeNetWorthForCurrency(accounts, 'USD');
    assert.equal(usdNet.eq(new Decimal('100.5')), true);
  });
});
