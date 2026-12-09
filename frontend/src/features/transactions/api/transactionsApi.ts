import { apiClient } from '@/lib/api-client';
import type {
  CreateTransactionRequest,
  PageResponse,
  Transaction,
  TransactionQueryParams,
  UpdateTransactionRequest,
} from '@/types/domain';

export const transactionsApi = {
  getTransactions: async (
    params?: TransactionQueryParams,
  ): Promise<PageResponse<Transaction>> => {
    const { data } = await apiClient.get<PageResponse<Transaction>>(
      '/transactions',
      { params },
    );
    return data;
  },

  getTransactionById: async (id: number): Promise<Transaction> => {
    const { data } = await apiClient.get<Transaction>(`/transactions/${id}`);
    return data;
  },

  createTransaction: async (
    payload: CreateTransactionRequest,
  ): Promise<Transaction> => {
    const { data } = await apiClient.post<Transaction>(
      '/transactions',
      payload,
    );
    return data;
  },

  updateTransaction: async (
    id: number,
    payload: UpdateTransactionRequest,
  ): Promise<Transaction> => {
    const { data } = await apiClient.put<Transaction>(
      `/transactions/${id}`,
      payload,
    );
    return data;
  },

  deleteTransaction: async (id: number): Promise<void> => {
    await apiClient.delete(`/transactions/${id}`);
  },
};
