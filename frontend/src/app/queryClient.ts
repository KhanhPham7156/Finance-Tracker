import { QueryClient } from '@tanstack/react-query';

export const DEFAULT_STALE_TIME_MS = 60 * 1000;
export const REFERENCE_DATA_STALE_TIME_MS = 5 * 60 * 1000;

export function createAppQueryClient(): QueryClient {
  const client = new QueryClient({
    defaultOptions: {
      queries: {
        staleTime: DEFAULT_STALE_TIME_MS,
        retry: 1,
        refetchOnWindowFocus: false,
      },
    },
  });

  // Categories and accounts change infrequently; cache longer while relying on
  // mutation invalidations for immediate consistency.
  client.setQueryDefaults(['accounts'], {
    staleTime: REFERENCE_DATA_STALE_TIME_MS,
  });
  client.setQueryDefaults(['categories'], {
    staleTime: REFERENCE_DATA_STALE_TIME_MS,
  });

  return client;
}

export const queryClient = createAppQueryClient();
