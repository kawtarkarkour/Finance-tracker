import { apiClient } from '../lib/apiClient';
import type { Transaction } from '../types/transaction';

export interface TransactionPayload {
  amount: number;
  description: string;
  categoryId: number;
  type: 'INCOME' | 'EXPENSE';
}

export const transactionService = {
  list: () => apiClient.get<Transaction[]>('/transactions'),
  create: (payload: TransactionPayload) =>
    apiClient.post<Transaction>('/transactions', payload),
  update: (id: number, payload: TransactionPayload) =>
    apiClient.put<Transaction>(`/transactions/${id}`, payload),
  remove: (id: number) => apiClient.delete(`/transactions/${id}`),
};
