# Backend Testing Strategy

## Verification Status

- Unit coverage now exercises refresh-token replay/rotation, follow request/accept and public-profile transitions, private-profile content gating, profile cover upload, Unicode hashtag normalization, story view/privacy behavior, post edit markers, exact credentialed CORS/Origin allowlisting, and admin suspension/reactivation/warning/audit behavior.
- Auth coverage exercises login email normalization and refresh-token hashing, cookie flags/path/TTL and clearing, refresh-cookie-only delivery, refresh replay/rotation, logout/session revocation/logout-all, trusted-Origin rejection, per-process rate limits, immediate access-token rejection after session revocation, password-reset single-use/session invalidation and account-before-token lock order, password-change reset-link/session invalidation, and BCrypt's 72-byte UTF-8 boundary.
- Report-service tests cover comment-target response mapping, active-admin assignment/reassignment, invalid-assignee rejection, idempotent assignment, audit events, resolve/dismiss metadata, closed-report conflicts, and soft removal of a violating comment.
- Notification-service tests cover default-on preferences, suppression of disabled social events, independent message behavior, authenticated preference updates, and mandatory admin warnings.
- Post-service tests cover trimming feeling text on creation and including a feeling change in the edited marker.
- Audit-filter tests cover action normalization, inclusive date bounds, and invalid reversed ranges.
- Story tests cover video media-type persistence and rejecting a media type without a media URL; upload tests reject spoofed MIME with an unsupported video signature before contacting Cloudinary.
- Account tests cover password-confirmed deactivation, session revocation/event history, invalid-password rejection, and protecting the last active admin.
- Direct-message service/publisher tests cover canonical/idempotent conversation creation, participants, blocked-user rejection, membership/session-revocation gating, trimmed message persistence, unread notifications, after-commit message/read event publication, routing only to active recipient sessions, same-conversation reply checks, per-user typed reactions, recipient read watermarks, and typing state/routing.
- Friend suggestion unit coverage verifies projected mutual-friend counts, pagination, stable DB ranking, and no per-candidate mutual-count query; the opt-in MySQL integration test executes the native suggestion query.
- Messaging service/publisher tests cover image metadata persistence and active-session-only delivery; file tests reject unsupported video signatures before Cloudinary is called.
- Messaging tests cover private conversation hide/nickname and clearing hidden state when a new message is sent.
- Post mention tests cover username normalization/deduplication, ignoring unresolved handles, association replacement, and avoiding duplicate notifications on edits.
- Post-media tests cover ordered image/video dispatch and rejecting multiple videos before uploading; upload tests classify image media by file signature rather than client MIME.
- OAuth unit tests cover Google/Facebook client registration, callback allowlisting, provider-subject identity resolution, verified Google email linking, Facebook app-side email verification, rejection of unverified Facebook email auto-linking, cookie-only session delivery, and token-free redirects.
- `DatabaseMigrationsIntegrationTest` expects Flyway V27, checks the OAuth identity table and provider/user unique indexes plus post feeling, notification preference, report assignment, conversation, mention, media, and reaction schema, and executes report-assignment, visibility, unread-count, active-session, latest-message, read-watermark, mention-resolution, post-media, reaction aggregate, and friend-suggestion queries. Its fixture-backed tests assert preference persistence and suggestion ranking/exclusion on disposable MySQL.
- `StoryServiceTest` covers multipart image/video routing, server-detected media type, file-versus-URL exclusivity, and mismatch rejection without upload.
- Full `mvn --batch-mode --no-transfer-progress -DforkCount=0 verify` passed on 2026-11-27 after V27/OAuth hardening: 119 tests, 116 passed, 0 failures/errors, and 3 opt-in MySQL integration tests skipped because `RUN_DB_INTEGRATION` was not enabled. The workflow enables DB tests against its disposable MySQL service. On this Windows host, Maven tests require the cached Byte Buddy agent via `JAVA_TOOL_OPTIONS`; the project build does not add that host-specific workaround.
- `DatabaseMigrationsIntegrationTest` runs only when `RUN_DB_INTEGRATION=true`; the full Spring context against MySQL exercises Flyway migrations, Hibernate schema validation, and repository query startup. The test profile requires explicit `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` values, so enabling it without a disposable-DB URL cannot silently connect to the developer's localhost MySQL. It has not run locally because Docker is unavailable.
- No migration was applied to the user's database. V3–V27 remain pending disposable-MySQL validation until the MySQL integration test runs successfully in the hosted CI job or another explicitly disposable database.

## Automated Coverage to Add

