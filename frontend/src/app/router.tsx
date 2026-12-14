import { createBrowserRouter } from 'react-router-dom';
import App from '../App';
import LoginPage from '../features/auth/pages/LoginPage';
import RegisterPage from '../features/auth/pages/RegisterPage';
import OAuth2RedirectPage from '../features/auth/pages/OAuth2RedirectPage';
import DashboardPage from '../features/dashboard/pages/DashboardPage';
import CategoriesPage from '../features/categories/pages/CategoriesPage';
import BudgetsPage from '../features/budgets/pages/BudgetsPage';
import TransactionsPage from '../features/transactions/pages/TransactionsPage';
import AccountSettingsPage from '../features/account/pages/AccountSettingsPage';
import ProtectedRoute from '../routes/ProtectedRoute';
import PublicRoute from '../routes/PublicRoute';

export const router = createBrowserRouter([
  {
    path: '/',
    element: <App />,
    children: [
      {
        path: 'login',
        element: (
          <PublicRoute>
            <LoginPage />
          </PublicRoute>
        ),
      },
      {
        path: 'register',
        element: (
          <PublicRoute>
            <RegisterPage />
          </PublicRoute>
        ),
      },
      {
        path: 'oauth2/redirect',
        element: <OAuth2RedirectPage />,
      },
      {
        path: 'dashboard',
        element: (
          <ProtectedRoute>
            <DashboardPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'categories',
        element: (
          <ProtectedRoute>
            <CategoriesPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'budgets',
        element: (
          <ProtectedRoute>
            <BudgetsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'transactions',
        element: (
          <ProtectedRoute>
            <TransactionsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'settings',
        element: (
          <ProtectedRoute>
            <AccountSettingsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: '',
        element: <LoginPage />,
      },
    ],
  },
]);
