# Roadmap — Personal Finance Manager

Single-source-of-truth roadmap for the monorepo (`backend/` Spring Boot 4.x + `frontend/` React 19 / TypeScript / Vite).

> **Note for agents:** Items marked `[ ]` are **not implemented yet** — do not scaffold them unless explicitly asked.

---

## Current Status

- **Implemented (Backend & Core Infrastructure):** Auth & Sessions, User Profile, RBAC & Rate Limiting, Accounts CRUD, Categories CRUD & Tree, Transactions Full CRUD + Filter/Search/Pagination, Budgets CRUD, Progress & Alerts, Dashboard Analytics API (`/api/v1/analytics`: `summary`, `categories`, `balance-history`, `top-categories`, `comparison`), Event-driven Balance Sync, and `frontend/` core infrastructure (`api-client.ts`, `authStore`, `money.ts`, `router.tsx`, `AppLayout`).
- **In Progress (Frontend UI Wiring):** `LoginPage` and `RegisterPage` are currently form scaffolds, and all authenticated domain pages (`DashboardPage`, `AccountsPage`, `TransactionsPage`, `BudgetsPage`, `CategoriesPage`, `SettingsPage`) currently render `PagePlaceholder`.
- **Planned:** Receipt Upload & OCR pipeline (`Receipts` entity, `OCRStatus` enum, and `ReceiptsRepository` exist in the data layer; service/controller not implemented), Redis caching, Observability, CI/CD, Automation/AI, Mobile App (Expo).

---

## Phase 1 — Auth, Security & User Profile (Core)
- [x] Register, Login (username/email), Logout, JWT Access + Refresh Token Rotation
- [x] Active sessions management (`GET /api/v1/auth/sessions`, `DELETE /api/v1/auth/sessions/{id}`)
- [x] User profile (`GET/PATCH /api/v1/users/me`) & change password
- [x] RBAC (`USER`, `ADMIN`) with `@PreAuthorize` & Admin user management
- [x] API Rate Limiting (Bucket4j), `GlobalExceptionHandler`, Swagger/OpenAPI
- [ ] Forgot / Reset password via email
- [ ] Email verification (`email_verified`)

---

## Phase 2 — Financial Accounts & Categories (Core)
- [x] Accounts full CRUD (`CASH`, `BANK`, `E_WALLET`, `CREDIT_CARD`), soft-delete & admin restore
- [x] Event-driven balance sync (`TransactionChangedEvent` → `AccountBalanceEventListener`)
- [x] Categories full CRUD, flat & tree hierarchy (`parent_category_id`), cascade soft-delete
- [x] Default system categories seeding (`DefaultCategoryDataLoader`) & Admin Categories CRUD

---

## Phase 3 — Transactions (Core)
- [x] Full CRUD (`POST`, `GET`, `GET /{id}`, `PUT /{id}`, `DELETE /{id}` soft-delete)
- [x] Advanced filtering, search & pagination via JPA `Specification` (`startDate`, `endDate`, `accountId`, `categoryId`, `type`, `minAmount`, `maxAmount`, `search`)
- [x] Automatic account balance recalculation on create / update / delete
- [ ] Recurring transactions (weekly/monthly schedules)
- [ ] Tags & CSV/Excel import-export

---

## Phase 4 — Budgets & Alerts (Core)
- [x] Budgets full CRUD (`DAILY`, `WEEKLY`, `MONTHLY`, `YEARLY`), duplicate active budget guard
- [x] Budget progress calculation (`GET /api/v1/budgets/{id}/progress`: spent, remaining, `%`, days left)
- [x] Budget threshold alerts (`>= 80%` warning, `> 100%` exceeded via `GET /api/v1/budgets/alerts`)

---

## Phase 5 — Dashboard Analytics & Web Frontend (Current Focus)
- [x] **Analytics API (`/api/v1/analytics`):**
  - [x] `GET /summary` — total income, expense, net cash flow, savings rate by period
  - [x] `GET /categories` — spending/income breakdown (%) for pie/donut chart
  - [x] `GET /balance-history` — net worth / account balance over time for line chart
  - [x] `GET /top-categories` & `GET /comparison` (this month vs last month)
- [ ] **Web Frontend (`frontend/`):**
  - [x] Monorepo setup & Vite + React 19 + TypeScript + Tailwind CSS v4 + TanStack Query + Axios JWT refresh + Zustand + `decimal.js` + Recharts
  - [x] Design tokens (`tokens.css` → Tailwind CSS v4 `@theme inline`), typography (`IBM Plex Sans` + `IBM Plex Mono`), and Light/Dark `themeStore` (10 unit tests)
  - [x] Shared accessible UI primitives (`Button`, `Card`, `Badge`, `Input`, `Select`, `Pagination`, `Modal` with focus trap & `dirtyGuard`, decoupled `Toast`/`toastStore`, `EmptyState`, `Skeleton` — 9 unit tests)
  - [ ] Auth flow (Login, Register, Logout, auto-refresh session)
  - [x] Accounts & Categories management pages (8 accounts tests, 12 categories tests)
  - [x] Transactions list (filters, search, pagination) + Create/Edit/Delete modal (6 unit tests, formula-safe CSV export)
  - [x] Budgets management & progress bars (14 unit tests)
  - [ ] Dashboard overview & interactive charts
  - [x] Settings (profile, password, active sessions — 16 unit tests) & Admin Console (7 unit tests)

---

## Phase 6 — Hardening, Caching & DevOps
- [x] `backend/Dockerfile` (multi-stage Temurin 21) & local `docker-compose.yml` (`postgres` + `app`)
- [x] Backend test base (JUnit 5 + Mockito — 396 active tests passing across Auth, Users, Accounts, Categories, Transactions, Budgets, Analytics, Admin & Balance sync)
- [ ] Frontend `Dockerfile` (Nginx) + full-stack `docker-compose.yml`
- [ ] Unit & integration tests expansion (Testcontainers for PostgreSQL)
- [ ] Redis caching (dashboard summary, category tree) & distributed rate limiting / lock
- [ ] Scheduled jobs (clean expired refresh tokens, periodic summaries)
- [ ] Security hardening (CORS policy, secure headers, account lockout, audit logs)
- [ ] Observability (Spring Actuator, Prometheus, Grafana) & GitHub Actions CI/CD

---

## Phase 7 — Automation, AI & Mobile (Long-Term / Optional)
- [ ] **Receipt Upload & OCR:** MinIO/S3 storage + OCR pipeline (`Receipts` entity & `OCRStatus` already in DB)
- [ ] **Email Transaction Ingestion:** Gmail/Graph API + bank email parsers + idempotency + Kafka
- [ ] **ML Insights:** Auto-categorization, spending forecasting, anomaly detection
- [ ] **AI Financial Assistant:** Spring AI with Tool Calling (no hallucination) + RAG (`pgvector`)
- [ ] **Mobile App (`mobile/`):** React Native + Expo reusing TypeScript types & `/api/v1`
