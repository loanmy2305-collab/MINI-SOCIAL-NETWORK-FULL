# Backend Work Tracking

## Progress Checklist

- [x] Implement the current v1 FE-driven API subset with Spring controllers/services/repositories and MySQL entities.
- [x] Manage the current schema through Flyway V1/V2 and validate it with Hibernate.
- [x] Use BCrypt, hashed one-time tokens, hashed refresh tokens, soft delete, paging caps, async email, and admin route authorization in v1.
- [x] Implement the refresh-cookie contract and cookie clearing/revocation paths.
- [x] Support independent device sessions, refresh-token reuse detection, session listing/revocation, and immediate access-token revocation checks.
- [x] Dispatch verification/reset email after DB commit and escape user-controlled names in HTML email.
- [x] Enforce BCrypt's 72-byte UTF-8 limit and add bounded per-process auth endpoint throttling.
- [x] Add post visibility (`PUBLIC`, `FRIENDS`, `PRIVATE`), root-level comment replies, liker listing, and idempotent like/unlike endpoints.
- [x] Add Flyway V3/V4 migrations for refresh-session history, post visibility, and comment parent links.
- [x] Add directional follow/unfollow, follower/following lists, follow notifications, and block cleanup in Flyway V5.
- [x] Add Unicode-aware hashtag extraction, normalized Post-Hashtag persistence, and visibility-filtered hashtag search in Flyway V6.
- [x] Add expiring text/image/video stories, privacy-filtered listing, idempotent views, and author-only viewer lists (V7, V14).
- [x] Add private-profile state, pending follow requests, accept/reject routes, and visibility gates in Flyway V8.
- [x] When a private profile becomes public, accept existing pending follows in the same transaction and notify requesters; serialize follow/profile privacy changes on the user row.
- [x] Use one exact configurable origin allowlist for credentialed CORS and refresh-cookie Origin checks; reject wildcard configuration.
- [x] Track post content/visibility edits with V9 and expose `isEdited`; no-op updates do not set the flag.
- [x] Rank paginated friend suggestions by mutual-friend count in one database query; exclude existing friends/requests, follows, and blocks.
- [x] Add private-profile-aware cover image storage/upload through the existing image validation and storage service (V10).
- [x] Add admin user filtering, suspension/reactivation, in-app warning, and paginated user-action audit history (V11).
- [x] Add admin dashboard totals and daily/monthly user, post, share, like, and comment metrics with bounded date filters.
- [x] Extend reports to comment targets; support admin resolve/dismiss metadata and soft removal of reported comments (V12).
- [x] Add pending-report assignment/reassignment to active admins, assignee filtering, assignment audit events, and V24 schema/query support.
- [x] Add per-user social/message in-app notification preferences; default both on and keep admin warnings mandatory (V25).
- [x] Add optional trimmed post-feeling text to JSON/multipart create, update, and response mappings (V26).
- [x] Add Google/Facebook authorization-code login, provider-subject identity persistence, Google verified-email linking, Facebook app-side email verification without automatic local-account linking, cookie-based sessions, fixed-origin callback, and production HTTPS/no-store checks (V27).
- [x] Record report review/removal actions in admin audit history and filter logs by actor, target, action, and date; index actor/action timelines (V13).
- [x] Add authenticated Story video uploads with MP4/MOV/WebM signature checks, a 25 MB limit, and explicit media type with legacy-image backfill (V14).
- [x] Add a single-request multipart Story create flow for text plus optional signature-validated image/video media; preserve JSON URL compatibility and standalone upload routes.
- [x] Add password-confirmed self-deactivation, revoke all sessions, hide authored content, retain account event, and protect the last active administrator (V15).
- [x] Add one-to-one text conversations, paginated history, unread counts/read markers, block/participant checks, REST send fallback, and session-scoped STOMP live delivery after DB commit (V16).
- [x] Add direct-message unit coverage and extend the opt-in MySQL migration/query integration test through V18.
- [x] Add direct-message image/video uploads with signature/size validation and V17 URL/type persistence.
- [x] Add per-user conversation hiding and contact nicknames in V18; new messages restore the conversation to active lists.
- [x] Add post username mentions in V19: resolve active verified usernames, persist unique associations, synchronize edits, include resolved users in post responses, cap at 20, and notify newly mentioned users only when the post is visible to them.
- [x] Add ordered post image/video media in V20, backfill legacy image URLs, and add a multipart create route with signature/size validation and one-video/four-file limits while retaining JSON compatibility.
- [x] Add message replies/quotes in V21, enforce same-conversation visibility, and include a non-recursive reply summary in REST/STOMP message responses.
- [x] Add typed message reactions in V22 with one current reaction per user/message and aggregate response counts.
- [x] Add typed post reactions in V23, backfill existing likes as `LIKE`, preserve legacy like routes, and expose aggregate counts/current-user state.
- [x] Add ephemeral STOMP typing indicators scoped to the visible conversation and active refresh session, with per-session/conversation throttling and active-recipient routing.
- [x] Expose per-message read state from the existing participant watermark and publish after-commit STOMP receipts to the sender's active sessions; no new table is required.
- [x] Add focused unit tests and a MySQL-backed migration/schema/query integration test for CI.
- [x] Add a GitHub Actions CI workflow with disposable-MySQL integration/schema verification, seven-day test-report artifacts, container readiness smoke test, a non-root Docker image, health endpoints, optional Compose BE service, manual dispatch, and Dependabot updates.
- [x] Require explicit DB connection variables for opt-in integration tests so accidentally enabling them cannot target a developer's localhost database.
- [x] Harden image upload against client-declared MIME spoofing and make the handling errors explicit.
- [x] Create the root-level backend documentation and compare v1 against both design workbooks.
- [x] Run V19 focused tests and full Maven verification: focused suite 6/6 passed; full verify 49 discovered, 47 passed, 0 failures/errors, 2 opt-in MySQL integration tests skipped.
- [x] Compile V20 and run focused post-media/upload tests: 9 passed, 0 failures/errors.
- [x] Compile V21/V22 and run focused message tests: 13 passed, 0 failures/errors.
- [x] Run full Maven verification through V22: 57 discovered, 55 passed, 0 failures/errors, 2 opt-in MySQL integration tests skipped.
- [x] Rerun full Maven verification after typing-indicator changes: 59 tests discovered, 57 passed, no failures/errors, and 2 opt-in MySQL integration tests skipped. Hosted STOMP destination authorization remains pending the first GitHub Actions run.
- [x] Implement V23 post reactions and run full Maven verification: 62 tests discovered, 60 passed, no failures/errors, 2 opt-in MySQL integration tests skipped.
- [x] Rerun full Maven verification after read receipt work: 65 tests discovered, 63 passed, 0 failures/errors, 2 opt-in MySQL integration tests skipped. Focused direct-message service/publisher suites passed 18/18.
- [x] Run full verification after mutual-friend suggestion ranking: 67 tests discovered, 64 passed, no failures/errors, 3 opt-in MySQL integration tests skipped.
- [x] Add Auth regression coverage for cookie security/clearing, login token hashing, trusted-Origin enforcement, logout/session revocation, rate limits, revoked access tokens, and BCrypt UTF-8 byte limits.
- [x] Run Auth-focused tests: 20 passed, 0 failures/errors.
- [x] Run full Maven verification after Auth coverage: 85 tests discovered, 82 passed, 0 failures/errors, 3 opt-in MySQL integration tests skipped.
- [x] Run focused report-assignment tests: 11 passed, 0 failures/errors.
- [x] Serialize password reset/change and verification-code flows by locking the user before token rows; remove outstanding reset links when passwords change; reject recovery for inactive/unverified users.
- [x] Run full Maven verification after V27/OAuth hardening: 119 tests discovered, 116 passed, 0 failures/errors, 3 opt-in MySQL integration tests skipped.
- [ ] Verify V3–V27 against disposable MySQL in hosted CI.
- [ ] Run V3/V4 against a disposable MySQL database and verify Hibernate schema validation.
- [ ] Run V5 against a disposable MySQL database and verify the follow indexes/constraints.
- [ ] Run V6 against a disposable MySQL database and verify hashtag insert/association/search queries.
- [ ] Run V7 against a disposable MySQL database and verify expiry, visibility, indexes, and unique viewer constraints.
- [ ] Run V8 against a disposable MySQL database and verify accepted-follow backfill, request transitions, and privacy queries.
- [ ] Run V9 against disposable MySQL and validate the edit marker with the latest schema.
- [ ] Run V10 against disposable MySQL and validate cover upload/profile queries with the latest schema.
- [ ] Run V11 against disposable MySQL and validate admin audit foreign keys/indexes and Hibernate mappings.
- [ ] Run V12 against disposable MySQL and validate the report target check, uniqueness, reviewer/comment foreign keys and Hibernate mappings.
- [ ] Run V13 against disposable MySQL and verify the audit query indexes and Hibernate mappings.
- [ ] Run V14 against disposable MySQL and validate story media-type backfill and Hibernate mapping.
- [ ] Run V15 against disposable MySQL and validate the account-event FK/index and JPA mapping.
- [ ] Run V16–V18 against disposable MySQL and validate messaging constraints/indexes and Hibernate mappings.
- [ ] Run V19 against disposable MySQL and validate mention constraints/indexes, entity mapping, and mention repository queries.
- [ ] Run V20 against disposable MySQL and validate media backfill, ordered media mapping, entity schema, and repository queries.
- [ ] Run V21–V26 against disposable MySQL and validate reply FK/index, message/post reaction constraints, report assignment FK/index, notification preference table/upsert, post feeling column, and grouped/assignment queries.
- [ ] Run V27 against disposable MySQL and validate the OAuth identity foreign key and unique provider-subject/user-provider indexes.
- [ ] Run the opt-in MySQL integration test to verify dashboard aggregation, reports, audit filters, story media type, account events, messaging and post-reaction repository queries against disposable MySQL.
- [ ] Add database-backed multi-device Auth isolation, concurrent refresh/reset and token-cleanup scheduler coverage; expand remaining authorization tests for feed, comments/likes, and role boundaries.
- [ ] Manually verify the latest Auth, privacy, comment, and upload changes; keep earlier manual v1 QA separate.
- [ ] Manually verify hashtag extraction/update, case normalization, pagination, and privacy filtering.
- [ ] Manually verify story expiry/visibility, one-view-per-user, viewer-list ownership, and delete behavior.
- [ ] Manually verify video signature rejection/acceptance and 25 MB boundary with Cloudinary credentials; verify account deactivation clears the cookie and session and admin reactivation works.
- [ ] Manually verify private profile visibility, pending request accept/reject, and public/private transitions (unit tests cover the public transition only).
- [ ] Manually verify direct conversation idempotency, unread/read state, blocked/non-member rejection, and STOMP connect/subscribe/send using an access JWT.
- [ ] Manually verify multipart post upload order, image/video limits and signatures, legacy `imageUrl` compatibility, and post visibility with image/video media.
- [ ] Manually verify post reaction create/change/remove, aggregate counts, legacy like compatibility, and visibility authorization.
- [ ] Review the failing hosted BE Actions run and obtain a successful CI run; local Docker is unavailable, so MySQL-backed migration checks and Docker image build remain unverified here.
- [x] Migrate FE auth to credentialed requests, cookie refresh, and in-memory access-token state.

