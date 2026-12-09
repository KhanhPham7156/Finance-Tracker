import { z } from 'zod';
import type { Category, CategoryType } from '../../../types/domain.ts';

const HEX_COLOR_REGEX = /^#([0-9A-Fa-f]{3}|[0-9A-Fa-f]{6})$/;

export const categoryFormSchema = z.object({
  name: z
    .string()
    .trim()
    .min(1, 'Category name is required')
    .max(100, 'Category name must not exceed 100 characters'),
  type: z.enum(['EXPENSE', 'INCOME'], {
    required_error: 'Category type is required',
  }),
  parent_category_id: z
    .number()
    .int('Parent category must be an integer')
    .positive('Parent category must be a valid ID')
    .nullable()
    .optional(),
  icon: z
    .string()
    .trim()
    .max(50, 'Icon name must not exceed 50 characters')
    .optional(),
  color: z
    .string()
    .trim()
    .max(7, 'Color code must not exceed 7 characters')
    .refine(
      (val) => val === '' || HEX_COLOR_REGEX.test(val),
      'Color must be a valid hex code (e.g. #047857)',
    )
    .optional(),
});

export type CategoryFormValues = z.infer<typeof categoryFormSchema>;

function flattenCategoriesUnique(
  categories: readonly Category[],
): Category[] {
  const byId = new Map<number, Category>();

  const visit = (items: readonly Category[]) => {
    for (const item of items) {
      if (!byId.has(item.id)) {
        byId.set(item.id, item);
      }
      if (Array.isArray(item.subcategories) && item.subcategories.length > 0) {
        visit(item.subcategories);
      }
    }
  };

  visit(categories);
  return Array.from(byId.values());
}

export function countSubcategories(
  category: Category,
  allCategories?: readonly Category[],
): number {
  if (Array.isArray(category.subcategories)) {
    return category.subcategories.length;
  }
  if (allCategories) {
    const flat = flattenCategoriesUnique(allCategories);
    const byParentIdCount = flat.filter(
      (item) => item.parentId === category.id,
    ).length;
    const matchingNode = flat.find((item) => item.id === category.id);
    const nestedCount = Array.isArray(matchingNode?.subcategories)
      ? matchingNode.subcategories.length
      : 0;
    return Math.max(byParentIdCount, nestedCount);
  }
  return 0;
}

export function getEligibleParentCategories(
  categories: readonly Category[],
  type: CategoryType,
  editingCategory?: Category | null,
): Category[] {
  const flat = flattenCategoriesUnique(categories);
  if (
    editingCategory &&
    countSubcategories(editingCategory, flat) > 0
  ) {
    return [];
  }

  return flat.filter(
    (category) =>
      category.parentId === null &&
      category.type === type &&
      category.id !== editingCategory?.id,
  );
}

export function filterCategoryTree(
  categories: readonly Category[],
  query: string,
): Category[] {
  const normalizedQuery = query.trim().toLowerCase();
  if (!normalizedQuery) {
    return [...categories];
  }

  const result: Category[] = [];

  for (const category of categories) {
    const parentMatches = category.name.toLowerCase().includes(normalizedQuery);
    const children = Array.isArray(category.subcategories)
      ? category.subcategories
      : null;

    if (children) {
      const matchingChildren = children.filter((child) =>
        child.name.toLowerCase().includes(normalizedQuery),
      );
      if (matchingChildren.length > 0) {
        result.push({
          ...category,
          subcategories: matchingChildren,
        });
      } else if (parentMatches) {
        result.push(category);
      }
    } else if (parentMatches) {
      result.push(category);
    }
  }

  return result;
}
