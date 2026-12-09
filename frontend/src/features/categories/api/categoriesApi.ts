import { apiClient } from '@/lib/api-client';
import type {
  Category,
  CategoryQueryParams,
  CreateCategoryRequest,
  UpdateCategoryRequest,
} from '@/types/domain';

export const categoriesApi = {
  getCategories: async (params?: CategoryQueryParams): Promise<Category[]> => {
    const { data } = await apiClient.get<Category[]>('/categories', { params });
    return data;
  },

  createCategory: async (payload: CreateCategoryRequest): Promise<Category> => {
    const { data } = await apiClient.post<Category>('/categories', payload);
    return data;
  },

  updateCategory: async (
    id: number,
    payload: UpdateCategoryRequest,
  ): Promise<Category> => {
    const { data } = await apiClient.patch<Category>(
      `/categories/${id}`,
      payload,
    );
    return data;
  },

  deleteCategory: async (id: number): Promise<void> => {
    await apiClient.delete(`/categories/${id}`);
  },
};
