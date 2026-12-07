import { isAdminUser, type AuthUser } from '../../stores/authStore.ts';

export type NavIconKey =
  | 'dashboard'
  | 'transactions'
  | 'accounts'
  | 'budgets'
  | 'categories'
  | 'settings'
  | 'admin';

export interface NavItemConfig {
  to: string;
  label: string;
  heading: string;
  icon: NavIconKey;
  end?: boolean;
}

export const NAV_ITEMS: readonly NavItemConfig[] = [
  {
    to: '/',
    label: 'Dashboard',
    heading: 'Dashboard',
    icon: 'dashboard',
    end: true,
  },
  {
    to: '/transactions',
    label: 'Transactions',
    heading: 'Transactions',
    icon: 'transactions',
  },
  {
    to: '/accounts',
    label: 'Accounts',
    heading: 'Accounts',
    icon: 'accounts',
  },
  {
    to: '/budgets',
    label: 'Budgets',
    heading: 'Budgets',
    icon: 'budgets',
  },
  {
    to: '/categories',
    label: 'Categories',
    heading: 'Categories',
    icon: 'categories',
  },
  {
    to: '/settings',
    label: 'Settings',
    heading: 'Settings',
    icon: 'settings',
  },
];

export const ADMIN_NAV_ITEM: NavItemConfig = {
  to: '/admin',
  label: 'Admin',
  heading: 'Admin Console',
  icon: 'admin',
};

export function getVisibleNavItems(
  user: AuthUser | null | undefined,
): NavItemConfig[] {
  if (isAdminUser(user)) {
    return [...NAV_ITEMS, ADMIN_NAV_ITEM];
  }
  return [...NAV_ITEMS];
}

export function getPageTitle(pathname: string): string {
  const allItems = [...NAV_ITEMS, ADMIN_NAV_ITEM];
  const exact = allItems.find((item) => item.to === pathname);
  if (exact) {
    return exact.heading;
  }

  const prefixMatch = allItems.find(
    (item) => item.to !== '/' && pathname.startsWith(`${item.to}/`),
  );
  if (prefixMatch) {
    return prefixMatch.heading;
  }

  return 'Dashboard';
}
