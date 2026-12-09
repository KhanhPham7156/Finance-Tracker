import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import type { AdminCategory, AdminUser } from '../../../types/domain.ts';
import {
  adminCategorySchema,
  collectDeletedCategoryIds,
  filterAdminUsers,
  flattenAdminCategories,
  getEligibleAdminParentCategories,
  restoreUserIdSchema,
} from './adminUtils.ts';

function makeUser(overrides: Partial<AdminUser> = {}): AdminUser {
  return {
    id: 1,
    email: 'alice@example.com',
    username: 'alice',
    fullName: 'Alice Nguyen',
    phoneNumber: null,
    avatarUrl: null,
    defaultCurrency: 'VND',
    language: 'en',
    timezone: 'Asia/Ho_Chi_Minh',
    role: 'ROLE_USER',
    emailVerified: true,
    isActive: true,
    lastLoginAt: null,
    createdAt: '2026-01-01T00:00:00',
    updatedAt: '2026-01-01T00:00:00',
    ...overrides,
  };
}

function makeCategory(overrides: Partial<AdminCategory> = {}): AdminCategory {
  return {
    id: 1,
    userId: null,
    name: 'Food & Dining',
    type: 'EXPENSE',
    icon: 'utensils',
    color: '#DC2626',
    isDefault: true,
    parentId: null,
    subcategories: null,
    createdAt: '2026-01-01T00:00:00',
    updatedAt: '2026-01-01T00:00:00',
    ...overrides,
  };
}

