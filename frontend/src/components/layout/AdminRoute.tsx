import { Navigate, Outlet } from 'react-router-dom';
import { isAdminUser, useAuthStore } from '@/stores/authStore';

export function AdminRoute() {
  const user = useAuthStore((state) => state.user);

  if (!isAdminUser(user)) {
    return <Navigate to="/" replace />;
  }

  return <Outlet />;
}
