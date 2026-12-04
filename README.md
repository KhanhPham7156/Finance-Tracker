<div align="center">

# Personal Finance Manager

**A modern, full-stack personal finance management monorepo built with Spring Boot 4, React 19, TypeScript, and PostgreSQL.**

Track financial accounts, categorize income and expenses, monitor budgets in real time, and manage multi-device sessions with precision arithmetic end-to-end.

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?style=flat-square)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19-61DAFB?style=flat-square)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.8-3178C6?style=flat-square)](https://www.typescriptlang.org/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square)](https://www.docker.com/)
[![Tests](https://img.shields.io/badge/Backend_Tests-387_Passing-2EA44F?style=flat-square)](#testing)

[Features](#key-features) |
[Architecture](#architecture) |
[Tech Stack](#tech-stack) |
[Quick Start](#quick-start) |
[API Overview](#api-overview) |
[Testing](#testing) |
[Roadmap](#roadmap)

</div>

---

## Key Features

- **Stateless Auth & Session Management** — JWT access tokens paired with rotating refresh tokens, multi-device session tracking (`GET/DELETE /api/v1/auth/sessions`), BCrypt password hashing, and role-based access control (`ROLE_USER`, `ROLE_ADMIN`).
- **Production-Ready API Protection** — Token-bucket rate limiting via **Bucket4j**, centralized error responses via `GlobalExceptionHandler`, strict Bean Validation, and interactive **OpenAPI / Swagger UI** documentation.
- **Multi-Account Management & Event-Driven Balance Sync** — Supports `CASH`, `BANK`, `E_WALLET`, and `CREDIT_CARD` accounts. Creating, updating, or soft-deleting a transaction publishes a `TransactionChangedEvent` that automatically recalculates the account's current balance.
- **Hierarchical Categories** — Flat and nested 2-level category trees (`INCOME` / `EXPENSE`), pre-seeded system defaults protected from accidental deletion, custom user categories, and cascading soft-delete/restore.
- **Transactions with Dynamic Filtering & Pagination** — Full CRUD with JPA `Specification` queries supporting date ranges, account/category filters, min/max amount bounds, keyword search, sorting, and pagination.
- **Real-Time Budget Tracking & Alerts** — Configurable `DAILY`, `WEEKLY`, `MONTHLY`, and `YEARLY` spending limits with overlap protection, live progress metrics (`spent`, `remaining`, `spentPercentage`, `daysRemaining`, `isOverBudget`), and threshold/overspending alerts (`>= 80%` warning, `> 100%` exceeded).
- **Exact Monetary Precision** — Zero floating-point rounding errors: `BigDecimal` end-to-end across JPA entities, DTOs, and JSON on the backend; `decimal.js` and `Intl.NumberFormat` on the frontend.

---

## Architecture

```mermaid
flowchart LR
    subgraph Client ["Frontend (React 19 + Vite)"]
        UI["Feature Modules<br/>(Auth, Accounts, Transactions, Budgets)"]
        API["Axios Client<br/>(JWT + 401 Refresh Rotation)"]
        UI --> API
    end

    subgraph Backend ["Backend (Spring Boot 4.1)"]
        FILTERS["Security & Rate Limit<br/>(JWT Filter + Bucket4j)"]
        CTRL["REST Controllers<br/>(/api/v1/**)"]
        SVC["Service Layer<br/>(@Transactional Business Logic)"]
        EVT["Domain Events<br/>(TransactionChangedEvent)"]
        REPO["Spring Data JPA<br/>(Repositories + Specifications)"]

        FILTERS --> CTRL --> SVC --> REPO
        SVC -.->|publishes| EVT
        EVT -.->|recalculates balance| SVC
    end

    DB[("PostgreSQL 16")]

    API -->|HTTP / JSON| FILTERS
    REPO --> DB
```

For deeper layer responsibilities and design decisions, see [`docs/README.md`](./docs/README.md) and [`docs/architecture/system-overview.md`](./docs/architecture/system-overview.md).

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot 4.1, Spring Security, Spring Data JPA, JJWT `0.12.6`, Bucket4j `8.10`, Springdoc OpenAPI (Swagger UI), Lombok |
| **Frontend** | React 19, TypeScript 5.8, Vite 6, Tailwind CSS v4, React Router 7, TanStack Query, Axios, Zustand, React Hook Form + Zod, Recharts, `decimal.js`, Lucide Icons |
| **Database** | PostgreSQL 16 (soft-deletes, `NUMERIC` monetary columns, indexed `snake_case` schema) |
| **Testing** | JUnit 5, Mockito, Spring MockMvc (`@WebMvcTest` + Spring Security test support), AssertJ |
| **DevOps** | Docker (multi-stage Eclipse Temurin 21), Docker Compose |

---

## Monorepo Structure

```text
Finance-Tracker/
├── backend/                          # Spring Boot 4.1 REST API
│   ├── src/main/java/com/khanhpham/financetracker/
│   │   ├── config/                   # SecurityConfig, OpenApiConfig, RateLimitConfig, DataLoader
│   │   ├── controller/               # Thin REST controllers (/api/v1/**)
│   │   ├── dto/                      # Request & Response DTOs (never expose entities)
│   │   ├── event/                    # TransactionChangedEvent & AccountBalanceEventListener
│   │   ├── exception/                # Custom exceptions & GlobalExceptionHandler
│   │   ├── model/                    # JPA entities & domain enums
│   │   ├── repository/               # Spring Data JPA repositories & Specifications
│   │   ├── security/                 # JWT utils, filters, UserDetails, RateLimitingFilter
│   │   ├── service/                  # Service interfaces & @Transactional implementations
│   │   └── util/                     # Entity <-> DTO mappers & seed data
│   ├── src/test/                     # 387 unit, MockMvc & integration tests
│   └── Dockerfile                    # Multi-stage Java 21 container build
├── frontend/                         # React 19 + TypeScript + Vite SPA
│   └── src/
│       ├── app/                      # Root App, TanStack Query provider, Router
│       ├── components/               # Shared layout & UI primitives
│       ├── features/                 # Domain modules (auth, dashboard, transactions, accounts, budgets, categories, settings)
│       ├── lib/                      # api-client.ts (JWT refresh), money.ts (decimal.js), cn.ts
│       ├── stores/                   # Zustand stores
│       └── types/                    # Shared API & money types
├── docs/                             # Architecture, Database, API & Roadmap documentation
├── docker-compose.yml                # PostgreSQL 16 + Backend API stack
└── AGENTS.md                         # Project conventions & engineering rules
```

---

## Quick Start

### Prerequisites

- **Docker & Docker Compose** (recommended for fastest startup), or
- **Java 21+**, **Maven** (wrapper included), **Node.js 20+**, and **PostgreSQL 16** for local development.

### Option 1: Run Backend + PostgreSQL with Docker Compose

```bash
# Start PostgreSQL 16 and the Spring Boot API
docker compose up -d --build

# Check service status
docker compose ps
```

- **API Base URL:** `http://localhost:8080/api/v1`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`

### Option 2: Run Locally (Backend + Frontend)

```bash
# 1. Start PostgreSQL (via Docker or local installation)
docker compose up -d postgres

# 2. Run Spring Boot backend (port 8080)
cd backend
./mvnw spring-boot:run          # Linux / macOS
mvnw.cmd spring-boot:run        # Windows

# 3. Run React frontend (port 5173, proxies /api/v1 -> localhost:8080)
cd ../frontend
npm install
npm run dev
```

### Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/finance_tracker` | PostgreSQL JDBC connection URL |
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `postgres` | Database password |
| `JWT_SECRET` | _(dev fallback)_ | 256-bit secret key for signing JWTs |
| `JWT_EXPIRATION` | `900000` | Access token lifetime in milliseconds (15 min) |
| `APP_PORT` | `8080` | Backend HTTP port |
| `DB_PORT` | `5432` | Exposed PostgreSQL port |

---

## API Overview

All endpoints are prefixed with `/api/v1` and return consistent DTOs and structured error payloads.

| Module | Base Path | Key Capabilities |
|---|---|---|
| **Auth & Sessions** | `/api/v1/auth` | Register, login (username/email), refresh rotation, logout, list & revoke sessions |
| **Users / Profile** | `/api/v1/users` | Get & update current profile, change password |
| **Accounts** | `/api/v1/accounts` | Full CRUD (`CASH`, `BANK`, `E_WALLET`, `CREDIT_CARD`), soft-delete |
| **Categories** | `/api/v1/categories` | Flat & tree listing (`tree=true`, `type`), custom CRUD, cascade soft-delete |
| **Transactions** | `/api/v1/transactions` | Full CRUD, multi-criteria filtering, search, pagination, automatic balance sync |
| **Budgets** | `/api/v1/budgets` | Active budget listing, CRUD (`DAILY`/`WEEKLY`/`MONTHLY`/`YEARLY`), live progress & threshold alerts |
| **Analytics** | `/api/v1/analytics` | Cash-flow summary, category breakdown (%), balance history, top spending categories & period-over-period comparison |
| **Admin** | `/api/v1/admin` | `ROLE_ADMIN` user lifecycle, cross-user accounts, default categories CRUD & seeding |

Full endpoint reference and error contract: [`docs/api.md`](./docs/api.md)

---

## Testing

The backend includes **387 active automated tests** covering Service business logic, MockMvc HTTP/validation/security boundaries (`401`/`403`/`404`/`409`/`400`), and event-driven balance recalculation.

```bash
# Run all backend tests
cd backend && ./mvnw test        # Linux / macOS
cd backend && mvnw.cmd test      # Windows

# Run a single test class
mvn -f backend/pom.xml test -Dtest=AuthControllerTest

# Frontend typecheck, lint & production build
npm --prefix frontend run lint
npm --prefix frontend run build
```

<details>
<summary><strong>Test Suite Breakdown (19 active test classes)</strong></summary>

- **Controller Tests (MockMvc + Security):** `AuthControllerTest`, `UsersControllerTest`, `AccountsControllerTest`, `CategoriesControllerTest`, `TransactionsControllerTest`, `BudgetsControllerTest`, `AnalyticsControllerTest`, `AdminControllerTest`, `AdminCategoriesControllerTest`
- **Service Unit Tests (Mockito):** `AuthServiceImplTest`, `UserServiceImplTest`, `AccountsServiceImplTest`, `CategoriesServiceImplTest`, `TransactionsServiceImplTest`, `BudgetsServiceImplTest`, `AnalyticsServiceImplTest`, `AdminServiceImplTest`, `AdminCategoriesServiceImplTest`
- **Integration Tests:** `AccountBalanceIntegrationTest`
- _Note: `FinanceManagerApplicationTests#contextLoads` is intentionally `@Disabled` so the suite runs fast without requiring a live PostgreSQL instance._

</details>

---

## Roadmap

| Phase | Scope | Status |
|---|---|---|
| **Phase 1** | Auth, JWT Rotation, Sessions, User Profile, RBAC, Rate Limiting | Implemented |
| **Phase 2** | Financial Accounts, Event-Driven Balance Sync, Categories Tree & Seeding | Implemented |
| **Phase 3** | Transactions CRUD, JPA Specification Filters, Search & Pagination | Implemented |
| **Phase 4** | Budgets CRUD, Real-Time Progress & Threshold Alerts | Implemented |
| **Phase 5** | Dashboard Analytics API (`/api/v1/analytics`) & Web UI Wiring (UI pages currently scaffolds / `PagePlaceholder`) | In Progress |
| **Phase 6** | Redis Caching, Observability (Actuator/Prometheus), CI/CD | Planned |
| **Phase 7** | Receipt OCR, Bank Email Ingestion, AI Financial Assistant, Mobile App | Planned |

See [`docs/roadmap.md`](./docs/roadmap.md) for the complete milestone checklist.

---

## Documentation

- [`docs/README.md`](./docs/README.md) — **Documentation Index** (recommended starting point)
- [`docs/architecture/system-overview.md`](./docs/architecture/system-overview.md) — System architecture, context diagram & layer responsibilities
- [`docs/architecture/database-schema.md`](./docs/architecture/database-schema.md) — Database ER diagram, schema & constraints
- [`docs/api/authentication-flow.md`](./docs/api/authentication-flow.md) & [`docs/api.md`](./docs/api.md) — Auth lifecycle & REST API overview
- [`docs/guides/local-setup.md`](./docs/guides/local-setup.md) — Local setup, environment variables & testing
- [`docs/deployment/docker-and-infrastructure.md`](./docs/deployment/docker-and-infrastructure.md) — Docker setup & production recommendations
- [`docs/security/security-overview.md`](./docs/security/security-overview.md) — Security controls & limitations
- [`docs/roadmap.md`](./docs/roadmap.md) — Feature milestones & current implementation status

---

<div align="center">

Maintained by [KhanhPham7156](https://github.com/KhanhPham7156)

</div>
