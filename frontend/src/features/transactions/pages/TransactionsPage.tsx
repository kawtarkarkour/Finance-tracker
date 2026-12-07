import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import axios from 'axios';
import {
  LayoutDashboard,
  LogOut,
  Pencil,
  PiggyBank,
  Plus,
  ReceiptText,
  Tags,
  Trash2,
  X,
} from 'lucide-react';
import { authApi } from '../../auth/api/authApi';
import { useAuthStore } from '../../auth/store/authStore';
import { categoryApi, type Category, type TransactionType } from '../../categories/api/categoryApi';
import ThemeToggle from '../../../components/ui/ThemeToggle';
import { transactionService, type TransactionPayload } from '../../../services/transactionService';
import type { Transaction } from '../../../types/transaction';
import './transactions.css';

const mad = new Intl.NumberFormat('fr-MA', {
  style: 'currency',
  currency: 'MAD',
  minimumFractionDigits: 2,
});

const emptyForm = {
  amount: '',
  description: '',
  categoryId: '',
  type: 'EXPENSE' as TransactionType,
};

function getErrorMessage(error: unknown) {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message || 'The request could not be completed.';
  }
  return 'The request could not be completed.';
}

function transactionDate(transaction: Transaction) {
  return new Intl.DateTimeFormat('fr-MA', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  }).format(new Date(`${transaction.transactionDate}T00:00:00`));
}

