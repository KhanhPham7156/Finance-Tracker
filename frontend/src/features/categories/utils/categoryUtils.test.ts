import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import type { Category } from '../../../types/domain.ts';
import {
  categoryFormSchema,
  countSubcategories,
  filterCategoryTree,
  getEligibleParentCategories,
} from './categoryUtils.ts';

function makeCategory(overrides: Partial<Category> = {}): Category {
  return {
    id: 1,
    userId: 10,
    name: 'Food & Dining',
    type: 'EXPENSE',
    icon: null,
    color: null,
    isDefault: false,
    parentId: null,
    subcategories: null,
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    ...overrides,
  };
}

describe('categoryFormSchema', () => {
  it('validates a valid root or subcategory payload', () => {
    const rootParsed = categoryFormSchema.safeParse({
      name: '  Groceries  ',
      type: 'EXPENSE',
      parent_category_id: null,
      icon: 'shopping-cart',
      color: '#047857',
    });
    assert.equal(rootParsed.success, true);
    if (rootParsed.success) {
      assert.equal(rootParsed.data.name, 'Groceries');
      assert.equal(rootParsed.data.parent_category_id, null);
    }

    const subParsed = categoryFormSchema.safeParse({
      name: 'Coffee',
      type: 'EXPENSE',
      parent_category_id: 42,
      icon: '',
      color: '',
    });
    assert.equal(subParsed.success, true);
  });

  it('rejects empty name, over-long name/icon, or invalid hex color', () => {
    assert.equal(
      categoryFormSchema.safeParse({
        name: '   ',
        type: 'EXPENSE',
        parent_category_id: null,
      }).success,
      false,
    );

    assert.equal(
      categoryFormSchema.safeParse({
        name: 'X'.repeat(101),
        type: 'INCOME',
        parent_category_id: null,
      }).success,
      false,
    );

    assert.equal(
      categoryFormSchema.safeParse({
        name: 'Valid',
        type: 'EXPENSE',
        parent_category_id: null,
        icon: 'I'.repeat(51),
      }).success,
      false,
    );

    assert.equal(
      categoryFormSchema.safeParse({
        name: 'Valid',
        type: 'EXPENSE',
        parent_category_id: null,
        color: 'red',
      }).success,
      false,
    );
  });
});

describe('getEligibleParentCategories', () => {
  const defaultExpenseRoot = makeCategory({
    id: 1,
    userId: null,
    name: 'Food (Default)',
    type: 'EXPENSE',
    isDefault: true,
    parentId: null,
    subcategories: [
      makeCategory({
        id: 11,
        name: 'Restaurants',
        type: 'EXPENSE',
        parentId: 1,
      }),
    ],
  });

  const customExpenseRootWithChild = makeCategory({
    id: 2,
    name: 'Transport',
    type: 'EXPENSE',
    isDefault: false,
    parentId: null,
    subcategories: [
      makeCategory({
        id: 21,
        name: 'Fuel',
        type: 'EXPENSE',
        parentId: 2,
      }),
    ],
  });

  const customExpenseRootEmpty = makeCategory({
    id: 3,
    name: 'Subscriptions',
    type: 'EXPENSE',
    isDefault: false,
    parentId: null,
    subcategories: [],
  });

  const incomeRoot = makeCategory({
    id: 4,
    name: 'Salary',
    type: 'INCOME',
    isDefault: true,
    parentId: null,
  });

  it('returns only root categories of matching type including defaults', () => {
    const eligible = getEligibleParentCategories(
      [defaultExpenseRoot, customExpenseRootWithChild, customExpenseRootEmpty, incomeRoot],
      'EXPENSE',
    );

    assert.deepEqual(
      eligible.map((c) => c.id),
      [1, 2, 3],
    );
  });

  it('excludes the category currently being edited', () => {
    const eligible = getEligibleParentCategories(
      [defaultExpenseRoot, customExpenseRootEmpty, incomeRoot],
      'EXPENSE',
      customExpenseRootEmpty,
    );
    assert.deepEqual(
      eligible.map((c) => c.id),
      [1],
    );
  });

  it('returns empty array when editing a root category that already has subcategories', () => {
    const eligible = getEligibleParentCategories(
      [defaultExpenseRoot, customExpenseRootWithChild, customExpenseRootEmpty],
      'EXPENSE',
      customExpenseRootWithChild,
    );
    assert.deepEqual(eligible, []);
  });

  it('returns empty array when editing a flat-fetched root category (subcategories: null) whose children exist in the tree list', () => {
    const flatRootWithChildren = makeCategory({
      id: 2,
      name: 'Transport',
      type: 'EXPENSE',
      isDefault: false,
      parentId: null,
      subcategories: null,
    });

    assert.equal(
      countSubcategories(flatRootWithChildren, [
        defaultExpenseRoot,
        customExpenseRootWithChild,
        customExpenseRootEmpty,
      ]),
      1,
    );

    const eligible = getEligibleParentCategories(
      [defaultExpenseRoot, customExpenseRootWithChild, customExpenseRootEmpty],
      'EXPENSE',
      flatRootWithChildren,
    );
    assert.deepEqual(eligible, []);
  });

  it('excludes subcategories if a flat list is supplied', () => {
    const flatSub = makeCategory({
      id: 99,
      name: 'Coffee',
      type: 'EXPENSE',
      parentId: 1,
    });
    const eligible = getEligibleParentCategories(
      [defaultExpenseRoot, flatSub],
      'EXPENSE',
    );
    assert.deepEqual(
      eligible.map((c) => c.id),
      [1],
    );
  });
});

describe('countSubcategories', () => {
  it('returns nested subcategories length when available', () => {
    const cat = makeCategory({
      id: 1,
      subcategories: [makeCategory({ id: 2, parentId: 1 }), makeCategory({ id: 3, parentId: 1 })],
    });
    assert.equal(countSubcategories(cat), 2);
  });

  it('returns 0 when subcategories are null or empty', () => {
    assert.equal(countSubcategories(makeCategory({ id: 1, subcategories: null })), 0);
    assert.equal(countSubcategories(makeCategory({ id: 1, subcategories: [] })), 0);
  });
});

describe('filterCategoryTree', () => {
  const tree: Category[] = [
    makeCategory({
      id: 1,
      name: 'Food & Dining',
      subcategories: [
        makeCategory({ id: 11, name: 'Coffee Shops', parentId: 1 }),
        makeCategory({ id: 12, name: 'Groceries', parentId: 1 }),
      ],
    }),
    makeCategory({
      id: 2,
      name: 'Utilities',
      subcategories: [makeCategory({ id: 21, name: 'Internet', parentId: 2 })],
    }),
  ];

  it('returns all categories when query is blank', () => {
    assert.equal(filterCategoryTree(tree, '   ').length, 2);
  });

  it('keeps parent with only matching children when child matches', () => {
    const filtered = filterCategoryTree(tree, 'coffee');
    assert.equal(filtered.length, 1);
    assert.equal(filtered[0].id, 1);
    assert.deepEqual(
      filtered[0].subcategories?.map((c) => c.name),
      ['Coffee Shops'],
    );
  });

  it('keeps parent and its children when parent name matches', () => {
    const filtered = filterCategoryTree(tree, 'utilities');
    assert.equal(filtered.length, 1);
    assert.equal(filtered[0].id, 2);
    assert.equal(filtered[0].subcategories?.length, 1);
  });
});