## Product Backlog Coverage Snapshot

The table below reflects the BE source and migrations as of 2026-11-27. The spreadsheet itself still marks all 35 stories `To Do`, so its status column is stale.

| Backlog group | BE status | Remaining scope |
|---|---|---|
| Sprint 1: registration and email/password login | Implemented | FE is wired to cookie refresh and in-memory access state; browser reload/refresh/logout QA remains. |
| Sprint 2: password recovery, profile, password change, post creation | Implemented | Account-level reset/change invalidation is covered; database concurrency and end-to-end tests remain. |
| Sprint 3: feed, post edit/delete, likes, comments/replies | Implemented | Broaden automated authorization and edge-case coverage. |
| Sprint 4: hashtags, bookmarks, sharing, reports, search, follows, interaction notifications | Implemented | Broaden edge-case coverage; external notification delivery and device registration remain open. |
| Sprint 5: OAuth, stories, friendships, blocks, connection notifications, 1:1 chat | BE implemented | FE OAuth callback is wired; provider callback QA requires credentials and registered redirect URLs. Existing-account linking for Facebook remains unsupported. |
| Sprint 6: account removal, suggestions, chat media/advanced chat/conversation management, dashboard, users, report review | BE implemented | Deactivation satisfies the disable-account path; suggestions, media, read/reaction/reply/typing features, conversation management, dashboard, and report assignment/review are implemented. Group chat is explicitly optional; permanent erasure is a separate retention-policy extension. |
| Extension: calls and banned-keyword management | Not implemented | Requires a call/signaling provider and a moderation policy/keyword-management contract. |
| System audit log | Partial | Admin user/report actions are audited; comprehensive event coverage and retention rules are not defined. |

