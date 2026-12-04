# ADR 0003: Domain Events for Account Balance Synchronization

- **Status:** Accepted *(Reconstructed decision based on `TransactionChangedEvent.java`, `AccountBalanceEventListener.java`, and `TransactionsServiceImpl.java`)*
- **Date:** 2026-12-04 *(documented)*

---

## Context

`accounts.current_balance` is a denormalized balance stored alongside `accounts.initial_balance` so account listings and dashboard queries do not have to sum all historical transactions on every read. Whenever a transaction is created, updated, or soft-deleted, the affected account's `current_balance` must stay consistent.

## Decision

Decouple transaction mutations from balance recalculation using Spring's in-process **domain event** mechanism:
- `TransactionsServiceImpl` publishes `TransactionChangedEvent(accountId)` via `ApplicationEventPublisher`.
- `AccountBalanceEventListener` handles `@EventListener` synchronously and calls `AccountsService.updateAccountBalance(accountId)`.

## Alternatives Considered

- **Direct service-to-service call (`TransactionsServiceImpl` calling `AccountsService` directly):** Simpler call stack, but couples transaction persistence logic directly to account balance update logic.
- **Compute balance dynamically on every read:** Eliminates denormalization drift, at the cost of aggregating `transactions` on every `GET /api/v1/accounts` request.
- **Asynchronous / message-broker events (e.g., Kafka/RabbitMQ):** Introduces eventual consistency and broker infrastructure overhead unnecessary inside a single-database monolith.

## Consequences

- **Positive:** Keeps `TransactionsServiceImpl` focused on transaction rules while guaranteeing `current_balance` updates run inside the same `@Transactional` boundary as the transaction write (`@EventListener` executes synchronously in the publisher's thread/transaction).
- **Negative / Trade-offs:** Because `@EventListener` is synchronous (not `@Async` or `@TransactionalEventListener`), a failure in `updateAccountBalance` rolls back the transaction write (which is desirable for consistency, but means event handling is not non-blocking).

## References

- [Workflows & Conventions](../api/workflows-and-conventions.md)
- [TransactionChangedEvent.java](../../backend/src/main/java/com/khanhpham/financetracker/event/TransactionChangedEvent.java)
- [AccountBalanceEventListener.java](../../backend/src/main/java/com/khanhpham/financetracker/event/listener/AccountBalanceEventListener.java)