export default function TransactionsPage() {
  const navigate = useNavigate();
  const clearAuth = useAuthStore((state) => state.clearAuth);
  const firstName = useAuthStore((state) => state.user?.firstName);
  const [transactions, setTransactions] = useState<Transaction[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [deleting, setDeleting] = useState<Transaction | null>(null);
  const [form, setForm] = useState(emptyForm);
  const [typeFilter, setTypeFilter] = useState<'ALL' | TransactionType>('ALL');
  const [categoryFilter, setCategoryFilter] = useState('ALL');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');

  const loadData = async () => {
    setIsLoading(true);
    setError('');
    try {
      const [transactionsResponse, categoriesResponse] = await Promise.all([
        transactionService.list(),
        categoryApi.list(),
      ]);
      setTransactions(transactionsResponse.data);
      setCategories(categoriesResponse.data);
    } catch (loadError) {
      setError(getErrorMessage(loadError));
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    void loadData();
  }, []);

  const filteredTransactions = useMemo(() => {
    return [...transactions]
      .filter((transaction) => typeFilter === 'ALL' || transaction.type === typeFilter)
      .filter((transaction) => categoryFilter === 'ALL'
        || String(transaction.categoryId) === categoryFilter)
      .filter((transaction) => !startDate || transaction.transactionDate >= startDate)
      .filter((transaction) => !endDate || transaction.transactionDate <= endDate)
      .sort((a, b) => b.transactionDate.localeCompare(a.transactionDate));
  }, [transactions, typeFilter, categoryFilter, startDate, endDate]);

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
  };

  const openCreate = () => {
    resetForm();
    setModalOpen(true);
  };

  const openEdit = (transaction: Transaction) => {
    setEditingId(transaction.id);
    setForm({
      amount: String(transaction.amount),
      description: transaction.description || '',
      categoryId: String(transaction.categoryId ?? ''),
      type: transaction.type,
    });
    setModalOpen(true);
  };

  const closeModal = () => {
    if (isSaving) return;
    setModalOpen(false);
    resetForm();
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!form.categoryId || !form.amount) return;

    setIsSaving(true);
    setError('');
    const payload: TransactionPayload = {
      amount: Number(form.amount),
      description: form.description.trim(),
      categoryId: Number(form.categoryId),
      type: form.type,
    };

    try {
      if (editingId === null) {
        await transactionService.create(payload);
      } else {
        await transactionService.update(editingId, payload);
      }
      setModalOpen(false);
      resetForm();
      await loadData();
    } catch (saveError) {
      setError(getErrorMessage(saveError));
    } finally {
      setIsSaving(false);
    }
  };

  const confirmDelete = async () => {
    if (!deleting) return;
    setIsSaving(true);
    setError('');
    try {
      await transactionService.remove(deleting.id);
      setDeleting(null);
      await loadData();
    } catch (deleteError) {
      setError(getErrorMessage(deleteError));
    } finally {
      setIsSaving(false);
    }
  };

  const handleLogout = async () => {
    await authApi.logout().catch(() => undefined);
    clearAuth();
    navigate('/login', { replace: true });
  };

  const clearFilters = () => {
    setTypeFilter('ALL');
    setCategoryFilter('ALL');
    setStartDate('');
    setEndDate('');
  };

  const matchingCategories = categories.filter((category) => category.type === form.type);

  return (
    <main className="transactions-shell">
      <aside className="transactions-sidebar">
        <Link className="transactions-brand" to="/dashboard" aria-label="Finance Tracker dashboard">
          <span>F</span>
          <strong>Finance Tracker</strong>
        </Link>
        <nav className="transactions-nav" aria-label="Primary navigation">
          <Link to="/dashboard"><LayoutDashboard size={18} /><span>Overview</span></Link>
          <Link className="active" to="/transactions"><ReceiptText size={18} /><span>Transactions</span></Link>
          <Link to="/budgets"><PiggyBank size={18} /><span>Budgets</span></Link>
          <Link to="/categories"><Tags size={18} /><span>Categories</span></Link>
        </nav>
        <div className="transactions-user">
          <div className="transactions-avatar" aria-hidden="true">
            {(firstName || 'U').charAt(0).toUpperCase()}
          </div>
          <div>
            <strong>{firstName || 'My account'}</strong>
            <span>Personal ledger</span>
          </div>
          <button type="button" onClick={() => void handleLogout()} aria-label="Log out">
            <LogOut size={17} />
          </button>
        </div>
      </aside>

      <section className="transactions-main">
        <header className="transactions-header">
          <div>
            <p>Personal ledger</p>
            <h1>Transactions</h1>
          </div>
          <div className="transactions-header-actions">
            <ThemeToggle />
            <button className="transactions-add" type="button" onClick={openCreate}>
              <Plus size={17} />
              Add transaction
            </button>
          </div>
        </header>

        {error && (
          <div className="transactions-error" role="alert">
            <span>{error}</span>
            <button type="button" onClick={() => void loadData()}>Try again</button>
          </div>
        )}

        <section className="transactions-filters" aria-label="Transaction filters">
          <label>
            <span>Type</span>
            <select value={typeFilter} onChange={(event) => setTypeFilter(event.target.value as 'ALL' | TransactionType)}>
              <option value="ALL">All types</option>
              <option value="INCOME">Income</option>
              <option value="EXPENSE">Expense</option>
            </select>
          </label>
          <label>
            <span>Category</span>
            <select value={categoryFilter} onChange={(event) => setCategoryFilter(event.target.value)}>
              <option value="ALL">All categories</option>
              {categories.map((category) => (
                <option value={category.id} key={category.id}>{category.name}</option>
              ))}
            </select>
          </label>
          <label>
            <span>From</span>
            <input type="date" value={startDate} onChange={(event) => setStartDate(event.target.value)} />
          </label>
          <label>
            <span>To</span>
            <input type="date" value={endDate} onChange={(event) => setEndDate(event.target.value)} />
          </label>
          <button type="button" onClick={clearFilters}>Clear</button>
        </section>

        <section className="transactions-list ui-card" aria-label="Your transactions">
          {isLoading ? (
            <div className="transactions-loading" role="status">
              {[1, 2, 3, 4, 5].map((item) => <div key={item} />)}
            </div>
          ) : filteredTransactions.length === 0 ? (
            <div className="transactions-empty">
              <ReceiptText size={28} aria-hidden="true" />
              <h2>No transactions found</h2>
              <p>Adjust your filters or add a new entry to begin.</p>
              <button type="button" onClick={openCreate}>Add transaction</button>
            </div>
          ) : (
            <>
              <div className="transactions-table-heading" role="row">
                <span>Description</span>
                <span>Category</span>
                <span>Date</span>
                <span>Amount</span>
                <span aria-label="Actions" />
              </div>
              <div className="transactions-rows">
                {filteredTransactions.map((transaction) => (
                  <article className="transactions-row" key={transaction.id}>
                    <div className="transactions-description">
                      <div className={`transactions-type-icon ${transaction.type.toLowerCase()}`}>
                        {transaction.type === 'INCOME' ? '+' : '-'}
                      </div>
                      <strong>{transaction.description || 'No description'}</strong>
                    </div>
                    <span className={`transactions-category ${transaction.type.toLowerCase()}`}>
                      {transaction.categoryName || 'Uncategorized'}
                    </span>
                    <time dateTime={transaction.transactionDate}>{transactionDate(transaction)}</time>
                    <strong className={`transactions-amount amount ${transaction.type.toLowerCase()}`}>
                      {transaction.type === 'INCOME' ? '+' : '-'}{mad.format(transaction.amount)}
                    </strong>
                    <div className="transactions-actions">
                      <button type="button" onClick={() => openEdit(transaction)} aria-label={`Edit ${transaction.description || 'transaction'}`}>
                        <Pencil size={16} />
                      </button>
                      <button className="delete" type="button" onClick={() => setDeleting(transaction)} aria-label={`Delete ${transaction.description || 'transaction'}`}>
                        <Trash2 size={16} />
                      </button>
                    </div>
                  </article>
                ))}
              </div>
            </>
          )}
        </section>
      </section>

      {modalOpen && (
        <div className="transactions-modal-backdrop" role="presentation" onMouseDown={(event) => {
          if (event.target === event.currentTarget) closeModal();
        }}>
          <section className="transactions-modal" role="dialog" aria-modal="true" aria-labelledby="transaction-modal-title">
            <header>
              <div>
                <p>{editingId === null ? 'New entry' : 'Update entry'}</p>
                <h2 id="transaction-modal-title">{editingId === null ? 'Add transaction' : 'Edit transaction'}</h2>
              </div>
              <button type="button" onClick={closeModal} aria-label="Close modal"><X size={18} /></button>
            </header>
            <form onSubmit={handleSubmit}>
              <label>
                <span>Type</span>
                <select
                  value={form.type}
                  onChange={(event) => setForm((current) => ({
                    ...current,
                    type: event.target.value as TransactionType,
                    categoryId: '',
                  }))}
                >
                  <option value="EXPENSE">Expense</option>
                  <option value="INCOME">Income</option>
                </select>
              </label>
              <label>
                <span>Amount</span>
                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={form.amount}
                  onChange={(event) => setForm((current) => ({ ...current, amount: event.target.value }))}
                  placeholder="0.00"
                  required
                />
              </label>
              <label>
                <span>Category</span>
                <select
                  value={form.categoryId}
                  onChange={(event) => setForm((current) => ({ ...current, categoryId: event.target.value }))}
                  required
                >
                  <option value="">Select a category</option>
                  {matchingCategories.map((category) => (
                    <option value={category.id} key={category.id}>{category.name}</option>
                  ))}
                </select>
              </label>
              <label>
                <span>Description</span>
                <input
                  value={form.description}
                  maxLength={500}
                  onChange={(event) => setForm((current) => ({ ...current, description: event.target.value }))}
                  placeholder="What was this for?"
                />
              </label>
              {matchingCategories.length === 0 && (
                <p className="transactions-note">Create a matching category before adding this transaction.</p>
              )}
              <div className="transactions-modal-actions">
                <button type="button" onClick={closeModal}>Cancel</button>
                <button type="submit" disabled={isSaving || !form.categoryId || !form.amount || matchingCategories.length === 0}>
                  {isSaving ? 'Saving...' : editingId === null ? 'Add transaction' : 'Save changes'}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}

      {deleting && (
        <div className="transactions-modal-backdrop" role="presentation">
          <section className="transactions-confirm" role="alertdialog" aria-modal="true" aria-labelledby="delete-title">
            <h2 id="delete-title">Delete transaction?</h2>
            <p>This entry will be removed from your ledger.</p>
            <div>
              <button type="button" onClick={() => setDeleting(null)} disabled={isSaving}>Cancel</button>
              <button className="danger" type="button" onClick={() => void confirmDelete()} disabled={isSaving}>
                {isSaving ? 'Deleting...' : 'Delete'}
              </button>
            </div>
          </section>
        </div>
      )}

      <nav className="transactions-mobile-nav" aria-label="Mobile navigation">
        <Link to="/dashboard"><LayoutDashboard size={20} /><span>Overview</span></Link>
        <Link className="active" to="/transactions"><ReceiptText size={20} /><span>Transactions</span></Link>
        <Link to="/budgets"><PiggyBank size={20} /><span>Budgets</span></Link>
        <Link to="/categories"><Tags size={20} /><span>Categories</span></Link>
      </nav>
    </main>
  );
}
