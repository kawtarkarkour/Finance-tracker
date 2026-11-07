import { apiClient } from '../../../lib/apiClient';

export interface Budget {
  id: number;
  amount: number;
  month: string;
  categoryId: number;
  categoryName: string;
}

export interface BudgetPayload {
  amount: number;
  month: string;
  categoryId: number;
}

export const budgetApi = {
  list: () => apiClient.get<Budget[]>('/budgets'),
  create: (payload: BudgetPayload) => apiClient.post<Budget>('/budgets', payload),
  update: (id: number, payload: BudgetPayload) =>
    apiClient.put<Budget>(`/budgets/${id}`, payload),
  remove: (id: number) => apiClient.delete(`/budgets/${id}`),
};
