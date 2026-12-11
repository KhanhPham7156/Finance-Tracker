# Testing Guide

---

## Backend Testing (`backend/src/test/`)

The backend uses **JUnit 5**, **Mockito**, **Spring MockMvc** (`@WebMvcTest` with Spring Security test support), and **AssertJ** (507 active tests passing, 1 `@Disabled`, across 22 test files).

### Running Backend Tests

```bash
# Run all tests (from repo root)
mvn -f backend/pom.xml test

# Or with Maven Wrapper
cd backend && ./mvnw test        # Linux / macOS
cd backend && .\mvnw.cmd test    # Windows

# Run a single test class
mvn -f backend/pom.xml test -Dtest=AuthControllerTest
```

### Test Suite Structure (22 Test Files)

| Category | Test Classes | Notes |
|---|---|---|
| **Controller Tests (`@WebMvcTest`)** | `AuthControllerTest`, `UsersControllerTest`, `AccountsControllerTest`, `CategoriesControllerTest`, `TransactionsControllerTest`, `RecurringTransactionsControllerTest`, `BudgetsControllerTest`, `AnalyticsControllerTest`, `AdminControllerTest`, `AdminCategoriesControllerTest` | Verify HTTP routing, Bean Validation (`400`), security/RBAC (`401`/`403`), and DTO serialization |
| **Service Unit Tests (Mockito)** | `AuthServiceImplTest`, `UserServiceImplTest`, `AccountsServiceImplTest`, `CategoriesServiceImplTest`, `TransactionsServiceImplTest`, `RecurringTransactionsServiceImplTest`, `BudgetsServiceImplTest`, `AnalyticsServiceImplTest`, `AdminServiceImplTest`, `AdminCategoriesServiceImplTest` | Verify business rules, ownership checks, edge cases, and exceptions |
| **Domain Event Integration Test** | `AccountBalanceIntegrationTest` | Uses `@SpringJUnitConfig` wiring `TransactionsServiceImpl`, `AccountBalanceEventListener`, and `AccountsServiceImpl` with mocked repositories to verify balance recalculation on transaction updates/deletes |
| **Application Context Test** | `FinanceManagerApplicationTests` | `contextLoads()` is marked `@Disabled("Requires live PostgreSQL database instance")` so the suite runs without a live database |

> **Current Gap:** There are no Testcontainers / live-PostgreSQL integration tests yet (listed under Phase 6 in `docs/roadmap.md`).

---

## Frontend Verification (`frontend/`)

`frontend/package.json` defines typechecking, linting, unit testing (`node --experimental-strip-types --test`, 15 test files / 107 tests), and production build scripts:

```bash
npm --prefix frontend run typecheck   # tsc --noEmit
npm --prefix frontend run lint        # eslint .
npm --prefix frontend test            # node --experimental-strip-types --test "src/**/*.test.ts"
npm --prefix frontend run build       # tsc -b && vite build
```
