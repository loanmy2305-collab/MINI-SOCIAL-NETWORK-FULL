# Backend Security and Non-Functional Notes

## Authentication

- Passwords use BCrypt with cost 12.
- Access JWTs last 15 minutes, include a device-session ID, and are sent as `Authorization: Bearer ...`. The filter checks the associated server-side session, so password changes, session revocation, and account deactivation deny subsequent requests immediately.
- Refresh JWTs last 7 days, rotate on refresh, and are stored in MySQL as SHA-256 hashes. Multiple devices can keep independent sessions; replay of a rotated token revokes that session family.
- Login/refresh set `MINISOCIAL_REFRESH` as an HttpOnly cookie scoped to `/api/auth`; the JSON DTO has no refresh-token field.
- Logout revokes the cookie's refresh session. Password reset/change revoke server-side refresh sessions, delete outstanding password-reset links, and clear the browser cookie. Password recovery requests and email-verification issuance serialize on the user row before locking token rows.
- Cookie settings: local `Secure=false`; prod default `Secure=true`; `SameSite=Lax`; `SameSite=None` requires `Secure=true`.
- Login/refresh/logout validate `Origin` when present. Requests without Origin remain supported for non-browser clients such as Postman.
- Optional Google/Facebook sign-in uses Spring Security's authorization-code flow and state validation. The temporary HTTP session stores only the OAuth handshake; the authenticated security context is not persisted, the temporary session is invalidated after callback, and provider access tokens are discarded.
- Provider subjects are the durable identity keys. Google requires `email_verified=true` before creating or linking a new identity to an account; an already linked subject remains usable if Google later omits email. Meta's Graph User email field has no explicit verified-email claim, so a new Facebook account is created unverified and receives no session until the app's email code is verified; Facebook email cannot auto-link an existing account. Later sign-ins resolve by provider subject. Successful callbacks set the same HttpOnly refresh cookie as password login and redirect to a fixed allowlisted FE callback without tokens in the URL.
- Login, registration, OTP, password recovery, reset, and refresh endpoints have bounded per-process IP rate limits. Buckets reset on restart and are not shared across BE instances.

## Authorization and CORS

- Protected application APIs use stateless bearer access tokens. OAuth's temporary handshake session does not persist authentication and is invalidated after the callback.
- The `/ws` HTTP upgrade is restricted to the same exact configured origins as credentialed CORS. STOMP `CONNECT` requires a session-bound access JWT in its `Authorization` native header and verifies that its refresh-session row remains active. Conversation subscriptions (message, typing, and read queues) and message/typing sends recheck current session, participant membership, active/verified users, and no block in either direction. Read receipts are emitted after the read-watermark transaction commits and only routed to the other participant's active sessions. Refresh credentials never enter WebSocket frames.
- WebSocket destinations are allowlisted to `/user/queue/conversations/{id}` for subscriptions and `/app/conversations/{id}/messages` for sends. Broker identities use refresh-session IDs and server events target only active recipient sessions, so logout/session revoke stops subsequent delivery. The in-memory simple broker is single-instance; scale-out requires a shared broker and equivalent authorization review.
- `/api/admin/**` requires role `ADMIN`; admin role is currently an enum value, not a dynamic permission model.
- Admin user actions are transactionally audit logged. Admins cannot suspend, activate, or warn themselves or another admin account; suspension revokes all active refresh sessions.
- Self-deactivation requires password re-entry, revokes all active sessions, records a retained account event, and hides the account's authored content. The last active administrator cannot self-deactivate; admin reactivation is required to restore access.
- Credentialed CORS and refresh-cookie Origin validation use one exact `CORS_ALLOWED_ORIGINS` allowlist. The dev profile defaults to local Vite origins; production defaults to `FRONTEND_URL` only. Wildcard origins are rejected while credentials are enabled.
- Story feed and view creation re-check visibility, accepted friendship, active/verified author state, and block relationships; only the story owner can list viewer identities.
- Private profiles expose basic identity until the viewer has an accepted follow. Feed, profile posts, bookmarks, hashtag search, stories, and follower/following lists enforce that check with post/story visibility and block rules.
- CSRF is disabled in the API security chain. Cookie authentication is limited to the refresh-token lifecycle; login/refresh/logout use `Origin` checks, OAuth uses state validation, and protected mutations require an explicit Bearer header. Add dedicated CSRF protection before using cookies as credentials on other mutations.

## Known Hardening Work

- Production still needs a shared gateway/distributed rate limiter to protect multiple instances and requests spread across source IPs.
- Authentication emails are dispatched after transaction commit, but there is no durable outbox/retry record if SMTP fails.
- Upload validation checks file signatures for JPEG/PNG/GIF/WebP and enforces 10 MB; a full image decoder/content-scan pipeline is not present.
- FE now keeps access-token state in memory and sends credentialed requests for HttpOnly refresh-cookie renewal. Manually verify browser reload, refresh, and logout against the deployed same-site/CORS setup.
- Keep secrets out of source and `VITE_*`; set production JWT, DB, SMTP, and Cloudinary credentials through deployment secrets.
