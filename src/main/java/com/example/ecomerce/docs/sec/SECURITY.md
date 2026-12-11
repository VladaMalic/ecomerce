# Security status and guidance

This document describes behavior verified in the current source, not a claim
that planned controls are active. The application uses Spring Security, JPA,
Thymeleaf, Redis caching, and a JWT service, but a dependency or service class
alone does not mean a protection is wired to every request.

## Current controls

| Area | Status | Current behavior and limitation |
|---|---|---|
| SQL injection | Implemented in existing repository access | Repositories use Spring Data/JPA derived queries; no raw SQL concatenation was found in the repository layer. Preserve parameterized JPA queries if custom queries are added. |
| XSS | In progress | The home page renders API-provided values with `textContent`, and Thymeleaf escapes normal template output. There is no comprehensive output-encoding policy/test coverage or explicit Content Security Policy. Keep untrusted values out of HTML/script contexts and avoid `th:utext`/`innerHTML` for them. |
| Password storage | In progress / inconsistent | `AuthService` uses BCrypt, but `UserService.createUser` persists the supplied password without encoding. The public `/user/add` path reaches this service. Do not treat all created accounts as safely hashed. |
| Authentication and authorization | Implemented for product writes | Form login remains; `/api/auth/login` issues JWTs, a request filter validates bearer tokens, refresh tokens rotate and revoke on use, and product mutations require `ROLE_ADMIN` for `admin@impact.md`. Category and user-management mutation authorization remains incomplete. |
| Brute-force resistance | Not implemented | No account lockout, failed-attempt tracking, delay, or login-attempt limiter is wired for `/login` or `/manual/login`. |
| Session fixation | In progress | Spring Security form-login defaults apply; no explicit session policy is configured. `/manual/login` manually sets an authentication token and should not be assumed to receive the same session-fixation treatment as framework-managed authentication. |
| Session hijacking and cookie hardening | Not implemented explicitly | No explicit session cookie `Secure`, `HttpOnly`, or `SameSite` settings, session timeout, concurrent-session limit, or session revocation mechanism were found. Use HTTPS and configure secure cookie/session settings at the application or trusted proxy layer. |
| CSRF | API exception | Spring Security protects browser/form requests; `/api/**` is excluded because these endpoints use bearer authentication. |
| Rate limiting | Not implemented | No request, IP, account, or authenticated-user rate limiter is wired. Redis is configured for caching; it is not currently used to enforce quotas. |
| CORS | Implemented with profile configuration | `/api/**` uses configured origin/method/header/credential values. Development defaults are permissive for local use; production values must be explicitly configured. CORS is not an authorization control. |
| JWT | Implemented for API authentication | HS256 bearer tokens are validated for signature and expiration on each request. Refresh tokens are opaque, stored hashed, locked during rotation, and rejected after their first use. Access tokens remain valid until their short configured expiration. |

## SQL injection

The current data access code uses Spring Data repositories and JPA rather than
building SQL from request strings. Continue to bind values as query parameters
for any custom JPQL/native query, avoid constructing query fragments from user
input, and review sorting/filtering fields against an allowlist. The MVC tests
are not SQL-injection tests and do not prove safety of future repository code.

## Cross-site scripting (XSS)

The home-page script inserts fetched values using `textContent`, which treats
them as text rather than markup. Preserve context-appropriate output encoding
in templates and client rendering; do not move untrusted values into
`innerHTML`, inline scripts, or unsafe URL contexts. Consider a restrictive
Content Security Policy and add tests for the rendered contexts before
introducing HTML rendering. No sanitizer or comprehensive XSS test suite is
currently configured.

## Brute force and authentication

There is no failed-login counter or login-specific throttling. Apply controls
to both `/login` and `/manual/login` if both remain supported. A robust policy
should combine IP/network throttling with normalized-account attempt tracking,
progressive delays, generic failure responses, monitoring, and recovery
protections. Avoid permanent account lockouts that allow denial of service.
No numeric threshold is active in this project; set thresholds through an
operational policy before implementing them.

There is no dedicated `/api/auth/register` route. `POST /user/add` is a public
user-creation endpoint, has no registration-specific throttle, and currently
uses a service that stores the password without BCrypt. Restrict or replace
that route and ensure all account-creation flows hash passwords before
persistence before exposing registration to untrusted clients.

## Sessions and session hijacking

Use HTTPS end-to-end, mark session cookies `Secure`, `HttpOnly`, and an
appropriate `SameSite` value, rotate the session identifier after successful
authentication, and define idle/absolute expiry and logout invalidation.
Explicit application settings for those cookie/session controls were not
found. Spring Security's default form-login behavior does not establish that
the custom `/manual/login` flow or deployment proxy has equivalent behavior.
The API bearer filter is separate from the form-login session. Logging out
revokes the submitted refresh token; already-issued access tokens remain valid
until expiration.

## Rate-limit scope

No quotas are currently enforced. When implementing rate limiting, define
separate policies and keys for:

| Request class | Expected key/scope | Current status |
|---|---|---|
| General requests | Per route and source IP, with stricter limits on costly operations | Not implemented |
| Authentication | Per source IP and normalized account identifier for `/login` and `/manual/login` | Not implemented |
| Registration/account creation | Per source IP and, where available, account/contact identifier; currently applies to public `POST /user/add` because no dedicated register route exists | Not implemented |
| Authenticated requests | Per authenticated user/principal, optionally combined with source IP and route | Not implemented |

Choose numeric limits based on expected traffic and abuse monitoring; they
must be configurable and return a documented `429 Too Many Requests` response
with a `Retry-After` value where appropriate. A distributed deployment needs
shared atomic counters (for example, a purpose-built Redis limiter); the
existing Redis cache configuration alone does not provide this behavior.

## Verification boundaries

The standalone `MockMvc` tests use mocked services and do not start
PostgreSQL, Redis, or Spring Security's filter chain. They verify selected
controller routes and service-level refresh/role/discount behavior, not a
database-backed end-to-end authentication flow.