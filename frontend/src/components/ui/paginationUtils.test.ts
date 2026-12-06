import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import { getPaginationSummary } from './paginationUtils.ts';

describe('getPaginationSummary', () => {
  it('computes 1-based page display and item range for middle page', () => {
    const summary = getPaginationSummary({
      page: 1,
      pageSize: 20,
      totalPages: 3,
      totalElements: 45,
    });

    assert.equal(summary.currentPageDisplay, 2);
    assert.equal(summary.totalPagesDisplay, 3);
    assert.equal(summary.canPrevious, true);
    assert.equal(summary.canNext, true);
    assert.equal(summary.startItem, 21);
    assert.equal(summary.endItem, 40);
  });

  it('clamps endItem to totalElements on the final page', () => {
    const summary = getPaginationSummary({
      page: 2,
      pageSize: 20,
      totalPages: 3,
      totalElements: 45,
    });

    assert.equal(summary.currentPageDisplay, 3);
    assert.equal(summary.canPrevious, true);
    assert.equal(summary.canNext, false);
    assert.equal(summary.startItem, 41);
    assert.equal(summary.endItem, 45);
  });

  it('disables previous on first page and handles empty dataset cleanly', () => {
    const summary = getPaginationSummary({
      page: 0,
      pageSize: 20,
      totalPages: 0,
      totalElements: 0,
    });

    assert.equal(summary.currentPageDisplay, 1);
    assert.equal(summary.totalPagesDisplay, 1);
    assert.equal(summary.canPrevious, false);
    assert.equal(summary.canNext, false);
    assert.equal(summary.startItem, 0);
    assert.equal(summary.endItem, 0);
  });
});
