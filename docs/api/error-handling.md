# Error Handling

All unhandled exceptions and domain errors in the backend are centralized in `GlobalExceptionHandler` (`@ControllerAdvice`) and returned as structured JSON using `ApiException`—raw stack traces are never exposed to clients.

---

## Standard Error Payload (`ApiException`)

```json
{
  "timestamp": "2026-12-04T15:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid request data",
  "path": "/api/v1/transactions",
  "details": {
    "amount": "must be greater than 0"
  }
}
```

- `details` (`Map<String, String>`) is populated on Bean Validation (`MethodArgumentNotValidException`) failures and omitted/null for other errors.
- Filter-level rejections (`JwtAuthenticationFilter` disabled-user check, `AuthEntryPointJwt` unauthorized response, and `RateLimitingFilter` `429 Too Many Requests`) also serialize `ApiException` JSON directly to `HttpServletResponse`.

---

## Exception-to-HTTP Status Mapping

Verified in `GlobalExceptionHandler.java`:

| HTTP Status | Exception Classes | Typical Cause |
|---|---|---|
| `400 Bad Request` | `MethodArgumentNotValidException`, `IllegalArgumentException`, `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException` | DTO validation failure, malformed JSON, invalid query/path parameter type, invalid domain argument |
| `401 Unauthorized` | `BadCredentialsException`, `AuthenticationException` (+ `AuthEntryPointJwt`) | Wrong username/password, missing/invalid/expired JWT |
| `403 Forbidden` | `DisabledException`, `UserDisabledException`, `TokenRefreshException`, `AccessDeniedException` | Disabled user account, expired/revoked/missing refresh token, insufficient role (`@PreAuthorize`) |
| `404 Not Found` | `UsernameNotFoundException`, `ResourceNotFoundException` (and domain `*NotFoundException` subclasses) | Missing or soft-deleted user, account, category, transaction, recurring transaction, or budget |
| `405 Method Not Allowed` | `HttpRequestMethodNotSupportedException` | Wrong HTTP verb on an endpoint |
| `409 Conflict` | `UserAlreadyExistsException`, `AccountAlreadyExistsException`, `CategoryAlreadyExistsException`, `BudgetAlreadyExistsException` | Duplicate username/email, duplicate account/category name, overlapping active budget |
| `429 Too Many Requests` | Handled by `RateLimitingFilter` | Bucket4j token bucket exhausted (includes `Retry-After` and `X-RateLimit-*` headers) |
| `500 Internal Server Error` | Fallback `Exception` | Unexpected server error; returns generic `"System error, please try again later"` |
