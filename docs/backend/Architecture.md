# Backend Architecture

## Runtime Stack

- Java 21, Spring Boot 3, Spring MVC, Spring Security, Spring Data JPA, Spring WebSocket/STOMP, Hibernate, MySQL 8, and Flyway.
- JWT access tokens authenticate protected requests and include a device-session ID checked against active refresh-session rows. Refresh tokens are rotated, retained as SHA-256 hashes, and reuse of a revoked token revokes its device session.
- Spring Mail sends verification and password-reset messages asynchronously. Mailpit is the local SMTP target.
- Cloudinary stores uploaded images; the API returns the resulting secure URL.
- Stories store text or an uploaded image URL, expire after 24 hours, and record viewer IDs with a unique story/viewer constraint. Expiry is enforced at read time; physical media cleanup is not wired yet.
- One-to-one conversations and text messages are persisted in MySQL. REST handles history and fallback sends; STOMP sends live messages after the message transaction commits. The simple broker is process-local and is not a multi-instance production transport.

## Source Boundaries

`controller -> service -> repository -> entity` is the main request path. Controllers bind and validate DTOs, services own business rules and transactions, repositories own database access, and response DTOs prevent entity serialization. `SecurityUtils` resolves the current authenticated user for service-layer checks.

| Layer | Package | Notes |
|---|---|---|
| HTTP controllers | `com.minisocial.controller` | Route mapping and envelope/status handling |
| Request/response DTOs | `com.minisocial.dto` | `@Valid` input and response projection |
| Services | `com.minisocial.service` | `@Transactional` feature operations |
| Repositories/entities | `com.minisocial.repository`, `com.minisocial.entity` | JPA persistence |
| Security/configuration | `com.minisocial.security`, `com.minisocial.config` | Stateless bearer auth, CORS, refresh cookie, STOMP access-token/session and destination authorization, paging |

## Data Flow

```mermaid
flowchart LR
  FE[React FE or API client] -->|JSON, multipart, Bearer access token| C[Spring MVC controller]
  C --> S[Service and validation]
  S --> R[Spring Data repository]
  R --> DB[(MySQL)]
  F --> DB
  S -->|response DTO| C
  C -->|ApiResponse or 204| FE
  C -->|login/refresh Set-Cookie| FE
  FE -->|STOMP CONNECT access JWT| WS[WebSocket and STOMP]
  WS --> S
  S -->|after-commit conversation event| WS
  WS -->|active-session user queue| FE
  S -->|async email| SMTP[Mailpit or SMTP provider]
  S -->|image upload| CDN[Cloudinary]
  DB -. schema .-> F[Flyway migrations]
```

## Persistence Ownership

Flyway migrations own the schema. Hibernate uses `ddl-auto: validate`; do not use Hibernate auto-update to evolve the database. `open-in-view` is disabled, so services should map lazy-loaded data to DTOs inside their transaction boundary.

## Main Boundary Decisions

- Access JWT remains a bearer token returned in the auth response for in-memory FE use and is tied to a server-side refresh session.
- Refresh JWT is never part of `AuthResponse`; the controller writes it to an HttpOnly cookie.
- A database lookup in `JwtAuthenticationFilter` rejects access JWTs after session revocation or account deactivation.
- `/ws` permits the HTTP upgrade handshake only from configured origins; STOMP `CONNECT` validates the same session-bound access JWT contract. The broker principal is keyed by refresh-session ID, each conversation subscription/send rechecks session, participant, and block state, and after-commit events target only currently active recipient sessions. The refresh token remains in the HttpOnly cookie and is not used by WebSocket.
- Direct messages are stored before an after-commit event is routed to active session-specific `/user/queue/conversations/{id}` destinations. The built-in simple broker is single-instance; deploy a shared broker before horizontal scaling.
- Friendship requests remain separate from follows. Private follows use `PENDING`/`ACCEPTED` in the follow table; V8 migrates existing follows as accepted to preserve current access. V9 adds post edit state without changing existing post access.
- Admin user moderation uses the existing `users.is_active` flag, revokes active sessions on suspension, sends in-app warnings, and records those actions in the V11 audit table.
- Story visibility reuses the post `PUBLIC`/`FRIENDS`/`PRIVATE` enum; story queries also enforce the author's private-profile accepted-follow gate and exclude either direction of a block.
- Existing API routes use `/api`; the API workbook uses `/api/v1`.
