import { apiClient } from '../../../lib/apiClient';

export interface MonthlySummary {
  month: string;
  totalIncome: number;
  totalExpenses: number;
  netBalance: number;
}

export interface CategoryTotal {
  categoryId: number;
  categoryName: string;
  total: number;
}

export interface MonthlyTrend {
  month: string;
  totalIncome: number;
  totalExpenses: number;
}

export interface Statistics {
  monthlySummary: MonthlySummary;
  categoryBreakdown: CategoryTotal[];
  monthlyTrend: MonthlyTrend[];
  topSpendingCategories: CategoryTotal[];
}

export const statisticsApi = {
  get: (year: number, month: number) =>
    apiClient.get<Statistics>('/statistics', { params: { year, month } }),
};
