# Component Diagram

This document maps the runtime components inside `backend/` and `frontend/` directly to their packages and responsibilities.

---

## Container & Component Diagram

```mermaid
flowchart TB
    subgraph Frontend ["Frontend SPA (frontend/src)"]
        ROUTER["app/router.tsx<br/>(ProtectedRoute + AppLayout)"]
        PAGES["features/*<br/>(auth, dashboard, accounts,<br/>transactions, budgets, categories, settings)"]
        STORE["stores/authStore.ts<br/>(Zustand JWT + User State)"]
        CLIENT["lib/api-client.ts<br/>(Axios + 401 Refresh Queue)"]
        MONEY["lib/money.ts<br/>(decimal.js + Intl.NumberFormat)"]

        ROUTER --> PAGES
        PAGES --> CLIENT
        PAGES --> MONEY
        CLIENT <--> STORE
    end

    subgraph Backend ["Backend API (backend/src/.../financetracker)"]
        subgraph SecurityChain ["Security & Filter Chain"]
            JWTF["security/JwtAuthenticationFilter"]
            RLF["security/RateLimitingFilter<br/>(Bucket4j)"]
            AUTHENT["security/AuthEntryPointJwt"]
        end

        CTRL["controller/*<br/>(Auth, Users, Accounts, Categories,<br/>Transactions, Budgets, Analytics, Admin)"]
        SVC["service/impl/*<br/>(@Transactional Business Logic)"]
        EVT["event/TransactionChangedEvent<br/>& AccountBalanceEventListener"]
        REPO["repository/*<br/>(Spring Data JPA + Specifications)"]
        ERR["exception/GlobalExceptionHandler"]

        JWTF --> RLF --> CTRL
        CTRL --> SVC
        SVC --> REPO
        SVC -.->|publishes| EVT
        EVT -.->|updates balance| SVC
        CTRL -.->|exceptions| ERR
    end

    DB[("PostgreSQL 16")]

    CLIENT -->|"/api/v1/** (HTTP/JSON)"| JWTF
    REPO -->|"JPA / Hibernate"| DB
```

---

## Backend Package Responsibilities

Package root: `com.khanhpham.financetracker`

| Package | Key Types | Responsibility |
|---|---|---|
| `config` | `SecurityConfig`, `OpenApiConfig`, `RateLimitConfig`, `DefaultCategoryDataLoader` | Spring Security filter chain, Swagger/OpenAPI bearer scheme, rate-limit properties, default category seeding on startup |
| `security` | `JwtUtils`, `JwtAuthenticationFilter`, `RateLimitingFilter`, `AuthEntryPointJwt`, `UserDetailsImpl`, `UserDetailsServiceImpl` | JWT signing/validation, request authentication, per-route Bucket4j throttling, `401` entry point |
| `controller` | `AuthController`, `UsersController`, `AccountsController`, `CategoriesController`, `TransactionsController`, `BudgetsController`, `AnalyticsController`, `AdminController`, `AdminCategoriesController` | Thin REST endpoints under `/api/v1/**`, `@Valid` DTO binding, `@PreAuthorize` admin guards |
| `service` / `service.impl` | `AuthServiceImpl`, `UserServiceImpl`, `AccountsServiceImpl`, `CategoriesServiceImpl`, `TransactionsServiceImpl`, `BudgetsServiceImpl`, `AnalyticsServiceImpl`, `AdminServiceImpl`, `AdminCategoriesServiceImpl`, `RateLimiterServiceImpl` | Domain rules, ownership verification, transaction boundaries, analytics aggregations, rate-limit buckets |
| `event` / `event.listener` | `TransactionChangedEvent`, `AccountBalanceEventListener` | Decoupled synchronous recalculation of account balances when transactions change |
| `repository` | `UsersRepository`, `RefreshTokensRepository`, `AccountsRepository`, `CategoriesRepository`, `TransactionsRepository`, `TransactionSpecifications`, `BudgetsRepository`, `ReceiptsRepository` | JPA persistence, soft-delete (`deletedAt IS NULL`) queries, `Specification`-based dynamic filtering |
| `model` / `model.enums` | `Users`, `Accounts`, `Categories`, `Transactions`, `Budgets`, `Receipts`, `RefreshTokens`; enums (`AccountType`, `AnalyticsPeriod`, `BudgetAlertLevel`, `BudgetPeriod`, `CategoryType`, `OCRStatus`, `UserRole`) | JPA entities and PostgreSQL schema mapping |
| `dto.request` / `dto.response` | Request/response records & classes | API input/output contracts decoupled from JPA entities |
| `exception` | `GlobalExceptionHandler`, `ApiException`, domain exceptions | Uniform JSON error responses without leaking stack traces |
| `util` | `*Mapper`, `DefaultCategoriesSeedData` | Entity ↔ DTO mapping and default category seed definitions |

---

## Frontend Module Responsibilities

Source root: `frontend/src`

| Path | Responsibility | Implementation Status |
|---|---|---|
| `app/App.tsx`, `app/providers.tsx`, `app/router.tsx` | Root shell, `QueryClientProvider` (TanStack Query), React Router routes | Implemented |
| `components/layout/AppLayout.tsx`, `ProtectedRoute.tsx` | Authenticated sidebar/shell layout and route guard | Implemented |
| `components/ui/PagePlaceholder.tsx` | Temporary placeholder view for unimplemented domain pages | Implemented |
| `lib/api-client.ts` | Axios instance targeting `VITE_API_BASE_URL` (`/api/v1`), Bearer header injection, single-flight `401` refresh rotation | Implemented |
| `lib/money.ts`, `lib/cn.ts` | `decimal.js` parsing (`toDecimal`), `Intl.NumberFormat` (`formatMoney`), Tailwind class merging | Implemented |
| `stores/authStore.ts` | Zustand store holding access token, refresh token, and user profile | Implemented |
| `features/auth/api/authApi.ts` | Typed auth API helpers | Implemented |
| `features/auth/pages/LoginPage.tsx`, `RegisterPage.tsx` | Auth page scaffolds (not yet wired to React Hook Form + Zod submit handlers) | In Progress (Scaffold) |
| `features/{dashboard,accounts,transactions,budgets,categories,settings}/pages/*` | Domain pages currently rendering `PagePlaceholder` | In Progress (Placeholder) |
