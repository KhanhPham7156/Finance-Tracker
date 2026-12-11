import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import {
  DEFAULT_STALE_TIME_MS,
  REFERENCE_DATA_STALE_TIME_MS,
  createAppQueryClient,
} from './queryClient.ts';

describe('createAppQueryClient', () => {
  it('keeps 60s default staleTime for general queries and 5m staleTime for accounts and categories', () => {
    const client = createAppQueryClient();

    assert.equal(DEFAULT_STALE_TIME_MS, 60_000);
    assert.equal(REFERENCE_DATA_STALE_TIME_MS, 300_000);

    assert.equal(
      client.defaultQueryOptions({ queryKey: ['budgets'] }).staleTime,
      60_000,
    );
    assert.equal(
      client.defaultQueryOptions({ queryKey: ['transactions', 'list', {}] })
        .staleTime,
      60_000,
    );
    assert.equal(
      client.defaultQueryOptions({
        queryKey: ['analytics', 'summary', 'MONTHLY'],
      }).staleTime,
      60_000,
    );

    assert.equal(
      client.defaultQueryOptions({ queryKey: ['accounts'] }).staleTime,
      300_000,
    );
    assert.equal(
      client.defaultQueryOptions({ queryKey: ['accounts', 42] }).staleTime,
      300_000,
    );
    assert.equal(
      client.defaultQueryOptions({ queryKey: ['categories', 'tree'] })
        .staleTime,
      300_000,
    );
    assert.equal(
      client.defaultQueryOptions({ queryKey: ['categories', 'EXPENSE', true] })
        .staleTime,
      300_000,
    );
  });

  it('respects staleTime during prefetchQuery and refetches after mutation invalidation', async () => {
    const client = createAppQueryClient();
    let fetchCount = 0;
    const queryFn = async () => {
      fetchCount += 1;
      return [{ id: fetchCount, name: 'Food' }];
    };

    await client.prefetchQuery({
      queryKey: ['categories', 'tree'],
      queryFn,
    });
    assert.equal(fetchCount, 1);

    // Second prefetch within 5m staleTime should hit cache without refetching.
    await client.prefetchQuery({
      queryKey: ['categories', 'tree'],
      queryFn,
    });
    assert.equal(fetchCount, 1);

    // Invalidating the ['categories'] prefix marks it stale so next prefetch refreshes.
    await client.invalidateQueries({
      queryKey: ['categories'],
      refetchType: 'none',
    });
    await client.prefetchQuery({
      queryKey: ['categories', 'tree'],
      queryFn,
    });
    assert.equal(fetchCount, 2);
  });
});
