import { createBrowserRouter, Navigate } from 'react-router-dom';
import { AdminRoute } from '@/components/layout/AdminRoute';
import { AppLayout } from '@/components/layout/AppLayout';
import { ProtectedRoute } from '@/components/layout/ProtectedRoute';
import { AccountsPage } from '@/features/accounts/pages/AccountsPage';
import { AdminPage } from '@/features/admin/pages/AdminPage';
import { LoginPage } from '@/features/auth/pages/LoginPage';
import { RegisterPage } from '@/features/auth/pages/RegisterPage';
import { BudgetsPage } from '@/features/budgets/pages/BudgetsPage';
import { CategoriesPage } from '@/features/categories/pages/CategoriesPage';
import { DashboardPage } from '@/features/dashboard/pages/DashboardPage';
import { SettingsPage } from '@/features/settings/pages/SettingsPage';
import { TransactionsPage } from '@/features/transactions/pages/TransactionsPage';

export const router = createBrowserRouter([
  {
    path: '/login',
    element: <LoginPage />,
  },
  {
    path: '/register',
    element: <RegisterPage />,
  },
  {
    element: <ProtectedRoute />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { path: '/', element: <DashboardPage /> },
          { path: '/transactions', element: <TransactionsPage /> },
          { path: '/accounts', element: <AccountsPage /> },
          { path: '/budgets', element: <BudgetsPage /> },
          { path: '/categories', element: <CategoriesPage /> },
          { path: '/settings', element: <SettingsPage /> },
          {
            element: <AdminRoute />,
            children: [{ path: '/admin', element: <AdminPage /> }],
          },
        ],
      },
    ],
  },
  {
    path: '*',
    element: <Navigate to="/" replace />,
  },
]);
