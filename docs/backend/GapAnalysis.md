# Backend Gap Analysis

## Source Comparison

| Source | Current role | Alignment |
|---|---|---|
| `BE/src/main` + Flyway | Runtime implementation | 27 mapped tables and additive migrations through V27; V3–V27 require disposable-MySQL validation and must not be assumed applied to the local DB |
| Earlier FE-driven v1 implementation plan supplied outside the repository | Historical v1 baseline | Broadly matches the implemented feature subset; keep a repository copy only if the team wants it maintained as a project artifact |
| `docs/mini_social_network_product_backlog (1).xlsx` | Product stories by sprint | All 35 story rows currently say `To Do`; this does not match the implemented subset. Use this KB's checked items and gap tables as the current code-backed status until the source workbook is reviewed and reconciled |
| `docs/MSN_Database_Design.xlsx` | Broader target database model | 51 relations; broader than the current 27-table implementation |
| `docs/MSN_API_Design_Consolidated_Auth_Format (1).xlsx` | Broader target API catalog | Uses `/api/v1` and includes many APIs absent from the v1 controllers |
| Explicit user auth decision | Current auth override | Refresh token must use an HttpOnly cookie; older body-token examples are stale |

## Material Differences

| Area | Current BE | Workbook target | Change needed |
|---|---|---|---|
| API version | `/api/...` | `/api/v1/...` | Version routes with a compatibility/migration strategy; do not change the FE base path silently |
| Auth sessions | Multi-device refresh-token families; cookie rotation, replay revocation, active session listing/revocation | Session management and device revoke routes | Core session lifecycle exists under `/api/auth/sessions`; route/response shape differs from `/api/v1/account/sessions`. Google/Facebook OAuth now share the same HttpOnly refresh-cookie session contract |
| User model | Profile/auth fields on `users`; enum role; password-confirmed self-deactivation with retained audit event; provider identities in `oauth_identities` | Separate profile/auth/OAuth, privacy, interests, dynamic roles/permissions | OAuth identities are keyed by provider subject; Google verified email may link an existing account, while Facebook email cannot auto-link. There is not yet a signed-in OAuth-linking endpoint. Dynamic permissions, follow interests, and permanent deletion policy remain open |
| Social graph | `friendships` request/accept/unfriend plus follows with pending/accepted state; blocks remove both follow directions | `follows` with public/private account behavior | Private follow requests and content gates now exist; reconcile final coexistence semantics and profile contract |
| Content/media | Posts with ordered image/video media, post visibility, shared-post reference, normalized hashtags/mentions, and text/image/video stories with 24-hour expiry and viewer rows | Generalized post/story types, media assets, tags/mentions and inline upload | Add video transcoding/inspection and media cleanup |
| Interactions | Six typed post reactions with one current reaction per user/post, save, root comments with one-level replies, share, story views | Reaction types, nested comments/likes, story views | Post reactions are implemented with backward-compatible like routes; comment replies remain intentionally one level |
| Notifications | Recipient/sender/type/read rows plus social/message opt-out preferences; admin warnings cannot be disabled | Channels, device registration, durable delivery queue, realtime events | Select delivery channels/providers and guarantees; current preferences only gate new in-app notification rows |
| Chat/calls | One-to-one text/image/video messages, paginated history, unread counts/read markers, per-message read watermark/events, private conversation hide/nickname, message replies/reactions, ephemeral typing indicators, stored MESSAGE notifications, REST fallback, and session-scoped STOMP delivery | Delivery receipts, group chats, calls, shared broker | Read status is derived from the existing participant watermark and emitted to the sender over STOMP. The simple broker is process-local; multi-instance hosting needs a shared broker. Delivery receipts, group chat, calls, and delivery guarantees remain absent |
| Moderation/admin | Daily/monthly dashboard metrics, post/comment reports, user search/suspend/activate/warn, static `ADMIN` role, filtered V11 admin-action logs, V12 report review metadata, V13 audit query indexes, V24 pending-report assignment/reassignment to active admins | Spam scanning, keywords, system settings, comprehensive audit logs | Add spam/system settings and broader action coverage; preserve report history |
| Auth contract in API workbook | Current code returns a session-bound access JWT in JSON + refresh cookie | Older sheet examples describe body/header refresh-token flows | Update workbook auth/session examples to match refresh-cookie rotation and current routes |
| Response behavior | Most JSON endpoints use `ApiResponse`; several delete routes return 204 | Some workbook tabs imply JSON envelopes/statuses inconsistently | Keep actual status/body per route documented and normalize only with a versioned contract change |

