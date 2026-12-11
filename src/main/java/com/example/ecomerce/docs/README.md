# E-commerce application documentation
legend = 80%

`DocumentationFilesTest` verifies the README, API reference, and security
guide exist and contain more than 40% of their defined documentation
checklists. It also checks that this declared legend is greater than 40%.

This directory documents the HTTP interface and the security controls that are
present in the application today. The endpoint inventory is checked against
the Spring MVC controller mappings; security status is intentionally reported
as implemented, partial, or not implemented rather than describing planned
controls as if they were active.

## Documentation

- [API reference](endpoints/API.md) — routes, request/response shapes, purpose,
  implementation status, and current security behavior.
- [Security guide](sec/SECURITY.md) — implemented protections, known gaps, and
  recommendations for SQL injection, XSS, brute force, session attacks, and
  rate limiting.
- `src/main/resources/openApi.yaml` — the existing OpenAPI description. It
  currently differs from the Java security configuration and some controller
  response details; use the API reference above for verified runtime behavior.

## Local development

The project targets Java 21 and uses Maven. The default profile is `dev`.
Running the complete application requires the PostgreSQL and Redis services
configured by `src/main/resources/application-dev.yaml`; their local defaults
are for development only. Do not reuse the development database password or
JWT placeholder secret in a deployed environment. Production configuration
expects its connection details, CORS values, and JWT secret from environment
variables.

Run the existing test suite from the repository root:

```powershell
.\mvnw.cmd test
```

The added MVC endpoint tests use JUnit 5, Mockito, and Spring MVC's standalone
`MockMvc` setup. They do not start an application context, connect to a
database, or use Docker/Testcontainers. They cover controller routing and
response behavior, not the Spring Security filter chain.

An optional Postman collection for a few public GET endpoints is available at
[ecommerce.postman_collection.json](endpoints/ecommerce.postman_collection.json).
It targets an already-running local application and is separate from the
database-free MockMvc tests.

## Current implementation snapshot

- Public catalog/category routes and user-management routes are present.
- Form login is configured; `/api/auth/login` issues JWT access/refresh token
  pairs and `/api/auth/refresh` rotates refresh tokens. Product mutations
  require the ADMIN role assigned to `admin@impact.md`.
- A dedicated `/api/auth/register` endpoint, brute-force protection, and
  request/user rate limits are not implemented.
- See the API and security references for endpoint-level details and
  limitations.