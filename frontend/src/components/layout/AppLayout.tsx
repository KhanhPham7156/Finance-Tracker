import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  ArrowLeftRight,
  HelpCircle,
  LayoutDashboard,
  LogOut,
  Menu,
  Moon,
  PiggyBank,
  Settings,
  Shield,
  Sun,
  Tags,
  Wallet,
  X,
  type LucideIcon,
} from 'lucide-react';
import { Button } from '@/components/ui';
import { authApi } from '@/features/auth/api/authApi';
import { cn } from '@/lib/cn';
import { useAuthStore } from '@/stores/authStore';
import { useThemeStore } from '@/stores/themeStore';
import {
  getPageTitle,
  getVisibleNavItems,
  type NavIconKey,
} from './navigation';
import { ShortcutsHelpModal } from './ShortcutsHelpModal';

const NAV_ICON_MAP: Record<NavIconKey, LucideIcon> = {
  dashboard: LayoutDashboard,
  transactions: ArrowLeftRight,
  accounts: Wallet,
  budgets: PiggyBank,
  categories: Tags,
  settings: Settings,
  admin: Shield,
};

function isEditableTarget(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) {
    return false;
  }
  const tagName = target.tagName;
  return (
    tagName === 'INPUT' ||
    tagName === 'TEXTAREA' ||
    tagName === 'SELECT' ||
    target.isContentEditable
  );
}

