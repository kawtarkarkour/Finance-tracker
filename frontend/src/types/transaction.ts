export type TransactionType = 'INCOME' | 'EXPENSE';

export interface Transaction {
  id: number;
  amount: number;
  description: string;
  transactionDate: string;
  categoryId: number | null;
  categoryName: string | null;
  categoryType: TransactionType | null;
  type: TransactionType;
  createdAt: string;
}
