# Frontend Design System & Full Backend Feature Integration Plan

> **For Antigravity:** REQUIRED WORKFLOW: Use `.agent/workflows/execute-plan.md` to execute this plan in single-flow mode.

**Goal:** Integrate the finalized Personal Finance Manager design system (`design-system/personal-finance-manager/tokens.css`, `tokens.json`, `MASTER.md`, and `preview.html`) into `frontend/` and implement **100% of all currently implemented backend features** documented in `docs/api.md` (Auth & Sessions, Profile, Accounts, Categories with hierarchy, Transactions, Budgets & Alerts, Full Analytics, and `ROLE_ADMIN` Console).

**Architecture:** Map W3C/CSS custom property tokens directly into Tailwind CSS v4 (`@theme` + `:root` / `[data-theme="dark"]`) in `frontend/src/index.css`, build accessible UI primitives in `frontend/src/components/ui/`, upgrade `AppLayout` (plus `AdminRoute` for `ROLE_ADMIN`), and implement each domain feature using TanStack Query + `src/lib/api-client.ts` + `decimal.js` (`src/lib/money.ts`). All monetary arithmetic remains `Decimal`-only on the frontend (`BigDecimal` on the backend), and every financial figure pairs `+`/`-` + directional Lucide icons + `IBM Plex Mono` (`tabular-nums`).

**Tech Stack:** React 19, TypeScript 5.8, Vite 6, Tailwind CSS v4 (`@tailwindcss/vite`), React Router 7, TanStack Query 5, Axios (`api-client.ts`), Zustand 5, React Hook Form + Zod, Recharts 2, Lucide React, `decimal.js`.

---

## Backend Endpoint Coverage Matrix (`docs/api.md` — 100% of `✅ Implemented`)

