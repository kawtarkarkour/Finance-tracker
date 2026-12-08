import { useEffect, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import axios from 'axios';
import { categoryApi, type Category, type TransactionType } from '../api/categoryApi';
import FinanceNavigation from '../../../components/layout/FinanceNavigation';
import ThemeToggle from '../../../components/ui/ThemeToggle';
import './categories.css';

const emptyForm = { name: '', type: 'EXPENSE' as TransactionType };

function getErrorMessage(error: unknown) {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message || 'The request could not be completed.';
  }
  return 'The request could not be completed.';
}

export default function CategoriesPage() {
  const [categories, setCategories] = useState<Category[]>([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState('');

  const loadCategories = async () => {
    setIsLoading(true);
    try {
      const response = await categoryApi.list();
      setCategories(response.data);
      setError('');
    } catch (loadError) {
      setError(getErrorMessage(loadError));
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    void loadCategories();
  }, []);

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setIsSaving(true);
    setError('');
    try {
      if (editingId === null) {
        await categoryApi.create({ name: form.name.trim(), type: form.type });
      } else {
        await categoryApi.update(editingId, { name: form.name.trim(), type: form.type });
      }
      resetForm();
      await loadCategories();
    } catch (saveError) {
      setError(getErrorMessage(saveError));
    } finally {
      setIsSaving(false);
    }
  };

  const handleEdit = (category: Category) => {
    setEditingId(category.id);
    setForm({ name: category.name, type: category.type });
    setError('');
  };

  const handleDelete = async (category: Category) => {
    if (!window.confirm(`Delete the ${category.name} category?`)) return;
    setError('');
    try {
      await categoryApi.remove(category.id);
      if (editingId === category.id) resetForm();
      await loadCategories();
    } catch (deleteError) {
      setError(getErrorMessage(deleteError));
    }
  };

  return (
    <main className="categories-page">
      <FinanceNavigation />
      <header className="categories-header">
        <div>
          <Link className="categories-back" to="/dashboard">Dashboard</Link>
          <h1>Categories</h1>
        </div>
        <div className="categories-header-actions">
          <p>Organize your income and expenses.</p>
          <ThemeToggle />
        </div>
      </header>

      <section className="categories-layout" aria-label="Category management">
        <form className="category-form" onSubmit={handleSubmit}>
          <h2>{editingId === null ? 'Add category' : 'Edit category'}</h2>
          <label htmlFor="category-name">Name</label>
          <input
            id="category-name"
            maxLength={100}
            value={form.name}
            onChange={(event) => setForm((current) => ({ ...current, name: event.target.value }))}
            placeholder="e.g. Groceries"
            required
          />
          <label htmlFor="category-type">Type</label>
          <select
            id="category-type"
            value={form.type}
            onChange={(event) => setForm((current) => ({ ...current, type: event.target.value as TransactionType }))}
          >
            <option value="EXPENSE">Expense</option>
            <option value="INCOME">Income</option>
          </select>
          {error && <p className="category-error" role="alert">{error}</p>}
          <div className="category-form-actions">
            <button type="submit" disabled={isSaving || !form.name.trim()}>
              {isSaving ? 'Saving...' : editingId === null ? 'Create category' : 'Save changes'}
            </button>
            {editingId !== null && (
              <button className="category-cancel" type="button" onClick={resetForm}>
                Cancel
              </button>
            )}
          </div>
        </form>

        <section className="category-list" aria-label="Your categories">
          <div className="category-list-heading">
            <h2>Your categories</h2>
            <span>{categories.length}</span>
          </div>
          {isLoading ? (
            <p className="category-empty" role="status">Loading categories...</p>
          ) : categories.length === 0 ? (
            <p className="category-empty">No categories yet. Add one to get started.</p>
          ) : (
            <ul>
              {categories.map((category) => (
                <li className="category-row" key={category.id}>
                  <div>
                    <strong>{category.name}</strong>
                    <span className={`category-type category-type-${category.type.toLowerCase()}`}>
                      {category.type === 'INCOME' ? 'Income' : 'Expense'}
                    </span>
                  </div>
                  <div className="category-row-actions">
                    <button type="button" onClick={() => handleEdit(category)} aria-label={`Edit ${category.name}`}>
                      Edit
                    </button>
                    <button
                      className="category-delete"
                      type="button"
                      onClick={() => void handleDelete(category)}
                      aria-label={`Delete ${category.name}`}
                    >
                      Delete
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      </section>
    </main>
  );
}
