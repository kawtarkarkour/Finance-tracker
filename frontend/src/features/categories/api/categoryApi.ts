import { apiClient } from '../../../lib/apiClient';

export type TransactionType = 'INCOME' | 'EXPENSE';

export interface Category {
  id: number;
  name: string;
  type: TransactionType;
}

export interface CategoryPayload {
  name: string;
  type: TransactionType;
}

export const categoryApi = {
  list: () => apiClient.get<Category[]>('/categories'),
  create: (payload: CategoryPayload) => apiClient.post<Category>('/categories', payload),
  update: (id: number, payload: CategoryPayload) =>
    apiClient.put<Category>(`/categories/${id}`, payload),
  remove: (id: number) => apiClient.delete(`/categories/${id}`),
};
