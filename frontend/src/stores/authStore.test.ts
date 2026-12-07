import assert from 'node:assert/strict';
import { beforeEach, describe, it } from 'node:test';

import { isAdminUser, useAuthStore, type AuthUser } from './authStore.ts';

describe('isAdminUser', () => {
  it('returns true when user.role is ROLE_ADMIN or ADMIN (case-insensitive)', () => {
    assert.equal(
      isAdminUser({ id: 1, email: 'admin@example.com', role: 'ROLE_ADMIN' }),
      true,
    );
    assert.equal(
      isAdminUser({ id: 2, email: 'admin2@example.com', role: 'ADMIN' }),
      true,
    );
    assert.equal(
      isAdminUser({ id: 3, email: 'admin3@example.com', role: 'role_admin' }),
      true,
    );
  });

  it('returns true when user.roles array contains ROLE_ADMIN or ADMIN', () => {
    assert.equal(
      isAdminUser({
        id: 4,
        email: 'multi@example.com',
        roles: ['ROLE_USER', 'ROLE_ADMIN'],
      }),
      true,
    );
    assert.equal(
      isAdminUser({
        id: 5,
        email: 'multi2@example.com',
        roles: ['ADMIN'],
      }),
      true,
    );
  });

  it('returns false for regular users, missing role, or null/undefined', () => {
    assert.equal(
      isAdminUser({ id: 6, email: 'user@example.com', role: 'ROLE_USER' }),
      false,
    );
    assert.equal(
      isAdminUser({ id: 7, email: 'user2@example.com', roles: ['ROLE_USER'] }),
      false,
    );
    assert.equal(isAdminUser({ id: 8, email: 'norole@example.com' }), false);
    assert.equal(isAdminUser(null), false);
    assert.equal(isAdminUser(undefined), false);
  });
});

describe('useAuthStore', () => {
  beforeEach(() => {
    useAuthStore.getState().logout();
  });

  it('stores tokens, user profile, and clears state cleanly on logout', () => {
    const user: AuthUser = {
      id: 42,
      username: 'khanh',
      email: 'khanh@example.com',
      fullName: 'Khanh Pham',
      defaultCurrency: 'USD',
      role: 'ROLE_ADMIN',
    };

    useAuthStore.getState().setTokens('access-123', 'refresh-456');
    useAuthStore.getState().setUser(user);

    const authed = useAuthStore.getState();
    assert.equal(authed.isAuthenticated, true);
    assert.equal(authed.accessToken, 'access-123');
    assert.equal(authed.refreshToken, 'refresh-456');
    assert.deepEqual(authed.user, user);

    useAuthStore.getState().logout();
    const loggedOut = useAuthStore.getState();
    assert.equal(loggedOut.isAuthenticated, false);
    assert.equal(loggedOut.accessToken, null);
    assert.equal(loggedOut.refreshToken, null);
    assert.equal(loggedOut.user, null);
  });
});
