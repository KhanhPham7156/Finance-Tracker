# ADR 0004: End-to-End Arbitrary-Precision Decimal Arithmetic

- **Status:** Accepted *(Reconstructed decision based on JPA entities, `AGENTS.md`, and `frontend/src/lib/money.ts`)*
- **Date:** 2026-12-04 *(documented)*

---

## Context

Financial applications suffer from binary floating-point rounding inaccuracies when representing base-10 currency values with `double`/`float` on the JVM or IEEE-754 `number` in JavaScript.

## Decision

Enforce **base-10 arbitrary-precision arithmetic end-to-end**:
- **Database & Backend:** Store monetary columns as PostgreSQL `NUMERIC(18, 2)` (`NUMERIC(19, 4)` on `receipts.ocr_amount`) and map them to `java.math.BigDecimal` across JPA entities and DTOs.
- **Frontend:** Parse and compute monetary values using `decimal.js` (`toDecimal()` in `frontend/src/lib/money.ts`) and format for display via `Intl.NumberFormat` (`formatMoney()`).

## Alternatives Considered

- **`double` / `float` and native JS `number`:** Fast and native, but introduces representation errors (e.g., `0.1 + 0.2 !== 0.3`).
- **Integer minor units (e.g., `long` cents):** Avoids floating-point errors for single-scale currencies, but requires explicit scale conversion per currency (e.g., `VND` has 0 minor decimals vs `USD` with 2).

## Consequences

- **Positive:** Eliminates floating-point drift across persistence, balance recalculation, budget progress, and analytics percentages.
- **Negative / Trade-offs:** Developers must avoid raw JS arithmetic on amounts and use `BigDecimal`/`decimal.js` helpers; note that `formatMoney()` currently converts `toDecimal(value).toNumber()` right at the final `Intl.NumberFormat` display step, which is safe for typical display ranges but should be kept display-only.

## References

- [Database Schema](../architecture/database-schema.md)
- [Coding Conventions](../guides/coding-conventions.md)
- [money.ts](../../frontend/src/lib/money.ts)
