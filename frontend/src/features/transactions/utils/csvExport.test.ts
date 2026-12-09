import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import type { Transaction } from '../../../types/domain.ts';
import { buildTransactionsCsv, escapeCsvCell } from './csvExport.ts';

describe('csvExport', () => {
  it('neutralizes formula-injection prefixes (=, +, -, @, tab, CR) and quotes special characters', () => {
    assert.equal(escapeCsvCell('=CMD|"/C calc"!A0'), `"'=CMD|""/C calc""!A0"`);
    assert.equal(escapeCsvCell('+SUM(A1:A2)'), `'+SUM(A1:A2)`);
    assert.equal(escapeCsvCell('-123.45'), `'-123.45`);
    assert.equal(escapeCsvCell('@evil'), `'@evil`);
    assert.equal(escapeCsvCell('\t=1+1'), `'\t=1+1`);
    assert.equal(escapeCsvCell('  =HYPERLINK("x")'), `"'  =HYPERLINK(""x"")"`);
    assert.equal(escapeCsvCell('Coffee, "Latte"'), `"Coffee, ""Latte"""`);
    assert.equal(escapeCsvCell(null), '');
    assert.equal(escapeCsvCell(undefined), '');
  });

  it('builds UTF-8 BOM CSV with headers and formula-safe transaction rows', () => {
    const rows: Transaction[] = [
      {
        id: 1,
        userId: 10,
        accountId: 2,
        accountName: 'Main Bank',
        categoryId: 5,
        categoryName: 'Food & Dining',
        categoryType: 'EXPENSE',
        receiptId: null,
        amount: '45.50',
        currencyCode: 'USD',
        merchant: '=HYPERLINK("http://bad")',
        location: 'Hanoi, VN',
        description: 'Team lunch',
        transactionDate: '2026-12-09',
        createdAt: '2026-12-09T12:00:00',
        updatedAt: '2026-12-09T12:00:00',
      },
      {
        id: 2,
        userId: 10,
        accountId: 2,
        accountName: 'Main Bank',
        categoryId: 8,
        categoryName: 'Salary',
        categoryType: 'INCOME',
        receiptId: null,
        amount: '2500.00',
        currencyCode: 'USD',
        merchant: 'Acme Corp',
        location: null,
        description: null,
        transactionDate: '2026-12-01',
        createdAt: '2026-12-01T09:00:00',
        updatedAt: '2026-12-01T09:00:00',
      },
    ];

    const csv = buildTransactionsCsv(rows);
    assert.ok(csv.startsWith('\uFEFF'));
    const lines = csv.slice(1).split('\r\n');
    assert.equal(
      lines[0],
      'Date,Type,Category,Account,Merchant,Description,Amount,Currency,Location',
    );
    assert.equal(
      lines[1],
      `2026-12-09,EXPENSE,Food & Dining,Main Bank,"'=HYPERLINK(""http://bad"")",Team lunch,'-45.50,USD,"Hanoi, VN"`,
    );
    assert.equal(
      lines[2],
      '2026-12-01,INCOME,Salary,Main Bank,Acme Corp,,2500.00,USD,',
    );
  });
});
