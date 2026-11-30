# MiniSocial Backend

Spring Boot 3 / Java 21 REST API with MySQL, JPA, Flyway, Spring Security, JWT, email verification, and Cloudinary image/video uploads.

The backend knowledge base and the comparison against the broader design workbooks are maintained in [`../docs/backend/README.md`](../docs/backend/README.md). The runtime v1 scope does not yet implement every API or table in those workbooks.

## Local setup

Use the MySQL service already running on the machine. From the repository root, start only Mailpit:

```powershell
docker compose up -d mailpit
```

Then run the API:

```powershell
cd BE
mvn spring-boot:run
```

The default `dev` profile connects to `localhost:3306/minisocial_db`. Copy `BE/.env.example` to the ignored `BE/.env` file and fill in local credentials; Spring imports it when the app starts from the BE directory. Ensure the database exists; Flyway creates the tables on first start. Spring listens on port `8080`; Vite on `localhost:5173` is allowed by CORS. Open [Mailpit](http://localhost:8025) to view verification and password reset messages.

To create the database if it does not exist, connect to your local MySQL as an administrator and run:

```sql
CREATE DATABASE IF NOT EXISTS minisocial_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

An optional MySQL container is available with the `docker-db` profile and publishes on host port 3307 by default. Do not start it if that port is already in use; set `MYSQL_HOST_PORT` to another free port and point `DB_URL` at that port if you choose the container instead of local MySQL.

To run the API and its Compose MySQL/Mailpit together for a local demo, use `docker compose --profile docker-db up -d mysql mailpit backend`. The API publishes on host port 8080; set `BACKEND_HOST_PORT` if that port is occupied. This Compose profile runs the `dev` Spring profile and is not a production deployment setup.

Flyway uses baseline-on-migrate. V1 creates missing tables but does not reshape pre-existing tables created outside Flyway; an existing schema must already match the v1 column contract or needs an explicit migration. V2 clears refresh sessions and outstanding verification/reset links before changing their storage format; V3 adds multi-device rotation history, V4 adds post visibility/replies, V5 adds follows, V6 adds hashtags, V7 adds stories/views, V8 adds private accounts/follow requests, V9 adds the post edit marker, V10 adds profile cover URLs, V11 adds admin user-action audit logs, V12 adds comment reports and report-review metadata, V13 indexes audit-log search, V14 adds Story media type, V15 records self-service account deactivation events, V16 adds one-to-one conversations/text messages, V17 adds message image/video metadata, V18 adds per-user conversation preferences, V19 adds post mention associations, V20 adds ordered post image/video media with a legacy image backfill, V21 adds message reply links, V22 adds typed message reactions, V23 adds typed post reactions while backfilling existing likes as `LIKE`, V24 adds pending-report assignment to admins, V25 adds per-user social/message notification preferences, V26 adds optional post-feeling text, and V27 adds Google/Facebook provider identities. Typing indicators are ephemeral STOMP events and need no database migration. Back up the database before first startup and do not assume baseline-on-migrate converts an arbitrary legacy schema. V3–V27 have not yet passed disposable-MySQL validation; the repository owner reports BE CI runs are failing, but the failing run logs have not been reviewed in this workspace.

For local development the database credentials and JWT key have development defaults. Set `JWT_SECRET` to a random value of at least 32 bytes before deploying. The `prod` profile requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, SMTP settings, `MAIL_FROM`, and Cloudinary's `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET` (the current production configuration requires these at startup). Full variable descriptions are in [Backend Operations](../docs/backend/Operations.md).

## API conventions

Successful JSON responses use `{ "success": true, "message": "...", "data": ... }`. List endpoints wrap a Spring `Page` in `data`; the page content is `data.content`, and pagination metadata is under `data.totalElements`, `data.totalPages`, and `data.number`. Page numbering starts at zero and `size` is capped at 50.

Send access tokens as `Authorization: Bearer <accessToken>` and keep them in client memory. Access tokens last 15 minutes and are bound to a server-side session. Refresh tokens last 7 days, rotate at refresh, and are stored as hashes. Login and refresh set the refresh token in an `HttpOnly` cookie; JSON contains only the access token, token type, and user. `POST /api/auth/refresh` reads the cookie and takes no JSON body. Reuse of a rotated refresh token revokes that device session. The API supports multiple active devices; session list/revoke routes are under `/api/auth/sessions`. Logout revokes the cookie's session and clears it. Password reset/change and logout-all revoke all active sessions. Registration optionally accepts `username` and `phone`, returns the normalized username, and does not issue a session before email verification. Avatar upload stays on the authenticated profile route after verification. Email verification accepts `POST /api/auth/verify-email` with `{ "email": "...", "code": "123456" }`.

The cookie name defaults to `MINISOCIAL_REFRESH`, its path is `/api/auth`, and `SameSite=Lax` is the default. Local development uses `Secure=false`; the `prod` profile defaults to `Secure=true`. Configure `AUTH_REFRESH_COOKIE_SAME_SITE=None` only for cross-site FE/BE deployments and keep `AUTH_REFRESH_COOKIE_SECURE=true`. CORS and cookie-auth Origin checks share the exact `CORS_ALLOWED_ORIGINS` allowlist; the dev profile defaults to Vite origins on ports 5173 and 3000, while production defaults to `FRONTEND_URL` only. The browser client sends credentialed requests (`withCredentials: true`), keeps the short-lived access token in memory, and uses the `HttpOnly` refresh cookie for session renewal. The refresh token is never exposed to JavaScript or stored in Web Storage. Protected API calls use the Bearer access token; refresh/logout rely on the cookie and Origin checks.

Auth endpoints have a bounded per-process IP rate limiter. It protects local/single-instance deployments only; production deployments with multiple BE instances still need a shared gateway or distributed limiter.

`POST /api/users/me/deactivate` requires the current password, disables the account, revokes all sessions, records the event, and clears the refresh cookie. The existing user/content rows are retained and authored content is hidden from user-facing reads. An admin can reactivate the account; permanent erasure is not implemented.

For Postman, send `POST /api/auth/login` first and retain the response cookie jar. Call `POST /api/auth/refresh` and `POST /api/auth/logout` without a refresh-token body; Postman should send the stored cookie automatically. A successful password reset/change also clears the cookie.

## Implemented endpoints

| Area | Routes |
|---|---|
| Auth | `POST /api/auth/register`, `/login`, `/refresh`, `/logout`, `/verify-email`, `/verify-email/resend`, `/forgot-password`, `/reset-password`; `GET /api/auth/sessions`; `DELETE /api/auth/sessions` and `/{sessionId}`; optional OAuth starts at `GET /oauth2/authorization/google` or `/facebook` |
| User | `GET /api/users/me`, `PUT /api/users/me`, `PUT /api/users/me/password`, `POST /api/users/me/deactivate`, `POST /api/users/me/avatar`, `/cover`, `GET /api/users/search?q=...`, `GET /api/users/{id}` |
| Block | `POST /api/users/block/{id}`, `DELETE /api/users/block/{id}`, `GET /api/users/block` |
| Posts | `GET /api/posts/feed`, `/saved`, `/hashtags/{hashtag}`, `/{postId}/likes`; `POST /api/posts`; `PUT/DELETE /api/posts/{id}`; `POST/PUT/DELETE /api/posts/{id}/like`; `PUT/DELETE /api/posts/{id}/reaction`; `POST /save`, `/share`, `/report` |
| Comments | `GET/POST /api/posts/{postId}/comments`, `GET /{commentId}/replies`, `PUT/DELETE /api/posts/{postId}/comments/{commentId}`, `POST /{commentId}/report` |
| Friends | `POST /api/friends/request/{targetId}`, `PUT /api/friends/request/{id}/accept`, `DELETE /api/friends/request/{id}`, `DELETE /api/friends/{friendId}`, `GET /api/friends`, `/requests/received`, `/requests/sent`, `/suggestions` |
| Follows | `POST/DELETE /api/users/{userId}/follow`, `GET /api/users/{userId}/followers`, `/following` |
| Stories | `POST /api/stories` (JSON URL or multipart `file` upload), `GET /api/stories`, `POST /api/stories/{id}/view`, `GET /api/stories/{id}/views`, `DELETE /api/stories/{id}`; image/video signatures are validated and media is uploaded during multipart create |
| Direct messages | `GET /api/conversations`, `PUT /api/conversations/direct/{otherUserId}`, `GET/POST /api/conversations/{id}/messages`, `POST /api/conversations/{id}/messages/media`, `PUT/DELETE /api/conversations/{id}/messages/{messageId}/reaction`, `PUT /api/conversations/{id}/read`, `DELETE /api/conversations/{id}` to hide, `PUT /api/conversations/{id}/nickname`; STOMP `/ws`, subscribe `/user/queue/conversations/{id}`, `/typing`, and `/read`, send `/app/conversations/{id}/messages` and `/typing` |
| Notifications | `GET /api/notifications`, `/unread-count`, `/preferences`; `PUT /api/notifications/preferences`, `/{id}/read`, `/read-all`, `DELETE /api/notifications/{id}` and `DELETE /api/notifications` |
| Admin reports | `GET /api/admin/reports?status=PENDING&assigneeId=42` or `?unassigned=true`, `PUT /api/admin/reports/{id}/assignment` (null assignee returns it to the queue), `/resolve`, `/dismiss`, `DELETE /api/admin/reports/{id}`, `DELETE /api/admin/reports/posts/{postId}`, `/comments/{commentId}` |
| Admin | `GET /api/admin/dashboard?from=...&to=...&granularity=DAY or MONTH`, `GET /api/admin/users?q=...&role=USER&active=true`, `POST /api/admin/users/{id}/suspend`, `/activate`, `/warnings`, `GET /api/admin/audit-logs?actorId=...&targetUserId=...&action=...&from=...&to=...` |
| Upload | `POST /api/files/upload` for images (10 MB), `POST /api/files/upload/video` for Story videos (25 MB; MP4/MOV/WebM signature validation), multipart field `file` |

## Scope and known integration work

The backend implements the current FE integration scope and the feature set represented by `implementation_plan.md`. The FE now uses the REST API for auth, profiles, feed/posts/comments, stories, friends/search/blocks, direct messages, notifications, and admin reports. Demo account mode is opt-in and disabled by default; a small hidden-suggestions preference remains browser-local. The API owns persistent application data.

The two spreadsheets in `../docs` describe a wider model and API surface than the current BE (including richer media assets, group messaging, moderation logs, notification delivery/devices, and extended private-account workflows). Google/Facebook OAuth is implemented behind an optional Spring profile; Facebook accounts require app-side email verification and cannot auto-link an existing local account. Basic social/message in-app notification preferences are implemented; durable external delivery remains open. Friendship requests remain separate from follows; following a public profile is immediate, while a private profile requires the owner to accept the follow request. Direct messages support one-to-one text/image/video; the STOMP simple broker is single-instance. Remaining workbook features need reconciliation before further schema expansion.

The v1 backend includes soft deletion for posts/comments/stories, `PUBLIC`/`FRIENDS`/`PRIVATE` visibility, Unicode-aware hashtags, text/image/video stories expiring after 24 hours, idempotent story views, root-level comment replies, post/comment reports with admin review metadata, paginated list endpoints, after-commit asynchronous email, BCrypt password hashing, hashed one-time/refresh tokens, refresh-token reuse detection, active session management, and role checks for admin routes. Automated cleanup of expired story metadata and CDN media is not implemented. Local auth throttling is per process and IP; add a shared limiter or gateway policy before public exposure. Email delivery has no durable outbox, so an SMTP failure after DB commit requires resend/retry. There is no seeded administrator account. After registering and verifying an account, grant the role through a controlled database operation before using the admin report endpoints.
