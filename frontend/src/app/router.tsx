import { lazy, Suspense, type ReactNode } from 'react';
import { createBrowserRouter, Navigate } from 'react-router-dom';
import { AdminRoute } from '@/components/layout/AdminRoute';
import { AppLayout } from '@/components/layout/AppLayout';
import { ProtectedRoute } from '@/components/layout/ProtectedRoute';
import { SkeletonCard } from '@/components/ui/Skeleton';

const AccountsPage = lazy(() =>
  import('@/features/accounts/pages/AccountsPage').then((m) => ({
    default: m.AccountsPage,
  })),
);
const AdminPage = lazy(() =>
  import('@/features/admin/pages/AdminPage').then((m) => ({
    default: m.AdminPage,
  })),
);
const LoginPage = lazy(() =>
  import('@/features/auth/pages/LoginPage').then((m) => ({
    default: m.LoginPage,
  })),
);
const RegisterPage = lazy(() =>
  import('@/features/auth/pages/RegisterPage').then((m) => ({
    default: m.RegisterPage,
  })),
);
const BudgetsPage = lazy(() =>
  import('@/features/budgets/pages/BudgetsPage').then((m) => ({
    default: m.BudgetsPage,
  })),
);
const CategoriesPage = lazy(() =>
  import('@/features/categories/pages/CategoriesPage').then((m) => ({
    default: m.CategoriesPage,
  })),
);
const DashboardPage = lazy(() =>
  import('@/features/dashboard/pages/DashboardPage').then((m) => ({
    default: m.DashboardPage,
  })),
);
const SettingsPage = lazy(() =>
  import('@/features/settings/pages/SettingsPage').then((m) => ({
    default: m.SettingsPage,
  })),
);
const TransactionsPage = lazy(() =>
  import('@/features/transactions/pages/TransactionsPage').then((m) => ({
    default: m.TransactionsPage,
  })),
);

const routeFallback = (
  <div
    role="status"
    aria-live="polite"
    aria-label="Loading page"
    className="space-y-4 p-4 sm:p-6"
  >
    <SkeletonCard />
    <SkeletonCard />
  </div>
);

function withSuspense(node: ReactNode) {
  return <Suspense fallback={routeFallback}>{node}</Suspense>;
}

export const router = createBrowserRouter([
  {
    path: '/login',
    element: withSuspense(<LoginPage />),
  },
  {
    path: '/register',
    element: withSuspense(<RegisterPage />),
  },
  {
    element: <ProtectedRoute />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { path: '/', element: withSuspense(<DashboardPage />) },
          { path: '/transactions', element: withSuspense(<TransactionsPage />) },
          { path: '/accounts', element: withSuspense(<AccountsPage />) },
          { path: '/budgets', element: withSuspense(<BudgetsPage />) },
          { path: '/categories', element: withSuspense(<CategoriesPage />) },
          { path: '/settings', element: withSuspense(<SettingsPage />) },
          {
            element: <AdminRoute />,
            children: [{ path: '/admin', element: withSuspense(<AdminPage />) }],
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