## Confirmed Code/Documentation Issues Addressed in This Pass

- Auth response DTO no longer has a refresh-token property, preventing accidental JSON serialization.
- Cookie configuration and lifecycle are centralized; login, refresh, logout, password reset, and password change now have documented behavior.
- Password reset/change now share a user-before-token pessimistic-lock order, invalidate outstanding reset links and sessions, and reject recovery for inactive or unverified accounts. Verification resend is also serialized per account.
- Invalid refresh clears its cookie; logout is cookie-based and does not depend on a still-valid access token.
- Image upload no longer trusts the client-provided MIME type; it checks supported file signatures and enforces the 10 MB limit.
- Generic `IllegalArgumentException` is no longer automatically reported as a client 400; file validation uses explicit `AppException` statuses.
- Username normalization uses `Locale.ROOT` rather than the machine's default locale.
- README claims and the new root BE knowledge base now distinguish v1 code from the broader target workbooks.
- Hashtag extraction, normalized Post-Hashtag persistence, and privacy-filtered hashtag search are implemented with additive V6; DB validation is still pending.
- A basic Story API persists text/image/video media, enforces 24-hour visibility and privacy/block checks, records one view per user, and supports a single multipart create/upload request with server-detected media signatures. Expired-media cleanup/transcoding remain open, and V7 still needs DB validation.
- Private profiles now gate bio, posts, stories, and follower/following lists behind an accepted follow; requests can be accepted/rejected, and V8 preserves existing follows as accepted. DB validation remains pending.
- Switching a private profile to public now accepts outstanding follow requests transactionally; V9 tracks post content/visibility edits, and friend suggestions are paginated/ranked by mutual friends while excluding existing friends, requests, follows, and blocks.
- Profile cover uploads now use the existing image signature/size checks and storage path; private-profile cover URLs follow the same visibility gate as bio.
- Admins can filter users, suspend/reactivate USER accounts, send in-app warnings, inspect paginated audit records, and view daily/monthly counts for users, posts, shares, likes, and comments; suspension revokes active sessions. V11 adds the audit table; audit search can filter actor, target, action, and inclusive calendar dates, with V13 indexes for actor/action timelines.
- Users can report visible comments; admins can assign/reassign/unassign pending reports, filter by assignee or unassigned status, resolve/dismiss with reviewer/time/note metadata, soft-delete violating comments, and retain each moderation action in the audit table. V12 keeps post and comment reports in one queue with an exactly-one-target database constraint; V24 adds assignee/time metadata. Full system-wide action coverage remains open.
- Stories accept image or video media in a single authenticated multipart create request or via the compatible standalone upload flow; signatures are server-validated (images up to 10 MB, MP4/MOV/WebM video up to 25 MB). V14 backfills existing media URLs as `IMAGE`; CDN expiry cleanup and video transcoding/inspection remain open.
- Users can deactivate their own account after password confirmation; active sessions are revoked, user-facing post/story/comment reads hide the account's content, and V15 retains an account event. Admin reactivation restores access; permanent account erasure and retention policy remain undecided.
- Credentialed CORS and refresh-cookie Origin checks now share a configured exact-origin allowlist; localhost defaults are restricted to the dev profile.
- Migration setup documentation now clarifies that Flyway baselining does not convert arbitrary legacy table definitions.
- V16 adds canonical one-to-one conversations, participant/read-marker rows, persisted text messages, REST routes, and an origin-allowlisted STOMP channel. STOMP CONNECT reuses the session-bound access JWT; each subscription/send rechecks the refresh session and active participants/blocks, while events target active refresh-session queues. The MySQL integration test now exercises the latest messaging queries through V23.
- V17 adds image/video message media using existing signature and size validation, plus DB constraints for text/media presence and media-type pairing. Cloudinary orphan cleanup remains an operational gap.
- V18 adds per-user conversation hiding and contact nicknames. Hiding is reversible and new messages make the conversation visible again; message retention/deletion is still not implemented.
- V19 resolves registered usernames in post content, stores unique post/user mention associations, returns resolved user summaries in post responses, synchronizes associations on edits, and notifies only newly mentioned users who can view the post. The service caps unique mention targets at 20; unit coverage passes, while MySQL integration still needs a completed run.
- V20 adds ordered `post_media`, backfills existing `posts.image_url` rows as image media, and exposes a multipart route for up to four files with at most one video. `imageUrl` remains as a compatibility field. Media inspection/transcoding, orphan cleanup, and the V20 disposable-MySQL check remain open.
- V21 adds same-conversation message replies/quotes. Cross-conversation targets are hidden as not-found, and the media route validates the target before uploading.
- V22 adds one reaction per user/message with six bounded types and per-message aggregate counts. Reaction updates are idempotent; reaction changes currently return through REST and do not publish a live STOMP update.
- V23 adds `LIKE`, `LOVE`, `LAUGH`, `SURPRISED`, `SAD`, and `ANGRY` reactions to posts, migrates existing likes to `LIKE`, and keeps legacy like routes operational. Response summaries expose all counts and the caller's current reaction.
- V24 records report assignee and assignment time in the existing report table, validates active admin recipients, audits assignment/reassignment/unassignment, and exposes assigned/unassigned queue filters.
- V25 adds per-user social and message notification preferences. Missing preference rows default to enabled; admin warnings bypass preferences. Preferences affect new in-app notifications only; email/push delivery, registered devices, and an outbox remain unimplemented.
- V26 adds an optional 80-character post `feeling` field to JSON/multipart create, update, ordinary post responses, and shared-post summaries; updates trim it and count changes toward `isEdited`.
- V27 adds Google/Facebook OAuth provider identity rows. Google requires the OIDC verified-email claim before creating or linking; Facebook creates an unverified account and waits for the app's email code, and cannot auto-link an existing local account from its email field. Successful login returns an HttpOnly refresh cookie and redirects without tokens in the URL. Provider callback QA requires app credentials and registered redirect URLs.
- Per-message read state reuses `conversation_participants.last_read_at`: outgoing message responses include `readAt` when covered by the other participant's watermark, and marking read publishes an after-commit event to the sender's active sessions. No new table is needed for one-to-one chat.
- Typing status is an ephemeral STOMP event routed only to active recipient sessions; destination authorization uses the same active-session and membership checks, and repeated typing events are throttled per session/conversation.

