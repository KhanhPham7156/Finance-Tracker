# Environment Variables

Verified against `backend/src/main/resources/application.yaml`, `docker-compose.yml`, `frontend/.env.example`, and `frontend/src/lib/api-client.ts`.

---

## Backend Variables

| Variable | Required | Default in `application.yaml` | Default in `docker-compose.yml` | Description |
|---|---|---|---|---|
| `DB_URL` | Yes | *(none — must be set)* | `jdbc:postgresql://postgres:5432/${POSTGRES_DB:-finance_tracker}` | PostgreSQL JDBC URL (e.g., `jdbc:postgresql://localhost:5432/finance_tracker` for local runs) |
| `DB_USERNAME` | Yes | *(none — must be set)* | `postgres` | PostgreSQL username |
| `DB_PASSWORD` | Yes | *(none — must be set)* | `postgres` | PostgreSQL password |
| `JWT_SECRET` | Yes | *(none — must be set)* | `change-this-to-a-secure-256-bit-secret-key-in-production` | HMAC-SHA signing key for JWTs (must be at least 256 bits / 32+ characters; **always override in production**) |
| `JWT_EXPIRATION` | No | `900000` (15 min) | `900000` | Access token lifetime in milliseconds |

### Docker Compose Port & Database Overrides
`docker-compose.yml` also reads:
- `POSTGRES_DB` (default: `finance_tracker`)
- `DB_PORT` (default: `5432`)
- `APP_PORT` (default: `8080`)

> **Templates:** Copy [`.env.example`](../../.env.example) to `.env` at the repo root for Docker Compose / backend variables, and [`frontend/.env.example`](../../frontend/.env.example) to `frontend/.env` for frontend variables.

---

## Frontend Variables (`frontend/.env.example`)

| Variable | Default | Description |
|---|---|---|
| `VITE_API_BASE_URL` | `/api/v1` | Base URL used by `apiClient` (`frontend/src/lib/api-client.ts`). Keep `/api/v1` in local dev to use Vite's `/api` proxy; set to `https://api.valenceapp.dev/api/v1` in production builds on Cloudflare Workers. |
