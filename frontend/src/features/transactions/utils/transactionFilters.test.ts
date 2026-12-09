import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import type { Account, Budget, Category } from '../../../types/domain.ts';
import {
  buildActiveFilterChips,
  computeModalHints,
  flattenCategories,
  parseTransactionSearchParams,
  serializeTransactionSearchParams,
} from './transactionFilters.ts';

describe('transactionFilters', () => {
  it('parses and serializes URL search params cleanly with defaults', () => {
    const parsed = parseTransactionSearchParams(
      new URLSearchParams(
        'search=coffee&type=EXPENSE&categoryId=5&accountId=2&startDate=2026-12-01&endDate=2026-12-09&minAmount=10&maxAmount=100&page=2&size=50&sortBy=amount&sortDir=asc&new=1',
      ),
    );

    assert.equal(parsed.search, 'coffee');
    assert.equal(parsed.type, 'EXPENSE');
    assert.equal(parsed.categoryId, 5);
    assert.equal(parsed.accountId, 2);
    assert.equal(parsed.startDate, '2026-12-01');
    assert.equal(parsed.endDate, '2026-12-09');
    assert.equal(parsed.minAmount, '10');
    assert.equal(parsed.maxAmount, '100');
    assert.equal(parsed.page, 2);
    assert.equal(parsed.size, 50);
    assert.equal(parsed.sortBy, 'amount');
    assert.equal(parsed.sortDir, 'asc');
    assert.equal(parsed.openNew, true);

    const serialized = serializeTransactionSearchParams(parsed);
    assert.equal(serialized.get('search'), 'coffee');
    assert.equal(serialized.get('type'), 'EXPENSE');
    assert.equal(serialized.get('categoryId'), '5');
    assert.equal(serialized.get('page'), '2');
    assert.equal(serialized.get('size'), '50');
    assert.equal(serialized.get('sortBy'), 'amount');
    assert.equal(serialized.get('sortDir'), 'asc');
    assert.equal(serialized.get('new'), null);
  });

  it('builds removable active filter chips with resolved account & category labels', () => {
    const accounts: Pick<Account, 'id' | 'name'>[] = [
      { id: 2, name: 'Checking' },
    ];
    const categories: Pick<Category, 'id' | 'name' | 'type' | 'parentId' | 'subcategories'>[] = [
      {
        id: 5,
        name: 'Dining',
        type: 'EXPENSE',
        parentId: null,
        subcategories: [
          {
            id: 6,
            name: 'Coffee',
            type: 'EXPENSE',
            parentId: 5,
            userId: 1,
            icon: null,
            color: null,
            isDefault: false,
            createdAt: '',
            updatedAt: '',
          },
        ],
      },
    ];

    const state = parseTransactionSearchParams(
      new URLSearchParams('type=EXPENSE&accountId=2&categoryId=6&minAmount=15'),
    );
    const chips = buildActiveFilterChips(state, accounts, categories);

    assert.deepEqual(
      chips.map((c) => [c.key, c.label]),
      [
        ['type', 'Type: Expense'],
        ['accountId', 'Account: Checking'],
        ['categoryId', 'Category: Dining > Coffee'],
        ['minAmount', 'Min: 15'],
      ],
    );
  });

  it('flattens category trees and filters by type cleanly', () => {
    const tree: Category[] = [
      {
        id: 1,
        userId: null,
        name: 'Food',
        type: 'EXPENSE',
        icon: null,
        color: null,
        isDefault: true,
        parentId: null,
        createdAt: '',
        updatedAt: '',
        subcategories: [
          {
            id: 2,
            userId: 1,
            name: 'Groceries',
            type: 'EXPENSE',
            icon: null,
            color: null,
            isDefault: false,
            parentId: 1,
            createdAt: '',
            updatedAt: '',
          },
        ],
      },
      {
        id: 3,
        userId: null,
        name: 'Salary',
        type: 'INCOME',
        icon: null,
        color: null,
        isDefault: true,
        parentId: null,
        createdAt: '',
        updatedAt: '',
      },
    ];

    const expenseOptions = flattenCategories(tree, 'EXPENSE');
    assert.deepEqual(
      expenseOptions.map((o) => [o.id, o.label]),
      [
        [1, 'Food'],
        [2, 'Food > Groceries'],
      ],
    );
  });

  it('computes projected account balance and budget remaining using Decimal precision', () => {
    const account: Pick<Account, 'id' | 'name' | 'currentBalance' | 'currencyCode'> = {
      id: 1,
      name: 'Main Checking',
      currentBalance: '1000.50',
      currencyCode: 'USD',
    };
    const budgets: Pick<
      Budget,
      'id' | 'name' | 'categoryId' | 'limitAmount' | 'spentAmount' | 'remainingAmount' | 'currencyCode' | 'isActive'
    >[] = [
      {
        id: 10,
        name: 'Dining Budget',
        categoryId: 5,
        limitAmount: '200.00',
        spentAmount: '150.25',
        remainingAmount: '49.75',
        currencyCode: 'USD',
        isActive: true,
      },
    ];

    const hints = computeModalHints({
      account,
      amount: '60.00',
      type: 'EXPENSE',
      categoryId: 5,
      budgets,
    });

    assert.equal(hints.projectedAccountBalance?.toString(), '940.5');
    assert.equal(hints.budgetName, 'Dining Budget');
    assert.equal(hints.projectedBudgetRemaining?.toString(), '-10.25');
    assert.equal(hints.projectedBudgetPercentage, 105.1);
  });
});