## Remaining Risks and Review Items

- FE auth is now wired to the HttpOnly refresh-cookie contract with an in-memory access token and credentialed Axios requests. Manual browser verification of reload, refresh, and logout remains pending.
- The target workbook examples have inconsistent API versions/auth headers/status conventions; reconcile them before declaring every sheet a binding API contract.
- Flyway V1 uses `CREATE TABLE IF NOT EXISTS`; a non-empty legacy schema can be baselined without being reshaped, so existing databases must be checked against the expected columns before migration.
- Auth rate limiting is in-memory per BE process; multi-instance deployment needs a shared gateway or store.
- Email events fire after commit but have no durable outbox/retry.
- Upload uses signature checks but no virus scanning or full decode/transcode verification in the application.
- Broad target features (story video/media lifecycle, message delivery receipts, optional group chat/calls, external notification delivery/devices/outbox, dynamic permissions, spam/system settings, and system-wide audit tools) remain unimplemented. Basic social/message in-app notification preferences are implemented in V25.
- Direct messaging supports one-to-one text and image/video attachments with read receipts. The simple WebSocket broker does not distribute events across BE instances; replace it before horizontal scaling, and decide message retention/deletion and delivery guarantees before calling chat production-complete.
- The original spreadsheet files remain unchanged as design sources; update their auth examples and add implementation status only after reviewing their intended authority.
