import { Link, useLocation, useNavigate } from 'react-router-dom';
import { LayoutDashboard, LogOut, PiggyBank, ReceiptText, Settings, Tags } from 'lucide-react';
import { authApi } from '../../features/auth/api/authApi';
import { useAuthStore } from '../../features/auth/store/authStore';
import './finance-navigation.css';

const navigationItems = [
  { label: 'Overview', path: '/dashboard', Icon: LayoutDashboard },
  { label: 'Transactions', path: '/transactions', Icon: ReceiptText },
  { label: 'Budgets', path: '/budgets', Icon: PiggyBank },
  { label: 'Categories', path: '/categories', Icon: Tags },
  { label: 'Settings', path: '/settings', Icon: Settings },
];

export default function FinanceNavigation() {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const clearAuth = useAuthStore((state) => state.clearAuth);
  const greetingName = useAuthStore((state) => state.greetingName);
  const firstName = useAuthStore((state) => state.user?.firstName);
  const userName = greetingName || firstName || 'My account';

  const handleLogout = async () => {
    await authApi.logout().catch(() => undefined);
    clearAuth();
    navigate('/login', { replace: true });
  };

  return (
    <>
      <aside className="finance-navigation">
        <Link className="finance-navigation__brand" to="/dashboard" aria-label="Finance Tracker dashboard">
          <span className="finance-navigation__brand-mark">F</span>
          <span>Finance Tracker</span>
        </Link>
        <nav className="finance-navigation__links" aria-label="Primary navigation">
          {navigationItems.map(({ label, path, Icon }) => (
            <Link
              className="finance-navigation__link"
              to={path}
              key={path}
              aria-current={pathname === path ? 'page' : undefined}
            >
              <Icon size={18} aria-hidden="true" />
              <span>{label}</span>
            </Link>
          ))}
        </nav>
        <div className="finance-navigation__user">
          <div className="finance-navigation__avatar" aria-hidden="true">
            {userName.charAt(0).toUpperCase()}
          </div>
          <div className="finance-navigation__user-copy">
            <strong>{userName}</strong>
            <span>Personal ledger</span>
          </div>
          <button type="button" onClick={() => void handleLogout()} aria-label="Log out">
            <LogOut size={17} aria-hidden="true" />
          </button>
        </div>
      </aside>
      <nav className="finance-navigation-mobile" aria-label="Mobile navigation">
        {navigationItems.map(({ label, path, Icon }) => (
          <Link
            to={path}
            key={path}
            aria-current={pathname === path ? 'page' : undefined}
          >
            <Icon size={20} aria-hidden="true" />
            <span>{label}</span>
          </Link>
        ))}
      </nav>
    </>
  );
}
