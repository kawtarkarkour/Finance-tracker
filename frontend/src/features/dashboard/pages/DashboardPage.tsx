import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authApi } from '../../auth/api/authApi';
import { useAuthStore } from '../../auth/store/authStore';

export default function DashboardPage() {
  const navigate = useNavigate();
  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const greetingName = useAuthStore((state) => state.greetingName);
  const firstName = useAuthStore((state) => state.user?.firstName);
  const clearAuth = useAuthStore((state) => state.clearAuth);

  const handleLogout = async () => {
    setIsLoggingOut(true);
    await authApi.logout().catch(() => undefined).finally(() => {
      clearAuth();
      navigate('/login', { replace: true });
    });
  };

  return (
    <main style={{ padding: '2rem' }}>
      <header style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '1rem' }}>
        <h1>Welcome, {greetingName || firstName || 'there'}!</h1>
        <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
          <Link to="/categories">Categories</Link>
          <Link to="/budgets">Budgets</Link>
          <button type="button" onClick={handleLogout} disabled={isLoggingOut}>
            {isLoggingOut ? 'Logging out...' : 'Log out'}
          </button>
        </div>
      </header>
      <p>Finance overview will be here.</p>
    </main>
  );
}
