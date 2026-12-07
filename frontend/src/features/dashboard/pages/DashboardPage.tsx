import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  LayoutDashboard,
  LogOut,
  PiggyBank,
  ReceiptText,
  Tags,
  WalletCards,
} from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { authApi } from '../../auth/api/authApi';
import { useAuthStore } from '../../auth/store/authStore';
import { budgetApi, type Budget } from '../../budgets/api/budgetApi';
import ThemeToggle from '../../../components/ui/ThemeToggle';
import { transactionService } from '../../../services/transactionService';
import type { Transaction } from '../../../types/transaction';
import { statisticsApi, type Statistics } from '../api/statisticsApi';
import './dashboard.css';

const mad = new Intl.NumberFormat('fr-MA', {
  style: 'currency',
  currency: 'MAD',
  minimumFractionDigits: 2,
});
const today = new Date();
const currentMonth = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`;

function monthLabel(month: string) {
  return new Intl.DateTimeFormat('fr-MA', { month: 'short', year: 'numeric' })
    .format(new Date(`${month.slice(0, 7)}-01T00:00:00`));
}

function shortMonth(month: string) {
  return new Intl.DateTimeFormat('fr-MA', { month: 'short' })
    .format(new Date(`${month.slice(0, 7)}-01T00:00:00`));
}

export default function DashboardPage() {
  const navigate = useNavigate();
  const clearAuth = useAuthStore((state) => state.clearAuth);
  const greetingName = useAuthStore((state) => state.greetingName);
  const firstName = useAuthStore((state) => state.user?.firstName);
  const [selectedMonth, setSelectedMonth] = useState(currentMonth);
  const [statistics, setStatistics] = useState<Statistics | null>(null);
  const [transactions, setTransactions] = useState<Transaction[]>([]);
  const [budgets, setBudgets] = useState<Budget[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState('');
  const [isLoggingOut, setIsLoggingOut] = useState(false);

  useEffect(() => {
    let active = true;
    const [year, month] = selectedMonth.split('-').map(Number);

    setIsLoading(true);
    setError('');
    Promise.all([
      statisticsApi.get(year, month),
      transactionService.list(),
      budgetApi.list(),
    ])
      .then(([statisticsResponse, transactionsResponse, budgetsResponse]) => {
        if (!active) return;
        setStatistics(statisticsResponse.data);
        setTransactions(transactionsResponse.data);
        setBudgets(budgetsResponse.data);
      })
      .catch(() => {
        if (active) setError('We could not load your ledger. Please try again.');
      })
      .finally(() => {
        if (active) setIsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [selectedMonth]);

  const recentTransactions = useMemo(
    () => [...transactions]
      .sort((a, b) => b.transactionDate.localeCompare(a.transactionDate))
      .slice(0, 5),
    [transactions],
  );

  const handleLogout = async () => {
    setIsLoggingOut(true);
    await authApi.logout().catch(() => undefined);
    clearAuth();
    navigate('/login', { replace: true });
  };

  const pieColors = ['#0F766E', '#E9A23B', '#2F9E6B', '#D9533B', '#6B7A7F', '#9A7A42'];
  const monthlyData = statistics?.monthlyTrend.map((item) => ({
    month: shortMonth(item.month),
    income: Number(item.totalIncome),
    expenses: Number(item.totalExpenses),
  })) ?? [];

  const pieData = statistics?.categoryBreakdown.map((item) => ({
    name: item.categoryName,
    value: Number(item.total),
  })) ?? [];

  const monthBudgets = budgets.filter((budget) => budget.month.slice(0, 7) === selectedMonth);

  return (
    <main className="dashboard-shell">
      <aside className="dashboard-sidebar">
        <Link className="dashboard-brand" to="/dashboard" aria-label="Finance Tracker dashboard">
          <span className="dashboard-brand-mark">F</span>
          <span>Finance Tracker</span>
        </Link>

        <nav className="dashboard-nav" aria-label="Primary navigation">
          <Link className="dashboard-nav-link active" to="/dashboard">
            <LayoutDashboard size={18} /><span>Overview</span>
          </Link>
          <Link className="dashboard-nav-link" to="/transactions">
            <ReceiptText size={18} /><span>Transactions</span>
          </Link>
          <Link className="dashboard-nav-link" to="/budgets">
            <PiggyBank size={18} /><span>Budgets</span>
          </Link>
          <Link className="dashboard-nav-link" to="/categories">
            <Tags size={18} /><span>Categories</span>
          </Link>
        </nav>

        <div className="dashboard-user">
          <div className="dashboard-avatar" aria-hidden="true">
            {(firstName || greetingName || 'U').charAt(0).toUpperCase()}
          </div>
          <div>
            <strong>{greetingName || firstName || 'My account'}</strong>
            <span>Personal ledger</span>
          </div>
          <button type="button" onClick={() => void handleLogout()} disabled={isLoggingOut} aria-label="Log out">
            <LogOut size={17} />
          </button>
        </div>
      </aside>

      <section className="dashboard-main">
        <header className="dashboard-header">
          <div>
            <p className="dashboard-eyebrow">Personal ledger</p>
            <h1>Good morning, {firstName || greetingName || 'there'}</h1>
          </div>
          <div className="dashboard-header-actions">
            <label className="dashboard-month-picker">
              <span>Viewing</span>
              <input
                type="month"
                value={selectedMonth}
                onChange={(event) => setSelectedMonth(event.target.value)}
              />
            </label>
            <ThemeToggle />
          </div>
        </header>

        {error && (
          <div className="dashboard-error" role="alert">
            <span>{error}</span>
            <button type="button" onClick={() => setSelectedMonth((month) => month)}>Try again</button>
          </div>
        )}

        {isLoading ? (
          <div className="dashboard-skeleton" role="status" aria-label="Loading dashboard">
            <div className="summary-skeleton">
              {[1, 2, 3].map((item) => <div className="ui-card" key={item} />)}
            </div>
            <div className="content-skeleton">
              <div className="ui-card" />
              <div className="ui-card" />
            </div>
          </div>
        ) : statistics ? (
          <>
            <section className="dashboard-summary" aria-label="Monthly summary">
              <article className="dashboard-summary-card ui-card">
                <span className="dashboard-card-label">Income</span>
                <strong className="amount income">{mad.format(statistics.monthlySummary.totalIncome)}</strong>
                <small>For {monthLabel(statistics.monthlySummary.month)}</small>
              </article>
              <article className="dashboard-summary-card ui-card">
                <span className="dashboard-card-label">Expenses</span>
                <strong className="amount expense">{mad.format(statistics.monthlySummary.totalExpenses)}</strong>
                <small>For {monthLabel(statistics.monthlySummary.month)}</small>
              </article>
              <article className="dashboard-summary-card ui-card balance">
                <span className="dashboard-card-label">Balance</span>
                <strong className="amount">{mad.format(statistics.monthlySummary.netBalance)}</strong>
                <small>Available this month</small>
              </article>
            </section>

            <section className="dashboard-grid">
              <article className="dashboard-panel ui-card pie-panel">
                <div className="dashboard-panel-heading">
                  <div>
                    <p>Distribution</p>
                    <h2>Spending by category</h2>
                  </div>
                </div>
                {pieData.length === 0 ? (
                  <div className="dashboard-empty">
                    <p>No spending recorded this month.</p>
                    <Link className="dashboard-cta" to="/dashboard">Add a transaction</Link>
                  </div>
                ) : (
                  <div className="dashboard-pie">
                    <ResponsiveContainer width="100%" height={260}>
                      <PieChart>
                        <Pie data={pieData} dataKey="value" nameKey="name" innerRadius={66} outerRadius={96} paddingAngle={3}>
                          {pieData.map((entry, index) => (
                            <Cell key={entry.name} fill={pieColors[index % pieColors.length]} />
                          ))}
                        </Pie>
                        <Tooltip formatter={(value) => mad.format(Number(value))} />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                )}
              </article>

              <article className="dashboard-panel ui-card bar-panel">
                <div className="dashboard-panel-heading">
                  <div>
                    <p>Six-month view</p>
                    <h2>Money flow</h2>
                  </div>
                  <BarChart3 size={20} aria-hidden="true" />
                </div>
                {monthlyData.length === 0 ? (
                  <div className="dashboard-empty">
                    <p>Monthly activity will appear here.</p>
                  </div>
                ) : (
                  <ResponsiveContainer width="100%" height={260}>
                    <BarChart data={monthlyData} barGap={5} margin={{ top: 12, right: 4, left: -20, bottom: 0 }}>
                      <CartesianGrid stroke="var(--border)" strokeDasharray="2 6" vertical={false} />
                      <XAxis dataKey="month" tickLine={false} axisLine={false} tick={{ fill: 'var(--muted)', fontSize: 12 }} />
                      <YAxis tickLine={false} axisLine={false} tick={{ fill: 'var(--muted)', fontSize: 11 }} />
                      <Tooltip cursor={{ fill: 'rgba(15,118,110,.05)' }} formatter={(value) => mad.format(Number(value))} />
                      <Bar dataKey="income" fill="var(--income)" radius={[5, 5, 0, 0]} />
                      <Bar dataKey="expenses" fill="var(--expense)" radius={[5, 5, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                )}
              </article>

              <article className="dashboard-panel ui-card budget-panel">
                <div className="dashboard-panel-heading">
                  <div>
                    <p>Monthly limits</p>
                    <h2>Budget progress</h2>
                  </div>
                  <Link to="/budgets" aria-label="Manage budgets">Manage</Link>
                </div>
                {monthBudgets.length === 0 ? (
                  <div className="dashboard-empty">
                    <p>No budgets set for this month.</p>
                    <Link className="dashboard-cta" to="/budgets">Create a budget</Link>
                  </div>
                ) : (
                  <div className="dashboard-budget-list">
                    {monthBudgets.map((budget) => {
                      const spent = statistics.categoryBreakdown
                        .filter((item) => item.categoryId === budget.categoryId)
                        .reduce((sum, item) => sum + Number(item.total), 0);
                      const limit = Number(budget.amount);
                      const percent = limit === 0 ? 0 : Math.min((spent / limit) * 100, 100);
                      const state = spent > limit ? 'over' : percent >= 80 ? 'warning' : 'ok';
                      return (
                        <div className="dashboard-budget" key={budget.id}>
                          <div className="dashboard-budget-label">
                            <span>{budget.categoryName}</span>
                            <strong className="amount">{mad.format(spent)} / {mad.format(limit)}</strong>
                          </div>
                          <div className="dashboard-progress" aria-label={`${budget.categoryName}: ${Math.round(percent)}% of budget`}>
                            <span className={state} style={{ width: `${percent}%` }} />
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </article>

              <article className="dashboard-panel ui-card transactions-panel">
                <div className="dashboard-panel-heading">
                  <div>
                    <p>Latest activity</p>
                    <h2>Recent transactions</h2>
                  </div>
                  <WalletCards size={20} aria-hidden="true" />
                </div>
                {recentTransactions.length === 0 ? (
                  <div className="dashboard-empty">
                    <p>No transactions yet.</p>
                    <Link className="dashboard-cta" to="/dashboard">Add one</Link>
                  </div>
                ) : (
                  <div className="dashboard-transactions">
                    {recentTransactions.map((transaction) => (
                      <div className="dashboard-transaction" key={transaction.id}>
                        <div className={`dashboard-transaction-icon ${transaction.type.toLowerCase()}`}>
                          {transaction.type === 'INCOME' ? '+' : '-'}
                        </div>
                        <div className="dashboard-transaction-copy">
                          <strong>{transaction.description || transaction.categoryName || 'Transaction'}</strong>
                          <span>{transaction.categoryName || 'Uncategorized'} · {monthLabel(transaction.transactionDate)}</span>
                        </div>
                        <strong className={`amount ${transaction.type.toLowerCase()}`}>
                          {transaction.type === 'INCOME' ? '+' : '-'}{mad.format(transaction.amount)}
                        </strong>
                      </div>
                    ))}
                  </div>
                )}
              </article>
            </section>
          </>
        ) : null}
      </section>

      <nav className="dashboard-mobile-nav" aria-label="Mobile navigation">
        <Link className="active" to="/dashboard"><LayoutDashboard size={20} /><span>Overview</span></Link>
        <Link to="/transactions"><ReceiptText size={20} /><span>Transactions</span></Link>
        <Link to="/budgets"><PiggyBank size={20} /><span>Budgets</span></Link>
        <Link to="/categories"><Tags size={20} /><span>Categories</span></Link>
      </nav>
    </main>
  );
}
