import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import {
  extractApiErrorMessage,
  getSafeRedirectPath,
  loginSchema,
  registerSchema,
} from './authSchemas.ts';

describe('loginSchema', () => {
  it('accepts valid email or username with password and trims identifier', () => {
    const emailResult = loginSchema.safeParse({
      usernameOrEmail: '  alice@example.com  ',
      password: 'secret',
    });
    assert.equal(emailResult.success, true);
    if (emailResult.success) {
      assert.equal(emailResult.data.usernameOrEmail, 'alice@example.com');
    }

    const userResult = loginSchema.safeParse({
      usernameOrEmail: 'alice_01',
      password: 'secret',
    });
    assert.equal(userResult.success, true);
  });

  it('rejects blank usernameOrEmail or password', () => {
    const missingId = loginSchema.safeParse({
      usernameOrEmail: '   ',
      password: 'secret',
    });
    assert.equal(missingId.success, false);

    const missingPw = loginSchema.safeParse({
      usernameOrEmail: 'alice',
      password: '',
    });
    assert.equal(missingPw.success, false);
  });
});

describe('registerSchema', () => {
  it('accepts valid registration data and trims fields', () => {
    const result = registerSchema.safeParse({
      fullName: '  Alice Nguyen  ',
      username: '  alice01  ',
      email: '  alice@example.com  ',
      password: 'password123',
      confirmPassword: 'password123',
    });
    assert.equal(result.success, true);
    if (result.success) {
      assert.equal(result.data.fullName, 'Alice Nguyen');
      assert.equal(result.data.username, 'alice01');
      assert.equal(result.data.email, 'alice@example.com');
    }
  });

  it('rejects short username, invalid email, short password, and mismatched confirmation', () => {
    const shortUsername = registerSchema.safeParse({
      username: 'ab',
      email: 'alice@example.com',
      password: 'password123',
      confirmPassword: 'password123',
    });
    assert.equal(shortUsername.success, false);

    const badEmail = registerSchema.safeParse({
      username: 'alice01',
      email: 'not-an-email',
      password: 'password123',
      confirmPassword: 'password123',
    });
    assert.equal(badEmail.success, false);

    const shortPassword = registerSchema.safeParse({
      username: 'alice01',
      email: 'alice@example.com',
      password: '12345',
      confirmPassword: '12345',
    });
    assert.equal(shortPassword.success, false);

    const mismatch = registerSchema.safeParse({
      username: 'alice01',
      email: 'alice@example.com',
      password: 'password123',
      confirmPassword: 'password999',
    });
    assert.equal(mismatch.success, false);
    if (!mismatch.success) {
      const paths = mismatch.error.issues.map((issue) => issue.path.join('.'));
      assert.ok(paths.includes('confirmPassword'));
    }
  });
});

describe('extractApiErrorMessage', () => {
  it('extracts backend GlobalExceptionHandler message from Axios-shaped error', () => {
    const axiosLikeError = {
      response: {
        data: {
          status: 401,
          error: 'Unauthorized',
          message: 'Invalid username or password',
        },
      },
    };
    assert.equal(
      extractApiErrorMessage(axiosLikeError, 'Fallback error'),
      'Invalid username or password',
    );
  });

  it('falls back cleanly when response payload has no message', () => {
    assert.equal(extractApiErrorMessage(new Error('Network Error'), 'Fallback'), 'Fallback');
    assert.equal(extractApiErrorMessage(null, 'Fallback'), 'Fallback');
    assert.equal(
      extractApiErrorMessage({ response: { data: { message: '   ' } } }, 'Fallback'),
      'Fallback',
    );
  });
});

describe('getSafeRedirectPath', () => {
  it('returns internal paths starting with single slash', () => {
    assert.equal(getSafeRedirectPath('/transactions'), '/transactions');
    assert.equal(getSafeRedirectPath('/budgets?period=MONTHLY'), '/budgets?period=MONTHLY');
  });

  it('rejects external URLs, protocol-relative URLs, and auth routes', () => {
    assert.equal(getSafeRedirectPath('https://evil.example'), '/');
    assert.equal(getSafeRedirectPath('//evil.example'), '/');
    assert.equal(getSafeRedirectPath('/login'), '/');
    assert.equal(getSafeRedirectPath('/register'), '/');
    assert.equal(getSafeRedirectPath(undefined), '/');
  });
});
