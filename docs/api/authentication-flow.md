# Authentication Flow

Personal Finance Manager uses **stateless JWT access tokens** combined with **database-backed rotating refresh tokens** (`refresh_tokens` table).

---

## Sequence Diagram (Login, Request, Refresh Rotation, Logout)

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant SPA as React SPA (api-client.ts + authStore)
    participant Filter as Security Filters (JwtAuth + RateLimit)
    participant Auth as AuthController / AuthServiceImpl
    participant DB as PostgreSQL (users, refresh_tokens)

    User->>SPA: Submit credentials (usernameOrEmail + password)
    SPA->>Auth: POST /api/v1/auth/login
    Auth->>DB: Lookup active user (deleted_at IS NULL) & verify BCrypt
    Auth->>DB: Update last_login_at & insert RefreshTokens (UUID, device, IP, UA)
    Auth-->>SPA: 200 OK { accessToken (JWT), refreshToken (UUID), user }
    SPA->>SPA: Store tokens in authStore

    Note over SPA,DB: Authenticated API Request
    SPA->>Filter: GET /api/v1/accounts (Authorization: Bearer accessToken)
    Filter->>Filter: JwtUtils.validateJwtToken() + load UserDetails
    Filter->>DB: Load user & check isEnabled()
    Filter-->>SPA: 200 OK (or 401 if JWT expired / invalid)

    Note over SPA,DB: Automatic 401 Refresh Rotation (api-client.ts)
    SPA->>SPA: Single-flight refreshPromise deduplicates concurrent 401s
    SPA->>Auth: POST /api/v1/auth/refresh { refreshToken }
    Auth->>DB: Find non-revoked RefreshTokens & check expires_at
    Auth->>DB: Delete old RefreshTokens & insert rotated RefreshTokens
    Auth-->>SPA: 200 OK { new accessToken, new refreshToken, user }
    SPA->>Filter: Retry original request with new Bearer token

    Note over SPA,DB: Logout
    SPA->>Auth: POST /api/v1/auth/logout { refreshToken }
    Auth->>DB: Mark RefreshTokens.is_revoked = true (or delete)
    Auth-->>SPA: 200 OK
```

---

## Token Lifetimes & Configuration

Configured in `backend/src/main/resources/application.yaml`:

| Token Type | Storage / Format | Default Lifetime | Config Property |
|---|---|---|---|
| **Access Token** | Stateless HMAC-SHA JWT (`jjwt`) | `900000` ms (15 min) | `app.jwt.expiration-ms` (`JWT_EXPIRATION`) |
| **Refresh Token** | Opaque `UUID` in `refresh_tokens` table | `604800000` ms (7 days) | `app.jwt.refresh-expiration-ms` |

---

## Session Management Endpoints

- `GET /api/v1/auth/sessions` — Lists active, non-revoked sessions (`SessionResponse`: `deviceName`, `ipAddress`, `userAgent`, `expiresAt`, `createdAt`) for the authenticated user.
- `DELETE /api/v1/auth/sessions/{id}` — Revokes a specific session belonging to the current user.
- Admin actions (`PUT /api/v1/admin/users/{id}/disable`, `DELETE /api/v1/admin/users/{id}`) revoke all active refresh tokens for the target user.

---

## Frontend Integration Notes

- `frontend/src/lib/api-client.ts` attaches `Authorization: Bearer <accessToken>` on every request.
- On `401 Unauthorized` (excluding `/auth/**` URLs), `api-client.ts` uses a shared `refreshPromise` so multiple concurrent failing requests trigger only **one** `POST /api/v1/auth/refresh` call (preventing race conditions with single-use refresh token rotation).
- If refresh fails, `useAuthStore.getState().logout()` clears client auth state.
