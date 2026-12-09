import { apiClient } from '@/lib/api-client';
import type {
  AnalyticsSummary,
  AnalyticsSummaryParams,
  BalanceHistory,
  BalanceHistoryParams,
  CategoryAnalytics,
  CategoryAnalyticsParams,
  PeriodComparison,
  PeriodComparisonParams,
  TopCategories,
  TopCategoriesParams,
} from '@/types/domain';

export const analyticsApi = {
  getSummary: async (
    params?: AnalyticsSummaryParams,
  ): Promise<AnalyticsSummary> => {
    const { data } = await apiClient.get<AnalyticsSummary>(
      '/analytics/summary',
      { params },
    );
    return data;
  },

  getCategoryBreakdown: async (
    params?: CategoryAnalyticsParams,
  ): Promise<CategoryAnalytics> => {
    const { data } = await apiClient.get<CategoryAnalytics>(
      '/analytics/categories',
      { params },
    );
    return data;
  },

  getBalanceHistory: async (
    params?: BalanceHistoryParams,
  ): Promise<BalanceHistory> => {
    const { data } = await apiClient.get<BalanceHistory>(
      '/analytics/balance-history',
      { params },
    );
    return data;
  },

  getTopCategories: async (
    params?: TopCategoriesParams,
  ): Promise<TopCategories> => {
    const { data } = await apiClient.get<TopCategories>(
      '/analytics/top-categories',
      { params },
    );
    return data;
  },

  getComparison: async (
    params?: PeriodComparisonParams,
  ): Promise<PeriodComparison> => {
    const { data } = await apiClient.get<PeriodComparison>(
      '/analytics/comparison',
      { params },
    );
    return data;
  },
};
