import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { statisticsApi, type Statistics } from '../api/statisticsApi';
import { authApi } from '../../auth/api/authApi';
import { useAuthStore } from '../../auth/store/authStore';
import './dashboard.css';

const today = new Date();
const currentMonth = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`;
const currency = new Intl.NumberFormat(undefined, { style: 'currency', currency: 'EUR' });

function monthLabel(month: string) {
  return new Intl.DateTimeFormat(undefined, { month: 'short', year: '2-digit' })
    .format(new Date(`${month.slice(0, 7)}-01T00:00:00`));
}

export default function DashboardPage() {
  const navigate = useNavigate();
  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const [selectedMonth, setSelectedMonth] = useState(currentMonth);
  const [statistics, setStatistics] = useState<Statistics | null>(null);
  const [isLoadingStatistics, setIsLoadingStatistics] = useState(true);
  const [statisticsError, setStatisticsError] = useState('');
  const greetingName = useAuthStore((state) => state.greetingName);
  const firstName = useAuthStore((state) => state.user?.firstName);
  const clearAuth = useAuthStore((state) => state.clearAuth);

  useEffect(() => {
    let active = true;
    const [year, month] = selectedMonth.split('-').map(Number);

    setIsLoadingStatistics(true);
    setStatisticsError('');
    statisticsApi.get(year, month)
      .then((response) => {
        if (active) setStatistics(response.data);
      })
      .catch(() => {
        if (active) setStatisticsError('Statistics could not be loaded. Please try again.');
      })
      .finally(() => {
        if (active) setIsLoadingStatistics(false);
      });

    return () => { active = false; };
  }, [selectedMonth]);

  const handleLogout = async () => {
    setIsLoggingOut(true);
    await authApi.logout().catch(() => undefined).finally(() => {
      clearAuth();
      navigate('/login', { replace: true });
    });
  };

  return (
    <main className="dashboard-page">
      <header className="dashboard-header">
        <h1>Welcome, {greetingName || firstName || 'there'}!</h1>
        <nav className="dashboard-nav" aria-label="Dashboard navigation">
          <Link to="/categories">Categories</Link>
          <Link to="/budgets">Budgets</Link>
          <button type="button" onClick={handleLogout} disabled={isLoggingOut}>
            {isLoggingOut ? 'Logging out...' : 'Log out'}
          </button>
        </nav>
      </header>

      {statisticsError && <p className="dashboard-error" role="alert">{statisticsError}</p>}
      {isLoadingStatistics ? (
        <p className="dashboard-status" role="status">Loading statistics...</p>
      ) : statistics ? (
        <>
          <section className="dashboard-summary" aria-label="Monthly summary">
            <div className="dashboard-total dashboard-total-income">
              <span>Total income</span>
              <strong>{currency.format(statistics.monthlySummary.totalIncome)}</strong>
            </div>
            <div className="dashboard-total dashboard-total-expense">
              <span>Total expenses</span>
              <strong>{currency.format(statistics.monthlySummary.totalExpenses)}</strong>
            </div>
            <div className="dashboard-total">
              <span>Net balance</span>
              <strong>{currency.format(statistics.monthlySummary.netBalance)}</strong>
            </div>
          </section>

          <div className="dashboard-content-grid">
            <section className="dashboard-section" aria-labelledby="trend-title">
              <div className="dashboard-section-heading">
                <h2 id="trend-title">Monthly trend</h2>
                <label className="dashboard-month-picker">
                  Summary month
                  <input
                    type="month"
                    value={selectedMonth}
                    onChange={(event) => setSelectedMonth(event.target.value)}
                  />
                </label>
              </div>
              {(() => {
                const peak = Math.max(
                  1,
                  ...statistics.monthlyTrend.flatMap((item) => [item.totalIncome, item.totalExpenses]),
                );
                return (
                  <div className="dashboard-chart" aria-label="Income and expenses over the last six months">
                    {statistics.monthlyTrend.map((item) => (
                      <div className="dashboard-chart-row" key={item.month}>
                        <span className="dashboard-chart-month">{monthLabel(item.month)}</span>
                        <div className="dashboard-chart-bars">
                          <div className="dashboard-chart-track" aria-label={`Income ${currency.format(item.totalIncome)}`}>
                            <div className="dashboard-chart-bar dashboard-chart-bar-income" style={{ width: `${(item.totalIncome / peak) * 100}%` }} />
                          </div>
                          <div className="dashboard-chart-track" aria-label={`Expenses ${currency.format(item.totalExpenses)}`}>
                            <div className="dashboard-chart-bar dashboard-chart-bar-expense" style={{ width: `${(item.totalExpenses / peak) * 100}%` }} />
                          </div>
                        </div>
                      </div>
                    ))}
                    <div className="dashboard-chart-legend">
                      <span><i className="dashboard-legend-dot dashboard-legend-income" />Income</span>
                      <span><i className="dashboard-legend-dot dashboard-legend-expense" />Expenses</span>
                    </div>
                  </div>
                );
              })()}
            </section>

            <div className="dashboard-side-sections">
              <section className="dashboard-section" aria-labelledby="breakdown-title">
                <div className="dashboard-section-heading">
                  <h2 id="breakdown-title">Expense categories</h2>
                  <span>{monthLabel(statistics.monthlySummary.month)}</span>
                </div>
                {statistics.categoryBreakdown.length === 0 ? (
                  <p className="dashboard-empty">No expenses recorded this month.</p>
                ) : (
                  <ul className="dashboard-list">
                    {statistics.categoryBreakdown.map((category) => (
                      <li key={category.categoryId}>
                        <span>{category.categoryName}</span>
                        <strong>{currency.format(category.total)}</strong>
                      </li>
                    ))}
                  </ul>
                )}
              </section>

              <section className="dashboard-section dashboard-top-section" aria-labelledby="top-categories-title">
                <div className="dashboard-section-heading">
                  <h2 id="top-categories-title">Top spending</h2>
                  <span>This month</span>
                </div>
                {statistics.topSpendingCategories.length === 0 ? (
                  <p className="dashboard-empty">No spending recorded this month.</p>
                ) : (
                  <ol className="dashboard-list">
                    {statistics.topSpendingCategories.map((category) => (
                      <li key={category.categoryId}>
                        <span>{category.categoryName}</span>
                        <strong>{currency.format(category.total)}</strong>
                      </li>
                    ))}
                  </ol>
                )}
              </section>
            </div>
          </div>
        </>
      ) : null}
    </main>
  );
}
