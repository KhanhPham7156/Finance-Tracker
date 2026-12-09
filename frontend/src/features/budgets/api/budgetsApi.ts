import { apiClient } from '@/lib/api-client';
import type {
  Budget,
  BudgetAlert,
  BudgetProgress,
  CreateBudgetRequest,
  UpdateBudgetRequest,
} from '@/types/domain';

export const budgetsApi = {
  getBudgets: async (): Promise<Budget[]> => {
    const { data } = await apiClient.get<Budget[]>('/budgets');
    return data;
  },

  getBudgetProgress: async (id: number): Promise<BudgetProgress> => {
    const { data } = await apiClient.get<BudgetProgress>(
      `/budgets/${id}/progress`,
    );
    return data;
  },

  createBudget: async (payload: CreateBudgetRequest): Promise<Budget> => {
    const { data } = await apiClient.post<Budget>('/budgets', payload);
    return data;
  },

  updateBudget: async (
    id: number,
    payload: UpdateBudgetRequest,
  ): Promise<Budget> => {
    const { data } = await apiClient.put<Budget>(`/budgets/${id}`, payload);
    return data;
  },

  deleteBudget: async (id: number): Promise<void> => {
    await apiClient.delete(`/budgets/${id}`);
  },

  getBudgetAlerts: async (): Promise<BudgetAlert[]> => {
    const { data } = await apiClient.get<BudgetAlert[]>('/budgets/alerts');
    return data;
  },
};
