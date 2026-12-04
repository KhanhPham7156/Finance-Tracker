# Docker & Infrastructure

This document clearly separates **what is currently implemented** in the repository from **recommendations for production deployment**.

---

## 1. Current Implementation

### Container & Local Stack (`docker-compose.yml` + `backend/Dockerfile`)

`docker-compose.yml` defines two services on the default Compose bridge network:
1. **`postgres` (`finance-tracker-db`):**
   - Image: `postgres:16-alpine`
   - Port: `${DB_PORT:-5432}:5432`
   - Persistence: Named volume `postgres_data:/var/lib/postgresql/data`
   - Health check: `pg_isready -U ${DB_USERNAME:-postgres} -d ${POSTGRES_DB:-finance_tracker}` (every `10s`, timeout `5s`, `5` retries)
2. **`app` (`finance-tracker-app`):**
   - Built from `backend/Dockerfile` (multi-stage build: `maven:3.9-eclipse-temurin-21` compiles the JAR with `-DskipTests`, then copies `app.jar` into `eclipse-temurin:21-jre-alpine`).
   - Depends on `postgres` with `condition: service_healthy`.
   - Port: `${APP_PORT:-8080}:8080`
   - Connects to `jdbc:postgresql://postgres:5432/${POSTGRES_DB:-finance_tracker}`.

### Current Deployment Diagram

```mermaid
flowchart LR
    DEV["Developer Browser<br/>(:5173)"]
    VITE["Vite Dev Server<br/>(Local host · npm run dev)"]

    subgraph DockerCompose ["Docker Compose Network (docker-compose.yml)"]
        APP["finance-tracker-app<br/>(Spring Boot 4.1 · :8080)"]
        DB[("finance-tracker-db<br/>(postgres:16-alpine · :5432)")]
        VOL[("Volume: postgres_data")]
    end

    DEV --> VITE
    VITE -->|"/api proxy -> localhost:8080"| APP
    APP -->|"JDBC :5432"| DB
    DB --- VOL
```

### Health Checks & Troubleshooting (Current)
- **PostgreSQL health:** `docker compose ps` checks the `pg_isready` health check.
- **Backend readiness:** Spring Boot Actuator (`/actuator/health`) is **not** currently included in `backend/pom.xml`. Verify backend startup via `docker compose logs -f app` or `http://localhost:8080/swagger-ui.html`.
- **Frontend container:** There is currently **no** `frontend/Dockerfile` or Nginx service in `docker-compose.yml`.
- **CI/CD:** There are currently **no** GitHub Actions workflows or automated deployment pipelines in the repository.

---

## 2. Production Recommendations *(Not Yet Implemented)*

Before deploying this application to a production environment, address the following gaps (also tracked in Phase 6 of [`docs/roadmap.md`](../roadmap.md)):

1. **Reverse Proxy & TLS Termination:** Place Nginx, Traefik, or a cloud load balancer in front of both the built frontend static bundle and the Spring Boot API to terminate HTTPS/TLS and route `/api/v1` and `/` on the same origin (or configure explicit CORS in `SecurityConfig`).
2. **Frontend Containerization:** Add a multi-stage `frontend/Dockerfile` (`npm run build` → `nginx:alpine`) and wire it into a production Compose/orchestration manifest.
3. **Database Migrations:** Replace `spring.jpa.hibernate.ddl-auto: update` with versioned **Flyway** or **Liquibase** migrations and set `ddl-auto: validate` in production.
4. **Secrets Management:** Never use the `docker-compose.yml` fallback `JWT_SECRET` or `postgres/postgres` credentials in production; inject secrets via a secrets manager or deployment environment.
5. **Observability & Health Probes:** Add `spring-boot-starter-actuator` (`/actuator/health`) and metrics (`/actuator/prometheus`) for container health checks and monitoring.
6. **Distributed Rate Limiting & Caching:** Move Bucket4j state out of JVM `ConcurrentHashMap` into Redis if running multiple backend instances, and ensure trusted proxy headers are configured for `X-Forwarded-For`.
7. **Automated CI/CD:** Add a pipeline (e.g., GitHub Actions) to run `mvn -f backend/pom.xml test`, `npm --prefix frontend run lint`, and `npm --prefix frontend run build` on pull requests.