## Known Issues

- The code matches the smaller v1 plan, not the 51-relation database workbook and broad API catalog.
- The product-backlog workbook still labels all 35 user stories `To Do`, including multiple features already present in code. Treat this tracker and runtime evidence as the implementation status; reconcile the workbook only after reviewing each story against its acceptance criteria.
- Auth workbook examples still conflict with the explicit cookie requirement and the runtime response shape.
- Story video transcoding/cleanup, per-message delivery receipts, optional group chat, calls, dynamic permissions, external notification delivery/devices/outbox, spam/system moderation settings, and system-wide event coverage are not present. Google/Facebook OAuth exists in BE and the FE callback is wired; provider app credentials and exact registered callbacks are still needed for browser QA. Basic one-to-one text/media messaging with replies/reactions/read receipts/typing indicators is implemented, along with ranked friend suggestions, post reactions, stories/views/video upload, self-deactivation, hashtags/mentions, private follow requests, dashboard metrics, admin user controls, comment reporting/review/assignment, notification preferences, and filtered admin audit history; permanent account erasure and expired/orphaned media cleanup remain open.
- The local rate limiter is in-memory and per process; production needs a shared gateway/distributed limiter.
- CI is configured but not yet proven green on the Git host. CD is intentionally not configured because the deployment provider, registry, secret store, and rollback target are not selected.
- Auth emails have no durable outbox, so an SMTP outage after commit requires resend/retry.
- FE stores access-token state in memory and sends credentialed requests; verify the browser cookie flow over HTTPS before production.

