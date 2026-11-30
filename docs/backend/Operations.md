# Backend Local Operations

## Local Services

- Java 21 and Maven run the Spring API on port 8080.
- Local MySQL runs on host port 3306 by default. The optional Compose MySQL service is behind the `docker-db` profile and publishes host port 3307 by default.
- Mailpit runs from the repository root Compose file: SMTP `localhost:1025`, UI `http://localhost:8025`.
- WebSocket/STOMP uses the same BE host at `/ws`; native STOMP `CONNECT` carries the short-lived access JWT. Clients subscribe through `/user/queue/conversations/{id}` and send to `/app/conversations/{id}/messages`.
- Cloudinary credentials are required for image-upload operations.
- Stories accept text with an optional image/video in one multipart `POST /api/stories` call; automated expiry cleanup is not configured.
- Google/Facebook OAuth is optional. Activate `dev,oauth` or `prod,oauth` and provide both providers' client credentials plus the redirect URLs described below. Both public provider redirects and the FE callback must use HTTPS under `prod`.
- `/actuator/health` is a low-detail health endpoint; `/actuator/health/readiness` includes database health for container orchestration.

## Start the API

1. Create `minisocial_db` in the selected MySQL instance if it does not exist.
2. Copy `BE/.env.example` to `BE/.env` and set local DB credentials; keep `.env` private.
3. Start Mailpit with `docker compose up -d mailpit` from the repository root.
4. Run `mvn spring-boot:run` from `BE/`.

## Environment Variables

| Variable | Default/requirement | Purpose |
|---|---|---|
| `DB_URL` | Local MySQL URL | JDBC connection |
| `DB_USERNAME`, `DB_PASSWORD` | Local account | Database credentials |
| `JWT_SECRET` | Dev profile has a local fallback; prod required, at least 32 bytes | JWT signing |
| `JWT_ACCESS_TOKEN_EXPIRATION` | 900000 ms | Access JWT TTL |
| `JWT_REFRESH_TOKEN_EXPIRATION` | 604800000 ms | Refresh JWT and cookie max age |
| `FRONTEND_URL` | `http://localhost:5173` locally; required in prod | CORS and cookie-Origin allowlist |
| `CORS_ALLOWED_ORIGINS` | Optional; comma-separated exact origins | Shared CORS and refresh-cookie Origin allowlist; production defaults to `FRONTEND_URL` only |
| `AUTH_REFRESH_COOKIE_NAME` | `MINISOCIAL_REFRESH` | Refresh cookie name |
| `AUTH_REFRESH_COOKIE_PATH` | `/api/auth` | Refresh cookie path |
| `AUTH_REFRESH_COOKIE_SECURE` | false locally, true in prod | Cookie Secure flag |
| `AUTH_REFRESH_COOKIE_SAME_SITE` | `Lax` | Cookie SameSite policy |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Required with `oauth` profile | Google OAuth client credentials |
| `FACEBOOK_CLIENT_ID`, `FACEBOOK_CLIENT_SECRET` | Required with `oauth` profile | Facebook Login client credentials |
| `FACEBOOK_GRAPH_VERSION` | `v27.0` | Versioned Facebook Graph API endpoints |
| `OAUTH_REDIRECT_BASE_URL` | `http://localhost:8080` locally | Public BE origin; provider callbacks append `/login/oauth2/code/{registrationId}` |
| `OAUTH_CALLBACK_URL` | `${FRONTEND_URL}/oauth/callback` | Exact FE callback URL; its origin must be in `CORS_ALLOWED_ORIGINS` |
| `SMTP_HOST`, `SMTP_PORT` | `localhost`, `1025` locally | Email delivery |
| `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_AUTH`, `SMTP_STARTTLS` | Empty/false locally | SMTP authentication/TLS |
| `MAIL_FROM` | `noreply@minisocial.local` | Sender address |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Empty in dev; required by `prod` profile startup and uploads | Cloud image/video storage |

Spring imports optional `BE/.env` when started from `BE/`. Never copy real local values into tracked docs.

For Resend SMTP in the current `prod` profile, set `SMTP_HOST=smtp.resend.com`, `SMTP_PORT=587`, `SMTP_USERNAME=resend`, `SMTP_PASSWORD=<Resend API key>`, `SMTP_AUTH=true`, `SMTP_STARTTLS=true`, and `MAIL_FROM` to a sender on a verified domain. Port 587 uses STARTTLS, which matches the profile. Port 465 uses implicit TLS and requires changing the Spring mail TLS configuration first.

## Database Lifecycle

Flyway applies `src/main/resources/db/migration` at startup; Hibernate validates the resulting schema. V1 creates missing tables but does not transform arbitrary pre-existing table definitions because it uses `CREATE TABLE IF NOT EXISTS`. V2 invalidates old auth links/sessions when changing their storage to hashes. V3–V27 add session history, post visibility/replies, follows, hashtags, stories/views, private-account requests, post edit state, the profile cover URL, admin user-action audit logs, comment-report/review metadata, audit query indexes, Story media types, self-deactivation events, direct messaging, message media attachments, per-user conversation preferences, post mentions/media, message reply references, message reactions, typed post reactions, report assignment, social/message notification preferences, optional post-feeling text, and OAuth identity associations. They have not yet been validated against a disposable MySQL locally. BE Actions runs are reported failing, but the failing logs are not available here; CI is not proven green. Back up local data before first startup or before switching MySQL instances; if an existing schema differs from v1 columns, add an explicit forward migration rather than relying on baseline-on-migrate to reshape it.
