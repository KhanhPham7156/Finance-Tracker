# ADR 0002: Stateless JWT Access Tokens with Database-Backed Refresh Token Rotation

- **Status:** Accepted *(Reconstructed decision based on `SecurityConfig.java`, `JwtUtils.java`, `AuthServiceImpl.java`, and `api-client.ts`)*
- **Date:** 2026-12-04 *(documented)*

---

## Context

The application serves a browser-based SPA (`frontend/`) and aims to support multi-device sessions (`GET /api/v1/auth/sessions`, `DELETE /api/v1/auth/sessions/{id}`) without relying on server-side HTTP sessions (`SessionCreationPolicy.STATELESS`).

## Decision

Use a **hybrid token strategy**:
1. **Short-lived stateless JWT access tokens** (default `900000` ms / 15 minutes, signed with HMAC-SHA via `jjwt`) sent in `Authorization: Bearer <token>`.
2. **Long-lived opaque UUID refresh tokens** (default `604800000` ms / 7 days) persisted in PostgreSQL (`refresh_tokens` table) with `device_name`, `user_agent`, `ip_address`, `expires_at`, and `is_revoked`.
3. **Refresh token rotation:** On `POST /api/v1/auth/refresh`, the backend deletes the presented refresh token record and issues a brand-new refresh token + access token pair (`AuthServiceImpl#refreshToken`).

## Alternatives Considered

- **Stateful server sessions (cookies + Redis/DB session store):** Simplifies immediate revocation but couples API clients to cookie/session state and CSRF protection.
- **Pure stateless JWTs (no DB refresh store):** Prevents server-side session listing, per-device logout, and immediate refresh revocation when an admin disables a user.

## Consequences

- **Positive:** Supports multi-device session visibility and revocation; disabling/deleting a user revokes all active refresh tokens; access tokens do not require a DB lookup on every request (though `JwtAuthenticationFilter` still loads `UserDetails` via `UserDetailsServiceImpl` to verify `isEnabled()`).
- **Negative / Trade-offs:** Access tokens remain valid until expiry (up to 15 minutes) if a user is disabled mid-window unless `UserDetailsServiceImpl` rejects them; `api-client.ts` / `authStore.ts` must coordinate concurrent `401` refreshes using a single-flight `refreshPromise` so rotated tokens do not race.

## References

- [Authentication Flow](../api/authentication-flow.md)
- [Security Overview](../security/security-overview.md)
- [AuthServiceImpl.java](../../backend/src/main/java/com/khanhpham/financetracker/service/impl/AuthServiceImpl.java)
- [api-client.ts](../../frontend/src/lib/api-client.ts)