describe('adminUtils', () => {
  describe('adminCategorySchema', () => {
    it('accepts valid root and subcategory payloads', () => {
      const rootResult = adminCategorySchema.safeParse({
        name: '  Utilities  ',
        type: 'EXPENSE',
        parent_category_id: null,
        icon: 'zap',
        color: '#2563EB',
      });
      assert.equal(rootResult.success, true);
      if (rootResult.success) {
        assert.equal(rootResult.data.name, 'Utilities');
        assert.equal(rootResult.data.parent_category_id, null);
      }

      const subResult = adminCategorySchema.safeParse({
        name: 'Coffee',
        type: 'EXPENSE',
        parent_category_id: 12,
        icon: '',
        color: '',
      });
      assert.equal(subResult.success, true);
    });

    it('rejects blank names, oversized names/icons, and invalid hex colors', () => {
      assert.equal(
        adminCategorySchema.safeParse({
          name: '   ',
          type: 'INCOME',
          parent_category_id: null,
        }).success,
        false,
      );

      assert.equal(
        adminCategorySchema.safeParse({
          name: 'A'.repeat(101),
          type: 'INCOME',
          parent_category_id: null,
        }).success,
        false,
      );

      assert.equal(
        adminCategorySchema.safeParse({
          name: 'Valid',
          type: 'EXPENSE',
          parent_category_id: null,
          icon: 'x'.repeat(51),
        }).success,
        false,
      );

      assert.equal(
        adminCategorySchema.safeParse({
          name: 'Valid',
          type: 'EXPENSE',
          parent_category_id: null,
          color: 'not-hex',
        }).success,
        false,
      );
    });
  });

  describe('restoreUserIdSchema', () => {
    it('accepts positive integer IDs and rejects non-positive or non-integer values', () => {
      const ok = restoreUserIdSchema.safeParse({ userId: '42' });
      assert.equal(ok.success, true);
      if (ok.success) {
        assert.equal(ok.data.userId, 42);
      }

      assert.equal(restoreUserIdSchema.safeParse({ userId: '0' }).success, false);
      assert.equal(restoreUserIdSchema.safeParse({ userId: '-5' }).success, false);
      assert.equal(restoreUserIdSchema.safeParse({ userId: '3.14' }).success, false);
      assert.equal(restoreUserIdSchema.safeParse({ userId: 'abc' }).success, false);
      assert.equal(restoreUserIdSchema.safeParse({ userId: '' }).success, false);
    });
  });

  describe('filterAdminUsers', () => {
    const users: AdminUser[] = [
      makeUser({ id: 1, username: 'admin', email: 'admin@pfm.dev', fullName: 'System Admin', isActive: true }),
      makeUser({ id: 2, username: 'bob', email: 'bob@pfm.dev', fullName: 'Bob Tran', isActive: false }),
      makeUser({ id: 15, username: 'carol', email: 'carol@pfm.dev', fullName: null, isActive: true }),
    ];

    it('filters by status and search text across username, email, fullName, and ID', () => {
      assert.equal(filterAdminUsers(users, '', 'ALL').length, 3);
      assert.deepEqual(
        filterAdminUsers(users, '', 'ACTIVE').map((u) => u.id),
        [1, 15],
      );
      assert.deepEqual(
        filterAdminUsers(users, '', 'DISABLED').map((u) => u.id),
        [2],
      );
      assert.deepEqual(
        filterAdminUsers(users, 'tran', 'ALL').map((u) => u.id),
        [2],
      );
      assert.deepEqual(
        filterAdminUsers(users, 'carol@pfm', 'ACTIVE').map((u) => u.id),
        [15],
      );
      assert.deepEqual(
        filterAdminUsers(users, '15', 'ALL').map((u) => u.id),
        [15],
      );
    });
  });

  describe('flattenAdminCategories', () => {
    it('flattens tree categories with depth and parentName metadata', () => {
      const tree: AdminCategory[] = [
        makeCategory({
          id: 1,
          name: 'Food',
          type: 'EXPENSE',
          parentId: null,
          subcategories: [
            makeCategory({
              id: 2,
              name: 'Groceries',
              type: 'EXPENSE',
              parentId: 1,
            }),
          ],
        }),
        makeCategory({
          id: 3,
          name: 'Salary',
          type: 'INCOME',
          parentId: null,
        }),
      ];

      const flattened = flattenAdminCategories(tree);
      assert.deepEqual(
        flattened.map((item) => ({
          id: item.category.id,
          depth: item.depth,
          parentName: item.parentName,
        })),
        [
          { id: 1, depth: 0, parentName: null },
          { id: 2, depth: 1, parentName: 'Food' },
          { id: 3, depth: 0, parentName: null },
        ],
      );
    });
  });

  describe('collectDeletedCategoryIds', () => {
    it('identifies category IDs present in allCategories but absent from activeCategories recursively', () => {
      const allTree: AdminCategory[] = [
        makeCategory({
          id: 10,
          name: 'Food',
          parentId: null,
          subcategories: [
            makeCategory({ id: 11, name: 'Groceries', parentId: 10 }),
            makeCategory({ id: 12, name: 'Deleted Snack', parentId: 10 }),
          ],
        }),
        makeCategory({
          id: 20,
          name: 'Deleted Root',
          parentId: null,
          subcategories: [
            makeCategory({ id: 21, name: 'Deleted Child', parentId: 20 }),
          ],
        }),
      ];

      const activeFlat: AdminCategory[] = [
        makeCategory({ id: 10, name: 'Food', parentId: null }),
        makeCategory({ id: 11, name: 'Groceries', parentId: 10 }),
      ];

      const deletedIds = collectDeletedCategoryIds(allTree, activeFlat);
      assert.deepEqual([...deletedIds].sort((a, b) => a - b), [12, 20, 21]);
    });
  });

  describe('getEligibleAdminParentCategories', () => {
    it('returns only active root categories matching type and respects 2-level hierarchy rules', () => {
      const categories: AdminCategory[] = [
        makeCategory({
          id: 1,
          name: 'Food',
          type: 'EXPENSE',
          parentId: null,
          subcategories: [
            makeCategory({ id: 2, name: 'Dining', type: 'EXPENSE', parentId: 1 }),
          ],
        }),
        makeCategory({
          id: 3,
          name: 'Transport',
          type: 'EXPENSE',
          parentId: null,
        }),
        makeCategory({
          id: 4,
          name: 'Deleted Expense Root',
          type: 'EXPENSE',
          parentId: null,
        }),
        makeCategory({
          id: 5,
          name: 'Salary',
          type: 'INCOME',
          parentId: null,
        }),
      ];
      const deletedIds = new Set<number>([4]);

      // Creating a new EXPENSE category: Food and Transport are eligible (4 is deleted, 2 is sub, 5 is INCOME)
      assert.deepEqual(
        getEligibleAdminParentCategories(categories, 'EXPENSE', null, deletedIds).map((c) => c.id),
        [1, 3],
      );

      // Editing root Food (which has subcategory Dining): cannot become a subcategory -> []
      assert.deepEqual(
        getEligibleAdminParentCategories(categories, 'EXPENSE', categories[0], deletedIds),
        [],
      );

      // Editing root Transport (no children): can move under Food (excludes itself)
      assert.deepEqual(
        getEligibleAdminParentCategories(categories, 'EXPENSE', categories[1], deletedIds).map((c) => c.id),
        [1],
      );

      // Editing subcategory Dining (parentId = 1): Food and Transport are eligible active EXPENSE roots
      const dining = categories[0].subcategories![0];
      assert.deepEqual(
        getEligibleAdminParentCategories(categories, 'EXPENSE', dining, deletedIds).map((c) => c.id),
        [1, 3],
      );
    });
  });
});
