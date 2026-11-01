# Security, Authentication, and Role-Based Authorization Policy
## Pomegranate Crop Disease Detection and Intelligent Advisory System (Phase 7)

---

### 1. Role-Based Access Control (RBAC) Matrix

The system defines three core roles:
- **`ROLE_FARMER`**: Field cultivators and orchard owners submitting pomegranate samples.
- **`ROLE_EXPERT`**: Certified agronomists, KVK scientists, and ICAR-NRCP extension specialists.
- **`ROLE_ADMIN`**: System administrators overseeing operational health and user records.

| API Endpoint | Method | `ROLE_FARMER` | `ROLE_EXPERT` | `ROLE_ADMIN` | Unauthenticated |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `/api/v1/auth/register` | `POST` | Allowed | Allowed | Allowed | Allowed |
| `/api/v1/auth/login` | `POST` | Allowed | Allowed | Allowed | Allowed |
| `/api/v1/auth/me` | `GET` | Allowed | Allowed | Allowed | Denied (401) |
| `/api/v1/health` | `GET` | Allowed | Allowed | Allowed | Allowed |
| `/api/v1/capabilities` | `GET` | Allowed | Allowed | Allowed | Allowed |
| `/api/v1/advisory/**` | `GET` | Allowed | Allowed | Allowed | Allowed |
| `/api/v1/scans` | `POST` | Allowed (Own) | Allowed (Own) | Allowed (Own) | Denied (401) |
| `/api/v1/scans` | `GET` | Own Only | Own Only | All / Own | Denied (401) |
| `/api/v1/scans/{id}` | `GET` | Own Only | Allowed | Allowed | Denied (401) |
| `/api/v1/scans/{id}` | `DELETE` | Own Only | Denied (401/403) | Allowed | Denied (401) |
| `/api/v1/reviews` | `GET` | Denied (403) | Allowed | Allowed | Denied (401) |
| `/api/v1/reviews/{id}` | `GET` | Denied (403) | Allowed | Allowed | Denied (401) |
| `/api/v1/reviews/{id}` | `PATCH` | Denied (403) | Allowed | Allowed | Denied (401) |

---

### 2. Password Security & Cryptographic Hashing

- **Algorithm:** BCrypt with 12 computational rounds (`BCryptPasswordEncoder(12)`).
- **Enforcement:** Plaintext passwords are never persisted to disk, logged in traces, or returned in API responses.
- **Initial Test Accounts:**
  - `farmer_ramesh`: Password `Pomegranate@2026` (Role: `ROLE_FARMER`)
  - `expert_sharma`: Password `Pomegranate@2026` (Role: `ROLE_EXPERT`)
  - `admin_system`: Password `Pomegranate@2026` (Role: `ROLE_ADMIN`)

---

### 3. JWT Token Authentication

- **Library:** JJWT 0.12.6 with HMAC-SHA256 (`Keys.hmacShaKeyFor`).
- **Signature Secret:** Configured via `JWT_SECRET` environment variable (minimum 256 bits).
- **Lifespan:** Configured via `JWT_EXPIRATION_HOURS` (default: 24 hours).
- **Token Format:** Standard HTTP Authorization Header:
  ```http
  Authorization: Bearer <signed-jwt-token>
  ```
- **Filter Order:** `JwtAuthenticationFilter` executes before Spring Security's `UsernamePasswordAuthenticationFilter`.

---

### 4. Ownership Isolation & Tenant Security

- A farmer can only query or delete scans created by their own user account (`scan.getUser().getId() == principal.getId()`).
- Attempting to access or delete another user's scan throws `UnauthorizedException` which translates to HTTP 401/403.
- Only users with `ROLE_ADMIN` can bypass ownership checks for audit and maintenance purposes.

---

### 5. Sanitization & Safe Error Handling

- All exceptions are captured by `GlobalExceptionHandler`.
- Internal stack traces, raw SQL queries, local filesystem paths, and database credentials are fully sanitized before responses are sent to clients.
- Every error response includes a correlation request identifier (`requestId`) matching the `X-Request-ID` HTTP header for distributed tracing.
