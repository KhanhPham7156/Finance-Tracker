import { apiClient } from '@/lib/api-client';
import type {
  AdminAccount,
  AdminAccountsQueryParams,
  AdminCategoriesQueryParams,
  AdminCategory,
  AdminUser,
  CreateCategoryRequest,
  SeedCategoriesResponse,
  UpdateCategoryRequest,
} from '@/types/domain';

export const adminApi = {
  getUsers: async (): Promise<AdminUser[]> => {
    const { data } = await apiClient.get<AdminUser[]>('/admin/users');
    return data;
  },

  disableUser: async (id: number): Promise<void> => {
    await apiClient.put(`/admin/users/${id}/disable`);
  },

  enableUser: async (id: number): Promise<void> => {
    await apiClient.put(`/admin/users/${id}/enable`);
  },

  deleteUser: async (id: number): Promise<void> => {
    await apiClient.delete(`/admin/users/${id}`);
  },

  restoreUser: async (id: number): Promise<void> => {
    await apiClient.put(`/admin/users/${id}/restore`);
  },

  getAccounts: async (
    params?: AdminAccountsQueryParams,
  ): Promise<AdminAccount[]> => {
    const { data } = await apiClient.get<AdminAccount[]>('/admin/accounts', {
      params,
    });
    return data;
  },

  restoreAccount: async (id: number): Promise<void> => {
    await apiClient.put(`/admin/accounts/${id}/restore`);
  },

  getCategories: async (
    params?: AdminCategoriesQueryParams,
  ): Promise<AdminCategory[]> => {
    const { data } = await apiClient.get<AdminCategory[]>(
      '/admin/categories',
      { params },
    );
    return data;
  },

  createCategory: async (
    payload: CreateCategoryRequest,
  ): Promise<AdminCategory> => {
    const { data } = await apiClient.post<AdminCategory>(
      '/admin/categories',
      payload,
    );
    return data;
  },

  updateCategory: async (
    id: number,
    payload: UpdateCategoryRequest,
  ): Promise<AdminCategory> => {
    const { data } = await apiClient.patch<AdminCategory>(
      `/admin/categories/${id}`,
      payload,
    );
    return data;
  },

  deleteCategory: async (id: number): Promise<void> => {
    await apiClient.delete(`/admin/categories/${id}`);
  },

  restoreCategory: async (id: number): Promise<void> => {
    await apiClient.put(`/admin/categories/${id}/restore`);
  },

  seedCategories: async (override = false): Promise<SeedCategoriesResponse> => {
    const { data } = await apiClient.post<SeedCategoriesResponse>(
      '/admin/categories/seed',
      null,
      { params: { override } },
    );
    return data;
  },
};
