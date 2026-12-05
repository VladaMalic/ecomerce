# API reference

This inventory was checked against the controller mappings and Spring Security
configuration. The default development server uses `http://localhost:8080`.
JSON examples show DTO property names as serialized by the application.

## Status and security stages

| Stage | Purpose | Status | Security features actually present |
|---|---|---|---|
| Public pages and configuration | Render the home/login pages and expose active-profile information | Implemented | Public; no API authorization |
| Authentication | Establish a form-login session and expose the current principal | In progress | Spring Security form login; CSRF remains enabled by default; no login throttling |
| Catalog and categories | Read and mutate products/categories | Implemented | No authentication/role check on these routes; CSRF filter remains enabled for unsafe browser requests |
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
| `POST /manual/login` | Accept JSON login credentials and redirect to `/` | Implemented | Public controller route; custom login flow has no throttling |
| `GET /api/config/info` | Return the active Spring profile | Implemented | Public; response is `{"activeProfile":"..."}` |
| `GET /category` | List categories | Implemented | Public; response is an array of `{id,name}` |
| `GET /category/{id}` | Return one category | Implemented | Public; 404 when absent |
| `POST /category` | Create a category | Implemented | No authentication/role check; CSRF filter applies to unsafe requests; 201 on success, 400 for blank name, 409 for duplicate |
| `PUT /category/{id}` | Update a category | Implemented | No authentication/role check; CSRF filter applies; 404 when absent, 409 for duplicate |
| `DELETE /category/{id}` | Delete a category | Implemented | No authentication/role check; CSRF filter applies; 204 on success, 404 when absent |
| `GET /products/all` | List products with current pricing/discount data | Implemented | Public; array of catalog product objects |
| `GET /products/{id}` | Return one product with catalog pricing | Implemented | Public; 404 when absent |
| `POST /products/add` | Create a product | Implemented | No authentication/role check; CSRF filter applies; 200 on success |
| `PUT /products/{id}` | Update a product | Implemented | No authentication/role check; CSRF filter applies; 200 on success, 404 when absent |
| `DELETE /products/delete/{id}` | Delete a product | Implemented | No authentication/role check; CSRF filter applies; 200 on success, 404 when absent |
| `GET /user/{id}` | Return a user record | Implemented | Public; password is excluded from JSON |
| `POST /user/add` | Create a user record | Implemented | No authentication/role check; CSRF filter applies; 200 on success. This is not a dedicated registration/authentication API |
| `DELETE /user/delete/{id}` | Delete a user record | Implemented | No authentication/role check; CSRF filter applies; 200 on success, 404 when absent |
| `POST /user/update/{id}/{email}` | Update a user's email | Implemented | No authentication/role check; email is a path parameter; CSRF filter applies; 200 on success, 404 when absent |
| `GET /user/me` | Redirect an authenticated user to `/` | Implemented | Authentication required; redirects to `/` on success |
| `GET /api/auth/me` | Return the authenticated user's `{id,username,email,role}` | Implemented | Authentication required; 404 if the principal cannot be matched to a user |

Unsafe methods are subject to Spring Security's default CSRF filter. An
unauthenticated mutation may therefore be rejected with 403 when a valid CSRF
token is not supplied even though the route has no authentication/role rule.
The standalone MVC tests in `src/test` do not install the security filter
chain, so they verify controller routing/response behavior and do not assert
CSRF or authentication outcomes.

## Request and response shapes

| Operation | JSON request |
|---|---|
| `POST /manual/login` | `{"username":"...","password":"..."}` |
| `POST /category`, `PUT /category/{id}` | `{"name":"..."}` |
| `POST /products/add`, `PUT /products/{id}` | `{"name":"...","description":"...","price":12.5,"stock":3,"category_id":1}` |
| `POST /user/add` | `{"username":"...","email":"...","password":"..."}` |

`GET /products/all` and `GET /products/{id}` return catalog objects with
`id`, `name`, `description`, `price`, `originalPrice`, `discountPercentage`,
`stock`, `category_id`, and `date`. The displayed `price` can include a
category discount.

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