## Pending Tasks

### Phase A — Lock the Contract Sources

- [ ] Version the target routes under `/api/v1` and keep `/api` compatibility paths during the FE migration window.
- [ ] Update the workbook's auth sheets to the cookie contract, including cookie path/security/SameSite and rotation.
- [ ] Reconcile friendship and follow semantics with the workbook while preserving current `/api/friends` clients during migration.
- [x] Implement multipart media on post/story creation; retain the separate upload route for existing clients.

### Phase B — Persistence and Identity Expansion

- [x] Add the basic directional follow relation without replacing the existing friendship model.
- [x] Design additive Flyway migration for profile privacy and follow-request status.
- [x] Add additive Flyway migration and `OAuthIdentity` mapping for provider subjects (V27).
- [ ] Design follow-interest and media-asset schema/backfills; OAuth client credentials are environment configuration, not persisted DB credentials.
- [ ] Build data migration/backfill rules from `users`, `friendships`, direct image URLs, and current token rows.
- [x] Add basic account-state management through admin suspension/reactivation without weakening existing admin authorization.
- [x] Add password-confirmed self-deactivation with immediate session revocation, retained event history, and protection for the last active admin.
- [ ] Add dynamic roles/permissions beyond the current `USER`/`ADMIN` enum.
- [x] Add basic ADMIN account-state controls and user-action audit records while preventing self/other-admin changes.

### Phase C — Content and Social APIs

- [x] Implement post-level visibility-aware feed/profile access, root-level comment replies, and liker listing.
- [x] Implement basic follow/unfollow and follower/following lists.
- [x] Implement profile privacy, pending follow requests, and accepted-follower content gates.
- [x] Add basic story video upload and media-type persistence with V14.
- [ ] Complete story media lifecycle/transcoding/cleanup.
- [ ] Preserve existing v1 paths or provide a documented deprecation window.

### Phase D — Notification, Chat, and Moderation

- [x] Add social/message in-app notification preferences with default-on behavior and mandatory admin warnings (V25).
- [ ] Add registered devices, durable delivery state/outbox, and external delivery channels after choosing providers and retry/retention guarantees.
- [x] Fix the first real-time contract for one-to-one text chat with STOMP/JWT destination authorization.
- [x] Add per-message read status using the existing conversation read watermark; send receipt events only after commit to active sessions.
- [ ] Add per-message delivery receipts, group conversations, and calls; choose retention/deletion and multi-instance broker policies. Replies/reactions are implemented in V21–V23, and typing/read updates are STOMP events.
- [x] Add comment reports, resolve/dismiss actions, comment soft-removal, and filtered admin action history.
- [x] Add report assignment/reassignment/unassignment and assigned/unassigned queue filters; spam rules, broader system audit events, and account-sanction policy remain open.

### Phase E — Production Hardening and QA

- [ ] Replace local auth throttling with shared rate limiting for multi-instance deployments and abuse-prone write routes.
- [ ] Add image decoding/scanning and a cleanup policy for orphaned Cloudinary assets.
- [ ] Expand automated tests for auth cookies/rate limits, comments/likes/reports, broader authorization boundaries, and core feature rules.
- [ ] Run browser QA for FE auth reload/refresh/logout and verify connected feature flows against a running BE; record observed results here.
- [ ] Select a hosting provider/registry, staging environment, deployment secrets, backup policy, and rollback method before adding CD.
