import { useEffect, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import axios from 'axios';
import { categoryApi, type Category } from '../../categories/api/categoryApi';
import { budgetApi, type Budget } from '../api/budgetApi';
import { statisticsApi, type Statistics } from '../../dashboard/api/statisticsApi';
import FinanceNavigation from '../../../components/layout/FinanceNavigation';
import ThemeToggle from '../../../components/ui/ThemeToggle';
import './budgets.css';

const today = new Date();
const currentMonth = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`;
const emptyForm = { amount: '', month: currentMonth, categoryId: '' };
const mad = new Intl.NumberFormat('fr-MA', {
  style: 'currency',
  currency: 'MAD',
  minimumFractionDigits: 2,
});

function getErrorMessage(error: unknown) {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message || 'The request could not be completed.';
  }
  return 'The request could not be completed.';
}

function monthLabel(month: string) {
  return new Intl.DateTimeFormat(undefined, { month: 'long', year: 'numeric' })
    .format(new Date(`${month.slice(0, 7)}-01T00:00:00`));
}

export default function BudgetsPage() {
  const [budgets, setBudgets] = useState<Budget[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState('');
  const [statistics, setStatistics] = useState<Statistics | null>(null);

  const loadData = async () => {
    setIsLoading(true);
    try {
      const [year, month] = currentMonth.split('-').map(Number);
      const [budgetResponse, categoryResponse, statisticsResponse] = await Promise.all([
        budgetApi.list(),
        categoryApi.list(),
        statisticsApi.get(year, month),
      ]);
      setBudgets(budgetResponse.data);
      setCategories(categoryResponse.data.filter((category) => category.type === 'EXPENSE'));
      setStatistics(statisticsResponse.data);
      setError('');
    } catch (loadError) {
      setError(getErrorMessage(loadError));
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    void loadData();
  }, []);

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!form.categoryId) return;

    setIsSaving(true);
    setError('');
    const payload = {
      amount: Number(form.amount),
      month: `${form.month}-01`,
      categoryId: Number(form.categoryId),
    };

    try {
      if (editingId === null) {
        await budgetApi.create(payload);
      } else {
        await budgetApi.update(editingId, payload);
      }
      resetForm();
      await loadData();
    } catch (saveError) {
      setError(getErrorMessage(saveError));
    } finally {
      setIsSaving(false);
    }
  };

  const handleEdit = (budget: Budget) => {
    setEditingId(budget.id);
    setForm({
      amount: String(budget.amount),
      month: budget.month.slice(0, 7),
      categoryId: String(budget.categoryId),
    });
    setError('');
  };

  const handleDelete = async (budget: Budget) => {
    if (!window.confirm(`Delete the ${budget.categoryName} budget for ${monthLabel(budget.month)}?`)) return;
    setError('');
    try {
      await budgetApi.remove(budget.id);
      if (editingId === budget.id) resetForm();
      await loadData();
    } catch (deleteError) {
      setError(getErrorMessage(deleteError));
    }
  };

  return (
    <main className="budgets-page">
      <FinanceNavigation />
      <header className="budgets-header">
        <div>
          <Link className="budgets-back" to="/dashboard">Dashboard</Link>
          <h1>Budgets</h1>
        </div>
        <div className="budgets-header-actions">
          <p>Set a monthly limit for each expense category.</p>
          <ThemeToggle />
        </div>
      </header>

      <section className="budgets-layout" aria-label="Budget management">
        <form className="budget-form" onSubmit={handleSubmit}>
          <h2>{editingId === null ? 'Add budget' : 'Edit budget'}</h2>
          <label htmlFor="budget-category">Expense category</label>
          <select
            id="budget-category"
            value={form.categoryId}
            onChange={(event) => setForm((current) => ({ ...current, categoryId: event.target.value }))}
            required
          >
            <option value="">Select a category</option>
            {categories.map((category) => (
              <option value={category.id} key={category.id}>{category.name}</option>
            ))}
          </select>
          <label htmlFor="budget-amount">Monthly limit</label>
          <input
            id="budget-amount"
            type="number"
            min="0.01"
            step="0.01"
            value={form.amount}
            onChange={(event) => setForm((current) => ({ ...current, amount: event.target.value }))}
            required
          />
          <label htmlFor="budget-month">Month</label>
          <input
            id="budget-month"
            type="month"
            value={form.month}
            onChange={(event) => setForm((current) => ({ ...current, month: event.target.value }))}
            required
          />
          {error && <p className="budget-error" role="alert">{error}</p>}
          <div className="budget-form-actions">
            <button type="submit" disabled={isSaving || categories.length === 0}>
              {isSaving ? 'Saving...' : editingId === null ? 'Create budget' : 'Save changes'}
            </button>
            {editingId !== null && (
              <button className="budget-cancel" type="button" onClick={resetForm}>Cancel</button>
            )}
          </div>
          {categories.length === 0 && (
            <p className="budget-note">Create an expense category before setting a budget.</p>
          )}
        </form>

        <section className="budget-list" aria-label="Your budgets">
          <div className="budget-list-heading">
            <h2>Your budgets</h2>
            <span>{budgets.length}</span>
          </div>
          {isLoading ? (
            <p className="budget-empty" role="status">Loading budgets...</p>
          ) : budgets.length === 0 ? (
            <p className="budget-empty">No budgets yet. Add one to get started.</p>
          ) : (
            <ul>
              {budgets.map((budget) => (
                (() => {
                  const limit = Number(budget.amount);
                  const isCurrentMonth = budget.month.slice(0, 7) === currentMonth;
                  const spent = isCurrentMonth
                    ? statistics?.categoryBreakdown
                        .filter((item) => item.categoryId === budget.categoryId)
                        .reduce((sum, item) => sum + Number(item.total), 0) ?? 0
                    : 0;
                  const percent = limit === 0 ? 0 : Math.min((spent / limit) * 100, 100);
                  const state = spent > limit ? 'over' : percent >= 80 ? 'warning' : 'ok';
                  return (
                    <li className="budget-row" key={budget.id}>
                      <div className="budget-details">
                        <strong>{budget.categoryName}</strong>
                        <span>{monthLabel(budget.month)}</span>
                      </div>
                      <div className="budget-progress-block">
                        <div className="budget-progress-label">
                          <span className={`budget-status ${state}`}>
                            {state === 'over' ? 'Over budget' : state === 'warning' ? 'Near limit' : 'On track'}
                          </span>
                          <strong className="budget-amount amount">
                            {mad.format(spent)} / {mad.format(limit)}
                          </strong>
                        </div>
                        <div className="budget-progress" aria-label={`${budget.categoryName}: ${Math.round(percent)}% used`}>
                          <span className={state} style={{ width: `${percent}%` }} />
                        </div>
                      </div>
                      <div className="budget-row-actions">
                        <button type="button" onClick={() => handleEdit(budget)} aria-label={`Edit ${budget.categoryName} budget`}>Edit</button>
                        <button className="budget-delete" type="button" onClick={() => void handleDelete(budget)} aria-label={`Delete ${budget.categoryName} budget`}>Delete</button>
                      </div>
                    </li>
                  );
                })()
              ))}
            </ul>
          )}
        </section>
      </section>
    </main>
  );
}
