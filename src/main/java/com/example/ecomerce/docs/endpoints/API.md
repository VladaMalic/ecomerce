# API reference

This inventory was checked against the controller mappings and Spring Security
configuration. The default development server uses `http://localhost:8080`.
JSON examples show DTO property names as serialized by the application.

## Status and security stages

| Stage | Purpose | Status | Security features actually present |
|---|---|---|---|
| Public pages and configuration | Render the home/login pages and expose active-profile information | Implemented | Public; no API authorization |
| Authentication | Issue short-lived JWT access tokens and rotating refresh tokens | Implemented | `/api/auth/login`, `/api/auth/refresh`, and `/api/auth/logout`; refresh tokens are stored as SHA-256 hashes and replay is rejected; no login throttling |
| Catalog and categories | Read products and mutate products/categories | Implemented | Product mutations require `ROLE_ADMIN` and the designated `admin@impact.md` account; categories remain publicly mutable |
| User management | Read/create/update/delete user records | In progress | `/user/me` and `/api/auth/me` require authentication; user-management mutations have no authorization rule |
| API registration | Create an account through a dedicated auth API | Not implemented | No `/api/auth/register` endpoint exists |
| Per-request/user rate limiting | Limit requests by route, IP, account, or authenticated user | Not implemented | No limiter is configured |

`Implemented` means the route exists; it does not mean that access controls
described as absent below are in place. In particular, `openApi.yaml` currently
declares Basic authentication for operations that the application does not
protect with HTTP Basic. Spring Security's current rules are the source for the
security column below.

## Endpoint inventory

| Method and path | Purpose | Status | Authentication and security behavior |
|---|---|---|---|
| `GET /` | Render the home page (`gretting.html`) | Implemented | Public |
| `GET /authentication` | Render the authentication page | Implemented | Public; its form currently posts to `/authentication`, while the configured Spring Security processing URL is `/login` |
| `POST /login` | Process Spring Security form credentials (`username`, `password`) | Implemented | Form login/session; CSRF protection is enabled by default; no brute-force/rate limit |
| `POST /manual/login` | Accept JSON login credentials and redirect to `/` | Implemented | Legacy controller route; prefer the token-based `/api/auth/login` endpoint |
| `POST /api/auth/login` | Verify credentials and issue access/refresh tokens | Implemented | Public; invalid credentials return 401 |
| `POST /api/auth/refresh` | Rotate a refresh token and issue a new token pair | Implemented | Public; every token is one-use, and reuse of a rotated token returns 401 |
| `POST /api/auth/logout` | Revoke the supplied refresh token | Implemented | Public; returns 204 |
| `GET /api/config/info` | Return the active Spring profile | Implemented | Public; response is `{"activeProfile":"..."}` |
| `GET /category` | List categories | Implemented | Public; response is an array of `{id,name}` |
| `GET /category/{id}` | Return one category | Implemented | Public; 404 when absent |
| `POST /category` | Create a category | Implemented | No authentication/role check; CSRF filter applies to unsafe requests; 201 on success, 400 for blank name, 409 for duplicate |
| `PUT /category/{id}` | Update a category | Implemented | No authentication/role check; CSRF filter applies; 404 when absent, 409 for duplicate |
| `DELETE /category/{id}` | Delete a category | Implemented | No authentication/role check; CSRF filter applies; 204 on success, 404 when absent |
| `GET /products/all` | List products with current pricing/discount data | Implemented | Public; array of catalog product objects |
| `GET /api/products` | List products with current pricing/discount data; optionally search by name and/or filter by category | Implemented | Public; array of catalog product objects |
| `POST /api/products` | Create a product, including an optional manual discount percentage | Implemented | Requires a valid JWT and the `ADMIN` role for `admin@impact.md`; 401 if unauthenticated, 403 if not authorized |
| `PUT /api/products/{id}` | Update a product and its manual discount | Implemented | Requires a valid JWT and the `ADMIN` role for `admin@impact.md`; 401 if unauthenticated, 403 if not authorized |
| `DELETE /api/products/{id}` | Delete a product | Implemented | Requires a valid JWT and the `ADMIN` role for `admin@impact.md`; 401 if unauthenticated, 403 if not authorized |
| `GET /products/{id}` | Return one product with catalog pricing | Implemented | Public; 404 when absent |
| `POST /products/add` | Create a product | Implemented | Requires `ADMIN`; legacy route |
| `PUT /products/{id}` | Update a product | Implemented | Requires `ADMIN`; legacy route |
| `DELETE /products/delete/{id}` | Delete a product | Implemented | Requires `ADMIN`; legacy route |
| `GET /user/{id}` | Return a user record | Implemented | Public; password is excluded from JSON |
| `POST /user/add` | Create a user record | Implemented | No authentication/role check; CSRF filter applies; 200 on success. This is not a dedicated registration/authentication API |
| `DELETE /user/delete/{id}` | Delete a user record | Implemented | No authentication/role check; CSRF filter applies; 200 on success, 404 when absent |
| `POST /user/update/{id}/{email}` | Update a user's email | Implemented | No authentication/role check; email is a path parameter; CSRF filter applies; 200 on success, 404 when absent |
| `GET /user/me` | Redirect an authenticated user to `/` | Implemented | Authentication required; redirects to `/` on success |
| `GET /api/auth/me` | Return the authenticated user's `{id,username,email,role}` | Implemented | Authentication required; 404 if the principal cannot be matched to a user |

The JSON API ignores CSRF checks because its mutation requests use bearer
tokens; form-login/browser routes keep Spring Security's CSRF protection.
Protected product mutations return a JSON 401 when no valid authentication is
present and a distinct JSON 403 when the account lacks the required role.
Refresh token values are never stored in the database; only their SHA-256
hashes are persisted in `refresh_tokens`. The manual product discount is
optional, must be between 0 and 100 percent, and overrides category discounts.

## Request and response shapes

| Operation | JSON request |
|---|---|
| `POST /manual/login` | `{"username":"...","password":"..."}` |
| `POST /api/auth/login` | `{"username":"...","password":"..."}` |
| `POST /api/auth/refresh`, `POST /api/auth/logout` | `{"refreshToken":"..."}` |
| `POST /category`, `PUT /category/{id}` | `{"name":"..."}` |
| `POST /api/products`, `PUT /api/products/{id}` | `{"name":"...","description":"...","price":12.5,"stock":3,"category_id":1,"manualDiscountPercentage":10}` |
| `POST /user/add` | `{"username":"...","email":"...","password":"..."}` |

`GET /products/all`, `GET /api/products`, and `GET /products/{id}` return catalog objects with
`id`, `name`, `description`, `price`, `originalPrice`, `discountPercentage`,
`stock`, `category_id`, `manualDiscountPercentage`, and `date`. A non-zero
manual discount determines `price` before the category discount is considered.
`GET /api/products?search=camera&category_id=2` applies PostgreSQL trigram
similarity search to product names and can combine it with the category filter.
The `pg_trgm` extension and `idx_products_name_trgm` index must be installed
using `src/main/resources/db/indexes/products-name-trgm.sql`.

Most service errors are raised as `ResponseStatusException` (for example 404
for missing records). There is no application-wide JSON error format or
controller advice, so clients should rely on HTTP status codes rather than a
stable error-body schema. User DTO input has no declared bean-validation
constraints.

## Test assets

- `ApiEndpointsMvcTest` exercises representative routes with standalone
  `MockMvc` and Mockito mocks; it does not access PostgreSQL or Redis.
- [Postman collection](ecommerce.postman_collection.json) checks three public
  GET endpoints against an already-running server.