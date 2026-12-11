# Performance Optimization Log

Tài liệu ghi nhận các đợt tối ưu hiệu năng của **Valence** kèm số liệu đo đạc thực tế trước/sau.

---

## Pass 1 — Backend Cold-Start, Caching & Oracle ARM64 Tuning (2026-12-11)

- **Branch / Commit:** `feature/backend-performance-optimization` (`544ba1f`)
- **Môi trường đo:** Oracle Cloud Ampere A1 (`2 OCPU`, `12GB RAM`), Docker Compose (`Spring Boot 4.1` / `Java 21` + `PostgreSQL 16`) sau Nginx SSL.
- **Kiểm thử:** `mvn -f backend/pom.xml test` — **513 tests run, 0 failures, 0 errors, 1 skipped**.

### 1.1. Số liệu đo đạc (Benchmark)

Đo trực tiếp trên `GET https://api.valenceapp.dev/api/v1/analytics/summary` (đã bao gồm TLS handshake) ngay sau khi container khởi động:

| Chỉ số | `main` (Trước) | `feature/backend-performance-optimization` (Sau, Postgres ổn định) | Cải thiện |
|---|---|---|---|
| **Cold 1st Request** | `0.410s` / `0.663s` / `0.433s` (**TB ~502 ms**) | `0.248s` / `0.220s` (**TB ~234 ms**) | **~53% nhanh hơn** |
| **Warm 2nd Request** | `0.263s` / `0.249s` / `0.250s` (**TB ~254 ms**) | `0.104s` / `0.090s` (**TB ~97 ms**) | **~62% nhanh hơn** |
| **Query `users` / lần mở Dashboard** | **~16 queries** (8 filter + 8 service) | **0–1 query** | **Giảm ~94%** |

> **Lưu ý:** Ở lần chạy đầu tiên ngay sau `docker compose up -d --build` (`0.497s` cold / `0.181s` warm), PostgreSQL đang khởi tạo `shared_buffers=1GB` mới và Hibernate tạo mới 10 `@Index`; các lần restart sau ổn định ở `220–248 ms` cold và `90–104 ms` warm.

### 1.2. Các hạng mục đã tối ưu

- **Cold-Start & Warm-up:**
  - `application.yaml`: bật `spring.mvc.servlet.load-on-startup: 1`, `spring.jpa.open-in-view: false`, tắt `show-sql`/`format_sql` mặc định (`${JPA_SHOW_SQL:false}`), bật `server.compression.enabled: true` và Hibernate JDBC batching (`batch_size: 25`).
  - `ApplicationStartupWarmup`: chạy `SELECT 1` và `COUNT` nhẹ trên `ApplicationReadyEvent` để làm nóng HikariCP và Hibernate trước khi nhận request đầu tiên.
  - `backend/Dockerfile`: extract sẵn fat JAR bằng `-Djarmode=tools` và chạy với `-XX:+UseG1GC -XX:+AlwaysPreTouch`.
- **HikariCP & PostgreSQL (`12GB RAM`):**
  - `application.yaml`: `minimum-idle: 5`, `maximum-pool-size: 15`, `reWriteBatchedInserts=true`, `preparedStatementCacheQueries=256`.
  - `docker-compose.yml`: `JAVA_TOOL_OPTIONS=-Xms512m -Xmx1536m -XX:+ExitOnOutOfMemoryError`; PostgreSQL `shm_size: 512m`, `shared_buffers=1GB`, `effective_cache_size=4GB`, `work_mem=16MB`, `maintenance_work_mem=256MB`, `random_page_cost=1.1`, `max_connections=50`.
- **Security, CORS & JWT:**
  - `SecurityConfig`: `setMaxAge(3600L)` để browser cache CORS `OPTIONS` preflight 1 giờ.
  - `JwtUtils` & `JwtAuthenticationFilter`: cache sẵn `SecretKey` + `JwtParser` thread-safe và tái sử dụng static `ObjectMapper`.
- **Giảm query `users` lặp lại:**
  - `CacheConfig` + `UserDetailsServiceImpl`: dùng **Caffeine** (`userDetails`, TTL `5m`, max `2,000`) kèm `@CacheEvict` ở `UserServiceImpl` và `AdminServiceImpl`.
  - `SecurityUserContext`: lấy `id` và `defaultCurrency` từ `UserDetailsImpl` trong `SecurityContextHolder` (và `getReferenceById` khi tạo entity) cho 6 domain services (`Analytics`, `Transactions`, `Budgets`, `Accounts`, `Categories`, `RecurringTransactions`).
- **Composite Database Indexes (`@Table(indexes = ...)`):**
  - `transactions`: `(user_id, deleted_at, transaction_date)`, `(account_id, deleted_at)`, `(category_id, deleted_at)`
  - `accounts`: `(user_id, deleted_at)`
  - `budgets`: `(user_id, deleted_at, is_active)`
  - `categories`: `(user_id, deleted_at)`, `(is_default, deleted_at)`
  - `refresh_tokens`: `(user_id, is_revoked)`
  - `recurring_transactions`: `(user_id, deleted_at)`, `(is_active, deleted_at, next_execution_date)`

### 1.3. CV Bullet Points (English)

- *Reduced API cold-start latency by **~53% (502 ms → 234 ms)** and warm response time by **~62% (254 ms → 97 ms)** on Oracle Cloud ARM64 by implementing eager `DispatcherServlet` initialization, startup DB/JPA warm-up, Spring Boot exploded JAR layout, `JwtParser` caching, and PostgreSQL tuning.*
- *Eliminated redundant per-request user lookups using **Caffeine** caching and `SecurityContextHolder` principal reuse, cutting `users` table queries on dashboard load by **~94% (16 → 0–1 queries)** alongside composite `@Index` optimization.*