export function AppLayout() {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [helpOpen, setHelpOpen] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);

  const mobileTriggerRef = useRef<HTMLButtonElement>(null);
  const mobileCloseRef = useRef<HTMLButtonElement>(null);
  const wasMobileOpenRef = useRef(false);

  const user = useAuthStore((state) => state.user);
  const refreshToken = useAuthStore((state) => state.refreshToken);
  const logout = useAuthStore((state) => state.logout);

  const theme = useThemeStore((state) => state.theme);
  const toggleTheme = useThemeStore((state) => state.toggleTheme);

  const location = useLocation();
  const navigate = useNavigate();

  const navItems = useMemo(() => getVisibleNavItems(user), [user]);
  const pageTitle = useMemo(
    () => getPageTitle(location.pathname),
    [location.pathname],
  );

  // Close mobile drawer when route changes
  useEffect(() => {
    setMobileMenuOpen(false);
  }, [location.pathname]);

  // Manage focus & Escape key for the mobile drawer
  useEffect(() => {
    if (mobileMenuOpen) {
      wasMobileOpenRef.current = true;
      const frame = requestAnimationFrame(() => {
        mobileCloseRef.current?.focus();
      });

      const handleKeyDown = (event: KeyboardEvent) => {
        if (event.key === 'Escape') {
          event.preventDefault();
          setMobileMenuOpen(false);
        }
      };

      document.body.style.overflow = 'hidden';
      document.addEventListener('keydown', handleKeyDown);
      return () => {
        cancelAnimationFrame(frame);
        document.body.style.overflow = '';
        document.removeEventListener('keydown', handleKeyDown);
      };
    }

    if (wasMobileOpenRef.current) {
      wasMobileOpenRef.current = false;
      mobileTriggerRef.current?.focus();
    }
    return undefined;
  }, [mobileMenuOpen]);

  // Global `?` shortcut to open Keyboard Shortcuts & Help modal
  useEffect(() => {
    const handleKeyDown = (event: KeyboardEvent) => {
      if (isEditableTarget(event.target)) {
        return;
      }
      if (event.key === '?' && !event.ctrlKey && !event.metaKey && !event.altKey) {
        event.preventDefault();
        setHelpOpen((prev) => !prev);
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => {
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, []);

  const handleLogout = useCallback(async () => {
    setLoggingOut(true);
    try {
      if (refreshToken) {
        await authApi.logout(refreshToken);
      }
    } catch {
      // Best-effort server revocation; always clear local session.
    } finally {
      logout();
      setLoggingOut(false);
      navigate('/login', { replace: true });
    }
  }, [refreshToken, logout, navigate]);

  const userDisplayName = user?.fullName?.trim() || user?.username || user?.email;

  return (
    <div className="min-h-screen bg-background text-foreground lg:flex">
      {/* Skip to main content link */}
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-md focus:bg-accent focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-on-accent focus:shadow-lg focus:outline-2 focus:outline-offset-2 focus:outline-ring"
      >
        Skip to main content
      </a>

      {/* Sticky 228px Desktop Sidebar */}
      <aside
        aria-label="Primary navigation"
        className="hidden shrink-0 border-r border-border bg-card lg:sticky lg:top-0 lg:flex lg:h-screen lg:w-[228px] lg:flex-col"
      >
        <div className="flex h-16 items-center gap-2.5 border-b border-border px-5">
          <span className="flex size-8 items-center justify-center rounded-md bg-accent text-on-accent shadow-sm">
            <Wallet className="size-4" aria-hidden="true" />
          </span>
          <span className="truncate text-sm font-semibold tracking-tight text-foreground">
            Finance Tracker
          </span>
        </div>

        <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4">
          {navItems.map(({ to, label, icon, end }) => {
            const Icon = NAV_ICON_MAP[icon];
            return (
              <NavLink
                key={to}
                to={to}
                end={end}
                className={({ isActive }) =>
                  cn(
                    'flex min-h-9 items-center gap-3 rounded-md px-3 py-2 text-sm transition-colors duration-180 cursor-pointer',
                    'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring',
                    isActive
                      ? 'bg-transfer-subtle font-semibold text-transfer'
                      : 'font-medium text-muted-foreground hover:bg-muted hover:text-foreground',
                  )
                }
              >
                <Icon className="size-4 shrink-0" aria-hidden="true" />
                <span className="truncate">{label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="border-t border-border p-3">
          {user && (
            <div className="mb-2 rounded-md bg-background px-3 py-2">
              {userDisplayName && (
                <p className="truncate text-xs font-semibold text-foreground">
                  {userDisplayName}
                </p>
              )}
              <p className="truncate text-xs text-muted-foreground">
                {user.email}
              </p>
            </div>
          )}
          <Button
            variant="ghost"
            size="sm"
            loading={loggingOut}
            onClick={handleLogout}
            leftIcon={<LogOut />}
            className="w-full justify-start text-muted-foreground hover:enabled:bg-expense-subtle hover:enabled:text-expense"
          >
            Log out
          </Button>
        </div>
      </aside>

      {/* Main Column: Topbar + Content */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 shrink-0 items-center justify-between gap-3 border-b border-border bg-card/95 px-4 backdrop-blur-xs sm:px-6 lg:px-8">
          <div className="flex min-w-0 items-center gap-3">
            <Button
              ref={mobileTriggerRef}
              variant="ghost"
              size="icon"
              onClick={() => setMobileMenuOpen((prev) => !prev)}
              aria-expanded={mobileMenuOpen}
              aria-controls="mobile-nav-drawer"
              aria-label={mobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
              className="lg:hidden"
            >
              {mobileMenuOpen ? (
                <X className="size-5" aria-hidden="true" />
              ) : (
                <Menu className="size-5" aria-hidden="true" />
              )}
            </Button>
            <h1 className="truncate text-lg font-semibold tracking-tight text-foreground sm:text-xl">
              {pageTitle}
            </h1>
          </div>

          <div className="flex shrink-0 items-center gap-1.5 sm:gap-2">
            <Button
              variant="ghost"
              size="sm"
              onClick={() => setHelpOpen(true)}
              leftIcon={<HelpCircle />}
              kbd="?"
              aria-label="Keyboard shortcuts and accounting help"
            >
              <span className="hidden sm:inline">Help</span>
            </Button>

            <Button
              variant="ghost"
              size="icon"
              onClick={toggleTheme}
              aria-label={
                theme === 'dark'
                  ? 'Switch to light mode'
                  : 'Switch to dark mode'
              }
              aria-pressed={theme === 'dark'}
              title={
                theme === 'dark'
                  ? 'Switch to light mode'
                  : 'Switch to dark mode'
              }
            >
              {theme === 'dark' ? (
                <Sun className="size-4" aria-hidden="true" />
              ) : (
                <Moon className="size-4" aria-hidden="true" />
              )}
            </Button>
          </div>
        </header>

        {/* Accessible Mobile Slide-Over Drawer */}
        {mobileMenuOpen && (
          <div
            className="fixed inset-0 z-40 flex lg:hidden"
            onMouseDown={(event) => {
              if (event.target === event.currentTarget) {
                setMobileMenuOpen(false);
              }
            }}
          >
            <div
              className="fixed inset-0 bg-[#020617]/60 backdrop-blur-[2px]"
              aria-hidden="true"
              onClick={() => setMobileMenuOpen(false)}
            />
            <div
              id="mobile-nav-drawer"
              role="dialog"
              aria-modal="true"
              aria-label="Navigation menu"
              className="relative z-10 flex h-full w-72 max-w-[85vw] flex-col border-r border-border bg-card shadow-xl"
            >
              <div className="flex h-16 items-center justify-between border-b border-border px-4">
                <div className="flex items-center gap-2.5">
                  <span className="flex size-8 items-center justify-center rounded-md bg-accent text-on-accent">
                    <Wallet className="size-4" aria-hidden="true" />
                  </span>
                  <span className="text-sm font-semibold tracking-tight text-foreground">
                    Finance Tracker
                  </span>
                </div>
                <Button
                  ref={mobileCloseRef}
                  variant="ghost"
                  size="icon"
                  onClick={() => setMobileMenuOpen(false)}
                  aria-label="Close navigation menu"
                >
                  <X className="size-5" aria-hidden="true" />
                </Button>
              </div>

              <nav
                aria-label="Mobile navigation"
                className="flex-1 space-y-1 overflow-y-auto px-3 py-4"
              >
                {navItems.map(({ to, label, icon, end }) => {
                  const Icon = NAV_ICON_MAP[icon];
                  return (
                    <NavLink
                      key={to}
                      to={to}
                      end={end}
                      onClick={() => setMobileMenuOpen(false)}
                      className={({ isActive }) =>
                        cn(
                          'flex min-h-11 items-center gap-3 rounded-md px-3 py-2 text-sm transition-colors duration-180 cursor-pointer',
                          'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring',
                          isActive
                            ? 'bg-transfer-subtle font-semibold text-transfer'
                            : 'font-medium text-muted-foreground hover:bg-muted hover:text-foreground',
                        )
                      }
                    >
                      <Icon className="size-4 shrink-0" aria-hidden="true" />
                      <span>{label}</span>
                    </NavLink>
                  );
                })}
              </nav>

              <div className="border-t border-border p-3">
                {user && (
                  <div className="mb-2 rounded-md bg-background px-3 py-2">
                    {userDisplayName && (
                      <p className="truncate text-xs font-semibold text-foreground">
                        {userDisplayName}
                      </p>
                    )}
                    <p className="truncate text-xs text-muted-foreground">
                      {user.email}
                    </p>
                  </div>
                )}
                <Button
                  variant="ghost"
                  size="md"
                  loading={loggingOut}
                  onClick={handleLogout}
                  leftIcon={<LogOut />}
                  className="w-full justify-start text-expense hover:enabled:bg-expense-subtle hover:enabled:text-expense"
                >
                  Log out
                </Button>
              </div>
            </div>
          </div>
        )}

        {/* Main Content */}
        <main
          id="main-content"
          tabIndex={-1}
          className="flex-1 p-4 outline-none sm:p-6 lg:p-8"
        >
          <Outlet />
        </main>
      </div>

      <ShortcutsHelpModal open={helpOpen} onClose={() => setHelpOpen(false)} />
    </div>
  );
}