| Domain | Endpoints Covered | Plan Task |
|---|---|---|
| **Auth & Sessions** | `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `GET /auth/sessions`, `DELETE /auth/sessions/{id}` | Task 3, Task 9 |
| **Users / Profile** | `GET /users/me`, `PATCH /users/me`, `PATCH /users/me/change-password` | Task 9 |
| **Accounts** | `POST /accounts`, `GET /accounts`, `GET /accounts/{id}`, `PATCH /accounts/{id}`, `DELETE /accounts/{id}` | Task 5, Task 8 |
| **Categories** | `GET /categories` (`type`, `tree`), `POST /categories`, `PATCH /categories/{id}`, `DELETE /categories/{id}` | Task 8 |
| **Transactions** | `GET /transactions` (all JPA Specification filters + pagination), `GET /transactions/{id}`, `POST /transactions`, `PUT /transactions/{id}`, `DELETE /transactions/{id}` | Task 6 |
| **Budgets & Alerts** | `GET /budgets`, `POST /budgets`, `GET /budgets/{id}/progress`, `PUT /budgets/{id}`, `DELETE /budgets/{id}`, `GET /budgets/alerts` | Task 7 |
| **Analytics** | `GET /analytics/summary`, `GET /analytics/categories`, `GET /analytics/balance-history`, `GET /analytics/top-categories`, `GET /analytics/comparison` | Task 5 |
| **Admin (`ROLE_ADMIN`)** | `/admin/users/**` (list, disable, enable, delete, restore), `/admin/accounts/**` (list, restore), `/admin/categories/**` (list, create, patch, delete, restore, seed) | Task 3, Task 10 |

*(Note: `⏳ Planned` backend endpoints — forgot/reset password, email verification, CSV import/export backend, recurring transactions, OCR/AI — are intentionally out of scope per `AGENTS.md`. Client-side CSV export with formula-injection protection is included as a frontend utility in Task 6.)*

---

## Design System Reference & Mandatory Constraints

- **Source of Truth:** `design-system/personal-finance-manager/tokens.css`, `tokens.json`, `MASTER.md`, and `preview.html` (Critique Round 8: `28/40`, `0` P0s, `0` detector errors/warnings).
- **Round 8 Critique Improvements Built Directly Into React Components:**
  - Hide desktop `Delete Selected` on `<640px` so mobile uses only the thumb-zone contextual selection bar (`F1`).
  - Keep category filtering always accessible in the toolbar (`F2`).
  - Add desktop `Clear Selection` button next to `Delete Selected (N)` (`F6`).
  - Surface `$ left` / `$ over` directly on Monthly Budget cards (`F7`).
  - Pre-fill Add Transaction modal from active account/category filters (`F8`) and briefly highlight newly saved rows (`F9`).
  - Allow a second `Esc` press to exit `dirtyGuard` cleanly (`F10`).
- **Project Rules (`AGENTS.md`):**
  - All HTTP calls go through `frontend/src/lib/api-client.ts` (never raw `axios` or `fetch`).
  - Never do monetary arithmetic with raw JS `number`; use `decimal.js` via `frontend/src/lib/money.ts`.
  - Do not add new npm dependencies without confirming first (all needed libraries are already installed in `frontend/package.json`).

---

### Task 1: Design Tokens, Typography & Theme Store

- [x] **Task 1 Complete**

**Files:**
- Modify: `frontend/index.html`
- Modify: `frontend/src/index.css`
- Create: `frontend/src/stores/themeStore.ts`

**Step 1: Load IBM Plex Sans & IBM Plex Mono in `frontend/index.html`**
- Add preconnect + Google Fonts link for `IBM Plex Sans` (`400;500;600;700`) and `IBM Plex Mono` (`400;500;600`).
- Set `<title>Personal Finance Manager</title>` and token-driven body classes (`bg-background text-foreground antialiased`).

**Step 2: Port `tokens.css` into Tailwind CSS v4 in `frontend/src/index.css`**
- Copy all `:root` and `[data-theme="dark"], .dark` variables from `design-system/personal-finance-manager/tokens.css`.
- Expose semantic, finance, chart, font, and radius tokens via `@theme inline { ... }`.
- Add `.mono-num` (`font-family: var(--font-mono); font-variant-numeric: tabular-nums;`), themed `::selection`, and `@media (prefers-reduced-motion: reduce)`.

**Step 3: Create `frontend/src/stores/themeStore.ts`**
- Zustand store persisting `light` / `dark` in `localStorage` (`pfm-theme`) with `prefers-color-scheme: dark` fallback and syncing `data-theme` + `.dark` on `<html>`.

**Step 4: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run build
```
Expected: Exit code `0`.

---

### Task 2: Shared Accessible UI Primitives

- [x] **Task 2 Complete**

**Files:**
- Create: `frontend/src/components/ui/Button.tsx`
- Create: `frontend/src/components/ui/Card.tsx`
- Create: `frontend/src/components/ui/Badge.tsx`
- Create: `frontend/src/components/ui/Input.tsx`
- Create: `frontend/src/components/ui/Select.tsx`
- Create: `frontend/src/components/ui/Modal.tsx`
- Create: `frontend/src/components/ui/Toast.tsx`
- Create: `frontend/src/components/ui/Pagination.tsx`
- Create: `frontend/src/components/ui/EmptyState.tsx`
- Create: `frontend/src/components/ui/Skeleton.tsx`
- Create: `frontend/src/stores/toastStore.ts`

**Step 1: Build form, surface & navigation primitives (`Button`, `Card`, `Badge`, `Input`, `Select`, `Pagination`)**
- `Button`: `primary`, `navy`, `secondary`, `destructive`, `ghost`; sizes `sm`, `md`, `icon`; full-contrast desktop `<kbd>` hint; `min-h-11` on coarse/mobile pointers.
- `Card`: base surface (`bg-card border-border`) + interactive button variant (`hover:border-accent`, active filtered state).
- `Badge`: `income`, `expense`, `warning`, `transfer`, `muted` with optional Lucide icon slot.
- `Input` / `Select`: `--color-input-border` (`≥3:1` AA), `aria-invalid`, `aria-describedby`, inline `.field-error` & `.field-hint`, `16px` on mobile.
- `Pagination`: accessible page controls (`Previous`, page indicator, `Next`, page size selector) for paginated server endpoints.

**Step 2: Build `Modal.tsx` with focus trap, `inert` background & `dirtyGuard`**
- Traps `Tab` / `Shift+Tab`, restores focus to visible trigger on close, and guards unsaved changes (`Keep Editing` / `Discard`; second `Esc` exits cleanly).

**Step 3: Build decoupled `toastStore.ts` & `Toast.tsx`**
- Separate routine info toast (`3.5s`) from deletion Undo toast (`9s`, pauses on hover/focus, `Ctrl+Z` / `⌘Z`).

**Step 4: Build `EmptyState.tsx` & `Skeleton.tsx`**
- Standard empty/error/loading states matching `MASTER.md`.

**Step 5: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
```
Expected: Exit code `0`.

---

### Task 3: App Shell, Route Guards & Auth Pages

- [x] **Task 3 Complete**

**Files:**
- Modify: `frontend/src/components/layout/AppLayout.tsx`
- Create: `frontend/src/components/layout/AdminRoute.tsx`
- Modify: `frontend/src/app/router.tsx`
- Modify: `frontend/src/app/providers.tsx`
- Modify: `frontend/src/features/auth/pages/LoginPage.tsx`
- Modify: `frontend/src/features/auth/pages/RegisterPage.tsx`

**Step 1: Upgrade `AppLayout.tsx`**
- Sticky `228px` desktop sidebar (`Dashboard`, `Transactions`, `Accounts`, `Budgets`, `Categories`, `Settings`, plus conditional `Admin` nav link when `user.role === 'ROLE_ADMIN'` or `user.roles` includes admin).
- Topbar with page heading slot, `Help` (`?`) shortcuts modal, and `Light/Dark Mode` toggle (`useThemeStore`).
- Accessible mobile drawer (`aria-expanded`, `aria-controls`, backdrop, focus restore) + skip link (`#main-content`) + `<ToastViewport />`.

**Step 2: Add `AdminRoute.tsx` and register `/admin` in `router.tsx`**
- Guard `/admin` so non-admin users redirect cleanly to `/`.

**Step 3: Restyle & wire `LoginPage.tsx` and `RegisterPage.tsx`**
- Token-driven centered auth card with `React Hook Form` + `Zod` validation (`blur` + `submit`) wired to `authApi.login` and `authApi.register`.

**Step 4: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm --prefix frontend run build
```
Expected: Exit code `0`.

---

### Task 4: Domain Types, Money Helpers & Typed API Clients

- [x] **Task 4 Complete**

**Files:**
- Modify: `frontend/src/lib/money.ts`
- Create: `frontend/src/types/domain.ts`
- Create: `frontend/src/features/accounts/api/accountsApi.ts`
- Create: `frontend/src/features/categories/api/categoriesApi.ts`
- Create: `frontend/src/features/transactions/api/transactionsApi.ts`
- Create: `frontend/src/features/budgets/api/budgetsApi.ts`
- Create: `frontend/src/features/dashboard/api/analyticsApi.ts`
- Create: `frontend/src/features/settings/api/usersApi.ts`
- Create: `frontend/src/features/admin/api/adminApi.ts`

**Step 1: Extend `frontend/src/lib/money.ts`**
- Keep `toDecimal()` and `formatMoney()` backward-compatible; add `formatSignedMoney`, `sumMoney`, `subtractMoney`, `budgetPercentage`, and `largestRemainderPercentages` using `decimal.js` exclusively.

**Step 2: Define complete DTO interfaces in `frontend/src/types/domain.ts`**
- Cover all request/response contracts across Auth/Sessions, Users, Accounts, Categories (including nested `children` tree), Transactions (`PageResponse<Transaction>`), Budgets & Alerts (`BudgetProgress`, `BudgetAlert`), Analytics (`AnalyticsSummary`, `CategoryBreakdownItem`, `BalanceHistoryPoint`, `TopCategoryItem`, `PeriodComparison`), and Admin (`AdminUser`, `AdminAccount`, `AdminCategory`).

**Step 3: Implement all 7 typed API modules using `apiClient`**
- Every endpoint in the Backend Endpoint Coverage Matrix above has a typed function in its domain `api/` module calling `apiClient` from `@/lib/api-client`.

**Step 4: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
```
Expected: Exit code `0`.

---

### Task 5: Dashboard & Full Analytics (`5/5` Analytics Endpoints)

- [ ] **Task 5 Complete**

**Files:**
- Create: `frontend/src/features/dashboard/components/KpiStrip.tsx`
- Create: `frontend/src/features/dashboard/components/AccountsStrip.tsx`
- Create: `frontend/src/features/dashboard/components/BalanceHistoryChart.tsx`
- Create: `frontend/src/features/dashboard/components/SpendingMixCard.tsx`
- Create: `frontend/src/features/dashboard/components/TopCategoriesCard.tsx`
- Modify: `frontend/src/features/dashboard/pages/DashboardPage.tsx`

**Step 1: Build `KpiStrip.tsx` (`summary` + `comparison`)**
- `md:grid-cols-[1.35fr_1fr_1fr]` Net Worth primacy card + Monthly Income (`muted` badge when 0) + Monthly Expenses (% of budget).
- Wire `GET /api/v1/analytics/summary` and `GET /api/v1/analytics/comparison` (`MONTHLY`/`YEARLY`) to display period-over-period delta badges (`+`/`-` % vs previous period) and `Net Cashflow`.

**Step 2: Build `AccountsStrip.tsx`**
- Live account cards from `GET /api/v1/accounts` with crisp `ChevronRight` cue linking to `/transactions?accountId=<id>`.

**Step 3: Build `BalanceHistoryChart.tsx` (`balance-history`)**
- Recharts `ResponsiveContainer` + `AreaChart`/`LineChart` wired to `GET /api/v1/analytics/balance-history` with account scope selector (`All Accounts` or specific account) and interval toggle, styled with `--color-chart-1` and `--color-chart-grid`.

**Step 4: Build `SpendingMixCard.tsx` (`categories`) & `TopCategoriesCard.tsx` (`top-categories`)**
- `SpendingMixCard`: wired to `GET /api/v1/analytics/categories`, header shows total spent + savings rate (or `Deficit (X%)`), largest-remainder 100% stacked bar & clickable legend linking to `/transactions?categoryId=<id>`.
- `TopCategoriesCard`: wired to `GET /api/v1/analytics/top-categories?limit=5`, ranked list with `mono-num` amounts and share bars.

**Step 5: Assemble `DashboardPage.tsx`**
- Add period switcher (`DAILY` / `WEEKLY` / `MONTHLY` / `YEARLY`) + `+ Add Transaction` CTA + Recent Transactions preview (top 5) + Budget Alerts link.

**Step 6: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm --prefix frontend run build
```
Expected: Exit code `0`.

---

### Task 6: Transactions Ledger (Full Filters, Responsive Table & Modal)

- [ ] **Task 6 Complete**

**Files:**
- Create: `frontend/src/features/transactions/components/TransactionsToolbar.tsx`
- Create: `frontend/src/features/transactions/components/TransactionsTable.tsx`
- Create: `frontend/src/features/transactions/components/TransactionModal.tsx`
- Create: `frontend/src/features/transactions/utils/csvExport.ts`
- Modify: `frontend/src/features/transactions/pages/TransactionsPage.tsx`

**Step 1: Build `TransactionsToolbar.tsx` & `csvExport.ts`**
- Wire all backend query params to URL search params (`search` with `/` shortcut, `type`, always-accessible `categoryId`, `accountId`, `startDate`/`endDate`, optional `minAmount`/`maxAmount` collapsible filter row).
- Add `ActiveFilterChip` (`min-h-11` on mobile), `Clear Filters`, desktop `Clear Selection` + `Delete Selected (N)` (hidden on `<640px`), and formula-safe `Export CSV`.

**Step 2: Build `TransactionsTable.tsx`**
- Semantic `<table>` (`<caption className="sr-only">`, `scope="col"`, server-driven `sortBy`/`sortDir` + `Pagination`), click-to-edit preserving text selection, resting edit icon on touch, 1.2s highlight fade on newly saved row.
- `<640px`: stacked 3-row cards, `Sort: Date` / `Sort: Amount` header labels, exclusive thumb-zone selection bar (`N selected · Clear · Delete`), scroll-aware `+ Add` FAB.

**Step 3: Build `TransactionModal.tsx`**
- `React Hook Form` + `Zod` (`blur` + `submit`), pre-filled from active `accountId`/`categoryId` filters when adding.
- Surfaces live account balance hint (`modalAccountHint`) and projected budget remaining (`aria-live="polite"`), `dirtyGuard`, Edit-mode `Delete` button preserving unsaved edits on Cancel, and invalidates `transactions`, `accounts`, `budgets`, `analytics` queries on mutation.

**Step 4: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm --prefix frontend run build
```
Expected: Exit code `0`.

---

### Task 7: Budgets & Alerts (`6/6` Budget Endpoints)

- [ ] **Task 7 Complete**

**Files:**
- Create: `frontend/src/features/budgets/components/BudgetCard.tsx`
- Create: `frontend/src/features/budgets/components/BudgetModal.tsx`
- Create: `frontend/src/features/budgets/components/BudgetAlertsBanner.tsx`
- Modify: `frontend/src/features/budgets/pages/BudgetsPage.tsx`

**Step 1: Build `BudgetAlertsBanner.tsx` (`GET /api/v1/budgets/alerts`)**
- Displays active warning (`>= 80%`) and exceeded (`> 100%`) alerts with severity icon and jump-to-transactions link.

**Step 2: Build `BudgetCard.tsx` (`GET /api/v1/budgets/{id}/progress`)**
- Interactive card showing category, period (`DAILY`/`WEEKLY`/`MONTHLY`/`YEARLY`), `$spent / $limit`, explicit `$ left` / `$ over` remainder (`mono-num`), days remaining, threshold badge, accessible `role="progressbar"`, Edit button, and drill-down chevron to `/transactions?categoryId=<id>`.

**Step 3: Build `BudgetModal.tsx` (`POST`, `PUT`, `DELETE /api/v1/budgets`)**
- Create/Edit/Soft-Delete budget modal with `dirtyGuard` and query invalidation (`budgets`, `budget-alerts`, `analytics`).

**Step 4: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm --prefix frontend run build
```
Expected: Exit code `0`.

---

### Task 8: Accounts & Categories Management

- [ ] **Task 8 Complete**

**Files:**
- Create: `frontend/src/features/accounts/components/AccountModal.tsx`
- Create: `frontend/src/features/accounts/components/AccountDetailDrawer.tsx`
- Modify: `frontend/src/features/accounts/pages/AccountsPage.tsx`
- Create: `frontend/src/features/categories/components/CategoryTreeList.tsx`
- Create: `frontend/src/features/categories/components/CategoryModal.tsx`
- Modify: `frontend/src/features/categories/pages/CategoriesPage.tsx`

**Step 1: Implement `AccountsPage.tsx` (`5/5` Account endpoints)**
- Active accounts grid grouped/badged by type (`CASH`, `BANK`, `E_WALLET`, `CREDIT_CARD`) with live balances, total Net Worth summary, `AccountDetailDrawer` (`GET /api/v1/accounts/{id}` + recent transactions for that account), and `AccountModal` (`POST`, `PATCH`, `DELETE`).

**Step 2: Implement `CategoriesPage.tsx` (`4/4` Category endpoints)**
- `Income` / `Expense` tabs + `Tree` / `Flat` view toggle (`GET /api/v1/categories?type=...&tree=true`).
- Displays default categories with a read-only `Default` badge (delete/edit disabled) and custom categories/subcategories (`parentCategoryId`) with Add Subcategory, Edit (`PATCH`), and Soft-Delete (`DELETE`, warning if subcategories cascade).

**Step 3: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm --prefix frontend run build
```
Expected: Exit code `0`.

---

### Task 9: User Profile, Password & Active Sessions (`SettingsPage`)

- [ ] **Task 9 Complete**

**Files:**
- Create: `frontend/src/features/settings/components/ProfileForm.tsx`
- Create: `frontend/src/features/settings/components/ChangePasswordForm.tsx`
- Create: `frontend/src/features/settings/components/ActiveSessionsCard.tsx`
- Modify: `frontend/src/features/settings/pages/SettingsPage.tsx`

**Step 1: Build `ProfileForm.tsx` (`GET / PATCH /api/v1/users/me`)**
- Edit full name, phone, avatar URL, default currency (`USD`, `VND`, `EUR`), language, timezone; syncs updated currency/profile to `useAuthStore` + includes Light/Dark theme switch.

**Step 2: Build `ChangePasswordForm.tsx` (`PATCH /api/v1/users/me/change-password`)**
- Current password, new password, confirm password with Zod validation and inline feedback.

**Step 3: Build `ActiveSessionsCard.tsx` (`GET / DELETE /api/v1/auth/sessions`)**
- Lists active login devices/sessions with timestamp/IP/user-agent and `Revoke` button (`DELETE /api/v1/auth/sessions/{id}`) with confirmation modal.

**Step 4: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm --prefix frontend run build
```
Expected: Exit code `0`.

---

### Task 10: Admin Console (`ROLE_ADMIN` — `13/13` Admin Endpoints)

- [ ] **Task 10 Complete**

**Files:**
- Create: `frontend/src/features/admin/components/AdminUsersTab.tsx`
- Create: `frontend/src/features/admin/components/AdminAccountsTab.tsx`
- Create: `frontend/src/features/admin/components/AdminCategoriesTab.tsx`
- Create: `frontend/src/features/admin/pages/AdminPage.tsx`

**Step 1: Build `AdminUsersTab.tsx`**
- Table wired to `GET /api/v1/admin/users` with status badges (`Active`, `Disabled`, `Deleted`) and action buttons for `Disable` (`PUT .../disable`), `Enable` (`PUT .../enable`), `Soft Delete` (`DELETE /admin/users/{id}`), and `Restore` (`PUT .../restore`) with confirmation modal.

**Step 2: Build `AdminAccountsTab.tsx`**
- Filterable table (`userId`, `includeDeleted` toggle) wired to `GET /api/v1/admin/accounts` with `Restore` action (`PUT /api/v1/admin/accounts/{id}/restore`) for soft-deleted accounts.

**Step 3: Build `AdminCategoriesTab.tsx`**
- Default system categories tree/table (`type`, `tree`, `includeDeleted` filters) wired to `GET /api/v1/admin/categories`, with Create (`POST`), Edit (`PATCH`), Soft-Delete (`DELETE`), Restore (`PUT .../restore`), and `Seed Defaults` (`POST /api/v1/admin/categories/seed` with `override` confirmation checkbox).

**Step 4: Assemble `AdminPage.tsx` behind `<AdminRoute />`**
- Accessible tab bar (`Users`, `Accounts`, `Default Categories`) using shared primitives.

**Step 5: Verify**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm --prefix frontend run build
```
Expected: Exit code `0`.

---

### Task 11: End-to-End Verification & Impeccable Visual Audit

- [ ] **Task 11 Complete**

**Files:**
- Verify: `frontend/src/**`

**Step 1: Run full static & build checks**
```bash
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm --prefix frontend run build
```
Expected: All three exit `0` with zero errors.

**Step 2: Run Impeccable mechanical detector on changed frontend files**
```bash
.agents/skills/impeccable/scripts/impeccable.cmd detect --json --changed
```
Expected: Exit code `0` (`0` errors, `0` warnings).

**Step 3: Visual & responsive verification (Light & Dark, `1440×900` & `390×844`)**
- Run `npm --prefix frontend run dev` and inspect Dashboard (all 5 analytics widgets), Transactions, Budgets, Accounts, Categories, Settings, and Admin (when signed in as `ROLE_ADMIN`) in both Light & Dark modes at `1440×900` and `390×844`.
- Confirm zero horizontal overflow on `390px`, AA contrast, `IBM Plex Mono` `tabular-nums`, keyboard shortcuts (`/`, `N`, `?`, `Esc`, `Ctrl+Z`), and `prefers-reduced-motion`.
