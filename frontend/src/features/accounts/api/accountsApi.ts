import { apiClient } from '@/lib/api-client';
import type {
  Account,
  CreateAccountRequest,
  UpdateAccountRequest,
} from '@/types/domain';

export const accountsApi = {
  getAccounts: async (): Promise<Account[]> => {
    const { data } = await apiClient.get<Account[]>('/accounts');
    return data;
  },

  getAccountById: async (id: number): Promise<Account> => {
    const { data } = await apiClient.get<Account>(`/accounts/${id}`);
    return data;
  },

  createAccount: async (payload: CreateAccountRequest): Promise<Account> => {
    const { data } = await apiClient.post<Account>('/accounts', payload);
    return data;
  },

  updateAccount: async (
    id: number,
    payload: UpdateAccountRequest,
  ): Promise<Account> => {
    const { data } = await apiClient.patch<Account>(
      `/accounts/${id}`,
      payload,
    );
    return data;
  },

  deleteAccount: async (id: number): Promise<void> => {
    await apiClient.delete(`/accounts/${id}`);
  },
};
