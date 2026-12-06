import assert from 'node:assert/strict';
import { beforeEach, describe, it } from 'node:test';

import {
  THEME_STORAGE_KEY,
  applyThemeToDocument,
  resolveInitialTheme,
  useThemeStore,
} from './themeStore.ts';

interface MockClassList {
  classes: Set<string>;
  toggle: (token: string, force?: boolean) => boolean;
  contains: (token: string) => boolean;
}

interface MockDocumentElement {
  attributes: Record<string, string>;
  classList: MockClassList;
  setAttribute: (name: string, value: string) => void;
  getAttribute: (name: string) => string | null;
}

function createMockDom(options?: {
  storedTheme?: string | null;
  prefersDark?: boolean;
  throwOnStorage?: boolean;
}) {
  const storageMap = new Map<string, string>();
  if (options?.storedTheme !== undefined && options.storedTheme !== null) {
    storageMap.set(THEME_STORAGE_KEY, options.storedTheme);
  }

  const classes = new Set<string>();
  const documentElement: MockDocumentElement = {
    attributes: {},
    classList: {
      classes,
      toggle(token: string, force?: boolean) {
        if (force === undefined) {
          if (classes.has(token)) {
            classes.delete(token);
            return false;
          }
          classes.add(token);
          return true;
        }
        if (force) {
          classes.add(token);
          return true;
        }
        classes.delete(token);
        return false;
      },
      contains(token: string) {
        return classes.has(token);
      },
    },
    setAttribute(name: string, value: string) {
      this.attributes[name] = value;
    },
    getAttribute(name: string) {
      return this.attributes[name] ?? null;
    },
  };

  const mockStorage = {
    getItem(key: string) {
      if (options?.throwOnStorage) {
        throw new Error('Storage unavailable');
      }
      return storageMap.get(key) ?? null;
    },
    setItem(key: string, value: string) {
      if (options?.throwOnStorage) {
        throw new Error('Storage unavailable');
      }
      storageMap.set(key, value);
    },
    removeItem(key: string) {
      storageMap.delete(key);
    },
  };

  const mockWindow = {
    localStorage: mockStorage,
    matchMedia(query: string) {
      return {
        matches:
          query === '(prefers-color-scheme: dark)'
            ? Boolean(options?.prefersDark)
            : false,
        media: query,
      };
    },
  };

  Object.defineProperty(globalThis, 'localStorage', {
    value: mockStorage,
    configurable: true,
    writable: true,
  });
  Object.defineProperty(globalThis, 'window', {
    value: mockWindow,
    configurable: true,
    writable: true,
  });
  Object.defineProperty(globalThis, 'document', {
    value: { documentElement },
    configurable: true,
    writable: true,
  });

  return { storageMap, documentElement };
}

describe('themeStore', () => {
  beforeEach(() => {
    createMockDom();
  });

  describe('resolveInitialTheme', () => {
    it('returns stored dark theme from localStorage', () => {
      createMockDom({ storedTheme: 'dark', prefersDark: false });
      assert.equal(resolveInitialTheme(), 'dark');
    });

    it('returns stored light theme even when system prefers dark', () => {
      createMockDom({ storedTheme: 'light', prefersDark: true });
      assert.equal(resolveInitialTheme(), 'light');
    });

    it('falls back to prefers-color-scheme: dark when no preference is stored', () => {
      createMockDom({ storedTheme: null, prefersDark: true });
      assert.equal(resolveInitialTheme(), 'dark');
    });

    it('falls back to light when stored value is invalid and system prefers light', () => {
      createMockDom({ storedTheme: 'sepia', prefersDark: false });
      assert.equal(resolveInitialTheme(), 'light');
    });

    it('handles localStorage errors safely by falling back to system preference', () => {
      createMockDom({ throwOnStorage: true, prefersDark: true });
      assert.equal(resolveInitialTheme(), 'dark');
    });
  });

  describe('applyThemeToDocument', () => {
    it('sets data-theme="dark" and adds .dark class for dark mode', () => {
      const { documentElement } = createMockDom();
      applyThemeToDocument('dark');
      assert.equal(documentElement.getAttribute('data-theme'), 'dark');
      assert.equal(documentElement.classList.contains('dark'), true);
    });

    it('sets data-theme="light" and removes .dark class for light mode', () => {
      const { documentElement } = createMockDom();
      documentElement.classList.toggle('dark', true);
      applyThemeToDocument('light');
      assert.equal(documentElement.getAttribute('data-theme'), 'light');
      assert.equal(documentElement.classList.contains('dark'), false);
    });
  });

  describe('useThemeStore', () => {
    it('setTheme updates state, persists to pfm-theme, and syncs documentElement', () => {
      const { storageMap, documentElement } = createMockDom();
      useThemeStore.getState().setTheme('dark');

      assert.equal(useThemeStore.getState().theme, 'dark');
      assert.equal(storageMap.get(THEME_STORAGE_KEY), 'dark');
      assert.equal(documentElement.getAttribute('data-theme'), 'dark');
      assert.equal(documentElement.classList.contains('dark'), true);
    });

    it('toggleTheme switches between light and dark and syncs persistence and DOM', () => {
      const { storageMap, documentElement } = createMockDom();
      useThemeStore.getState().setTheme('light');

      useThemeStore.getState().toggleTheme();
      assert.equal(useThemeStore.getState().theme, 'dark');
      assert.equal(storageMap.get(THEME_STORAGE_KEY), 'dark');
      assert.equal(documentElement.classList.contains('dark'), true);

      useThemeStore.getState().toggleTheme();
      assert.equal(useThemeStore.getState().theme, 'light');
      assert.equal(storageMap.get(THEME_STORAGE_KEY), 'light');
      assert.equal(documentElement.classList.contains('dark'), false);
    });

    it('initTheme resolves current theme and syncs state and DOM', () => {
      const { documentElement } = createMockDom({
        storedTheme: null,
        prefersDark: true,
      });

      const resolved = useThemeStore.getState().initTheme();
      assert.equal(resolved, 'dark');
      assert.equal(useThemeStore.getState().theme, 'dark');
      assert.equal(documentElement.getAttribute('data-theme'), 'dark');
      assert.equal(documentElement.classList.contains('dark'), true);
    });
  });
});