- Auth lifecycle: automated tests cover cookie issuance/clearing, login normalization/hash storage, rotation/replay, logout, current-session revoke, logout-all, Origin rejection, rate limiting, immediate access-token revocation, and password-reset/change invalidation. Add database-backed multi-device isolation, concurrent reset/refresh execution, and cleanup-scheduler verification.
- Registration/password: duplicate normalized email/username, optional phone normalization, email verification attempts, reset-token single use/concurrency, and after-commit mail dispatch remain to be covered. BCrypt's UTF-8 byte boundary is covered.
- Content authorization: feed/profile/saved posts filter by visibility, accepted friendship and block state; sharing does not broaden source visibility; private posts are inaccessible to other accounts.
- Comments/likes: root-only pagination, one-level reply ownership/post validation, thread soft-delete, reply notifications, liker pagination, and idempotent put/delete likes.
- Follows: self-follow rejection, idempotent follow/unfollow, private-account pending state, accept/reject authorization, follower/following pagination, notifications, and block cleanup.
- Hashtags: Unicode extraction, NFC/case normalization, edit synchronization, duplicate elimination, max-tag validation, paginated search, and privacy/block filtering.
- Stories: active/expired filtering, visibility and block rules, one view per viewer, owner-only viewer list, and soft delete.
- Private profiles: accepted-follow access to private content, legacy follow backfill, pending request transitions, and block interactions.
- Security: CORS credential behavior, missing-Origin behavior, role enforcement on admin routes, and access-token expiry behavior remain to be covered. Trusted-Origin rejection, rate-limit responses, and active/revoked server-side JWT sessions are covered.
- Persistence: V1/V2 schema validation and additive migrations against MySQL; the opt-in integration test also executes day/month dashboard aggregation and audit filtering, and verifies V12 report columns, V13 audit indexes, V14 story media type, and V15 account-event table against MySQL.
- Services: post/comment soft deletion, ownership/admin authorization, friendship state transitions, block visibility, notification ownership, and report resolution.
- Upload: accepted JPEG/PNG/GIF/WebP image signatures, MP4/MOV/WebM video signatures, spoofed MIME headers, malformed signatures, empty file, image 10 MB boundary, and video 25 MB boundary.
- Messaging: blocked/non-member access over REST and STOMP, expired/revoked STOMP session, user-queue/destination allowlist, message ordering under concurrent sends, unread/read marker behavior, and broker disconnect/reconnect behavior.

## Manual Postman Checks

1. Register, inspect Mailpit, verify the email, then log in.
2. Confirm the login JSON has `accessToken`, `tokenType`, and `user`, while Postman stores `MINISOCIAL_REFRESH` as an HttpOnly cookie.
3. Call `GET /api/auth/sessions`, refresh without a body, and confirm the same device session rotates while its access token remains valid.
4. Reuse the previous refresh cookie and confirm that device session and its access token are revoked; create another login and confirm separate sessions remain independent.
5. Call logout and logout-all, confirm cookies are cleared, and confirm revoked access tokens are rejected.
6. Exercise password reset/change and confirm all existing sessions are rejected afterward; verify 429/Retry-After behavior.
7. Test public/friends/private posts with owner, accepted friend, unrelated user, and blocked user; test nested replies and idempotent likes.
8. Test a supported real image and a non-image file with a misleading `Content-Type` against `/api/files/upload`.
9. Upload a valid MP4/MOV/WebM fixture to `/api/files/upload/video`, reject a spoofed video MIME/signature, create a Story with `mediaType=VIDEO`, then deactivate a test account and verify the refresh cookie is cleared and its authored content is hidden.
10. Create a Story directly with multipart `POST /api/stories` using a supported image and video; verify the response media type comes from file signature, invalid signatures fail, and JSON URL creation remains compatible.
11. With two verified users, open the same direct conversation twice and confirm the ID is stable; send text and image/video messages, verify unread/read counts, set different private nicknames, hide the conversation for one user, and confirm a new message restores it.
12. Connect STOMP to `/ws` with an access JWT, subscribe to `/user/queue/conversations/{id}`, send to `/app/conversations/{id}/messages`, and confirm logout/session revoke prevents further sends and delivery to that session. Verify block/non-member denial.

## Manual Browser Checks After FE API Integration

- Configure provider app credentials and exact callback URLs; verify Google returns a refresh cookie and token-free success fragment, Facebook first-time login asks for app email verification without issuing a cookie, and a verified repeat Facebook login receives a session. In `prod`, verify HTTP callback URLs fail startup.
- Confirm the configured Axios client keeps access JWT in memory and an expired access request refreshes once then retries.
- Confirm login, logout, reload/session recovery, password reset/change, and cookie clearing in local HTTP and production HTTPS configurations.
- Keep browser QA separate from compilation and automated service/controller tests.
