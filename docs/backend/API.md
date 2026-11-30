# Backend API Contract

## Base URL and Responses

The current controller base path is `/api` (for example, `/api/auth/login`), not `/api/v1` as used in the broader API workbook.

Most JSON successes use `{ "success": true, "message": "...", "data": ... }`. `Page` results are nested in `data`; page numbering starts at zero, the default size is 20, and the resolver caps `size` at 50. Delete routes marked **204** return no body. Validation/domain errors use an `ApiResponse` error body; Spring Security's 401/403 handlers return a compact JSON error.

## Authentication

| Method and path | Request | Auth | Result |
|---|---|---|---|
| `POST /api/auth/register` | `RegisterRequest` | Public | 201 envelope with email, optional normalized username, and verification requirement |
| `POST /api/auth/login` | `LoginRequest` | Public | Access token/user in JSON; refresh token in `MINISOCIAL_REFRESH` HttpOnly cookie |
| `GET /oauth2/authorization/google` or `/facebook` | Browser redirect | Public; requires the `oauth` Spring profile | Provider authorization-code flow; verified accounts get only a refresh cookie and `#login=success`; first-time Facebook accounts redirect with `#login=verification_required` and receive an app email code |
| `POST /api/auth/refresh` | No body; browser cookie | Cookie | Rotates token within its device session and returns a session-bound access token; reuse/invalid token returns 401 and clears the cookie |
| `POST /api/auth/logout` | No body; browser cookie | Cookie optional | Revokes that device session and clears cookie; browser `Origin` is checked when present |
| `GET /api/auth/sessions` | No body | Bearer access token | Lists active device sessions; `currentSession` is identified from the refresh cookie when present |
| `DELETE /api/auth/sessions/{sessionId}` | No body | Bearer access token | Revokes one of the current user's sessions; clears cookie if it is the current cookie session |
| `DELETE /api/auth/sessions` | No body | Bearer access token | Revokes all active sessions and clears the refresh cookie |
| `POST /api/auth/verify-email` | email + six-digit code | Public | Verifies email |
| `POST /api/auth/verify-email/resend` | email | Public | Generic success response |
| `POST /api/auth/forgot-password` | email | Public | Generic success response to reduce account enumeration |
| `POST /api/auth/reset-password` | token + new/confirm password | Public | Resets password, revokes refresh sessions, clears cookie |

The refresh cookie is scoped to `/api/auth`. The FE Axios clients use `withCredentials: true`; the short-lived access token stays in memory and refresh is cookie-only. For OAuth, the FE callback reads the fragment and then calls `POST /api/auth/refresh` to obtain the access token; neither token is placed in the redirect URL. Manual browser reload/refresh/logout verification remains pending.

OAuth is disabled unless the `oauth` Spring profile is active (`SPRING_PROFILES_ACTIVE=dev,oauth` locally or `prod,oauth` in production). Configure Google and Facebook client IDs/secrets, the public BE redirect base URL, and an exact FE callback URL whose origin is in `CORS_ALLOWED_ORIGINS`. The backend registers `{OAUTH_REDIRECT_BASE_URL}/login/oauth2/code/google` and `/facebook` as provider callbacks. Provider subject IDs are the durable account keys. Google requires OIDC `sub` plus `email_verified=true` before a new identity can be created or linked to an existing account; an already linked provider subject remains usable if the provider later omits email. Meta's Graph User `email` field has no equivalent verification claim, so Facebook email is never used to link an existing local account: a new Facebook account remains locked until the app's own email code is verified, and a matching existing email is rejected. There is no OAuth-linking endpoint yet; the user must sign in through the existing local account. Accounts without an email are rejected. Provider access tokens are not retained. See [Google OIDC claims](https://developers.google.com/identity/openid-connect/reference) and the [Meta User Graph API](https://developers.facebook.com/docs/graph-api/reference/user).

## Feature Routes

| Area | Routes | Behavior/auth notes |
|---|---|---|
| Users | `GET/PUT /api/users/me`; `PUT /api/users/me/password`; `POST /api/users/me/deactivate`; `POST /api/users/me/avatar`, `/me/cover`; `GET /api/users/search`; `GET /api/users/{id}` | Authenticated; deactivation requires current password, revokes all sessions, hides authored content, and clears refresh cookie; retained account data can only be reactivated by an admin; profile images use multipart field `file` |
| Blocks | `GET /api/users/block`; `POST/DELETE /api/users/block/{targetId}` | Authenticated |
| Posts | `GET /api/posts`, `/feed`, `/saved`, `/hashtags/{hashtag}`, `/{postId}/likes`; `POST /api/posts` (JSON or `multipart/form-data /media`); `PUT/DELETE /api/posts/{postId}`; `POST/PUT/DELETE /{postId}/like`; `PUT/DELETE /{postId}/reaction`; `POST /{postId}/save`, `/share`, `/report` | Authenticated; post response includes optional `feeling` text (max 80 chars), ordered `media`, legacy first-image `imageUrl`, `isEdited`, resolved `mentions`, hashtags, six reaction counts, and current-user reaction; media supports up to four files with at most one video; content supports up to 20 unique `@username` mentions, synced on create/edit; mention notifications are sent only when the recipient can view the post; hashtag search also filters by visibility, friendship, and blocks |
| Comments | `GET/POST /api/posts/{postId}/comments`; `GET /{commentId}/replies`; `PUT/DELETE /api/posts/{postId}/comments/{commentId}`; `POST /api/posts/{postId}/comments/{commentId}/report` | Authenticated; top-level comments and one-level replies are paginated; delete is soft delete and returns 204; users can report visible comments |
| Friends | `GET /api/friends`, `/requests/received`, `/requests/sent`, `/suggestions`; `POST /api/friends/request/{targetId}`; `PUT /api/friends/request/{requestId}/accept`; `DELETE /api/friends/request/{requestId}`; `DELETE /api/friends/{friendId}` | Authenticated; suggestions are paginated and ranked by mutual-friend count, excluding existing friendship requests/friendships, follows, and blocks; reject/cancel/unfriend return 204 |
| Follows | `POST/DELETE /api/users/{userId}/follow`; `GET /api/users/{userId}/followers`, `/following`; `GET /api/users/me/follow-requests`; `PUT/DELETE /api/users/me/follow-requests/{requesterId}` | Authenticated; private-account follow starts `PENDING`; owner accepts/rejects; only accepted rows count as followers |
| Stories | `POST /api/stories` (JSON URL or `multipart/form-data` with optional `file`); `GET /api/stories?authorId=...`; `POST /api/stories/{storyId}/view`; `GET /api/stories/{storyId}/views`; `DELETE /api/stories/{storyId}` | Authenticated; multipart media signatures determine image/video type server-side and support one image (10 MB) or video (25 MB); story feed hides expired/deleted stories and applies visibility/block rules; views are idempotent per user/story |
| Notifications | `GET /api/notifications`, `/unread-count`, `/preferences`; `PUT /api/notifications/preferences`, `/{id}/read`, `/read-all`; `DELETE /api/notifications/{id}` and collection | Authenticated; preferences independently enable social and message notifications (both default on); admin warnings remain enabled; changes affect newly created notifications; deletes return 204 |
| Direct messages | `GET /api/conversations`; `PUT /api/conversations/direct/{otherUserId}`; `GET/POST /api/conversations/{conversationId}/messages`; `POST /api/conversations/{conversationId}/messages/media`; `PUT/DELETE /api/conversations/{conversationId}/messages/{messageId}/reaction`; `PUT /api/conversations/{conversationId}/read`; `DELETE /api/conversations/{conversationId}`; `PUT /api/conversations/{conversationId}/nickname` | Authenticated; one-to-one conversations only; both participants must be active and verified, and neither may have blocked the other; history is paginated newest-first; outgoing message responses include `readAt` when the recipient's conversation watermark covers that message; marking read publishes an after-commit STOMP read receipt to the sender's active sessions; text is up to 5,000 characters and can quote a message only from the same conversation; users may set one reaction per message (`LIKE`, `LOVE`, `LAUGH`, `SURPRISED`, `SAD`, `ANGRY`); media accepts signature-checked images up to 10 MB or MP4/MOV/WebM videos up to 25 MB; delete hides the conversation for the current user; nickname is private to that user's view |
| Admin dashboard/users | `GET /api/admin/dashboard?from=2026-01-01&to=2026-01-31&granularity=DAY`; `GET /api/admin/users?q=...&role=USER&active=true`; `POST /api/admin/users/{id}/suspend`, `/activate`, `/warnings`; `GET /api/admin/audit-logs?actorId=...&targetUserId=...&action=...&from=...&to=...` | Admin role; dashboard supports `DAY`/`MONTH` and up to 366 days; user actions require `{ "reason": "..." }`, cannot target self/admin accounts, and are audit logged; date filters include both calendar dates |
| Reports | `GET /api/admin/reports?status=PENDING&assigneeId=42` or `?unassigned=true`; `PUT /api/admin/reports/{reportId}/assignment`; `PUT /api/admin/reports/{reportId}/resolve`; `PUT /api/admin/reports/{reportId}/dismiss`; `DELETE /api/admin/reports/posts/{postId}`; `DELETE /api/admin/reports/comments/{commentId}` | Admin role; queue covers post and comment targets; pending reports can be assigned/reassigned to an active admin or unassigned back to the shared queue, and changes are audited; review stores reviewer/time/note; content removal is soft delete and closes pending reports; removal routes return 204 |
| Upload | `POST /api/files/upload` multipart field `file`; `POST /api/files/upload/video` multipart field `file` | Authenticated; image up to 10 MB; story video up to 25 MB, signature-checked MP4/MOV/WebM |

## Request DTO Shapes

```jsonc
// PUT /api/notifications/preferences
{ "socialEnabled": false, "messagesEnabled": true }

// POST /api/posts
{ "content": "A post", "feeling": "Happy 😊", "visibility": "PUBLIC" }

// POST /api/auth/register
{ "fullName": "Example User", "email": "user@example.com", "password": "at-least-8-chars" }

// POST /api/auth/login
{ "email": "user@example.com", "password": "secret" }

// POST /api/auth/verify-email
{ "email": "user@example.com", "code": "123456" }

// POST /api/auth/forgot-password
{ "email": "user@example.com" }

// POST /api/auth/reset-password
{ "token": "one-time-token", "newPassword": "at-least-8-chars", "confirmPassword": "same-value" }

// PUT /api/users/me/password
{ "currentPassword": "old", "newPassword": "at-least-8-chars", "confirmPassword": "same-value" }

// POST /api/users/me/deactivate
{ "currentPassword": "current-password" }

// POST /api/posts and POST /api/posts/{postId}/share
{ "content": "Post text", "imageUrl": "https://...", "sharedFromPostId": 123 }

// POST /api/posts/{postId}/comments
{ "content": "Comment text" }

// POST /api/stories
{ "content": "Story text", "mediaUrl": "https://...", "mediaType": "VIDEO", "visibility": "PUBLIC" }

// POST /api/posts/{postId}/report
{ "reason": "Report reason" }

// POST /api/posts/{postId}/comments/{commentId}/report
{ "reason": "Report reason" }

// PUT /api/admin/reports/{reportId}/resolve or /dismiss (optional body)
{ "note": "Review decision details" }

// PUT /api/admin/reports/{reportId}/assignment
{ "assigneeAdminId": 42 }
// Use { "assigneeAdminId": null } to return a pending report to the unassigned queue.

// POST /api/admin/users/{userId}/suspend, /activate, or /warnings
{ "reason": "Policy violation details" }

// POST /api/conversations/{conversationId}/messages
{ "content": "Hello", "replyToMessageId": 123 }

// PUT /api/conversations/{conversationId}/messages/{messageId}/reaction
{ "reactionType": "LOVE" }

// PUT /api/posts/{postId}/reaction
{ "reactionType": "LOVE" }
```

Post reactions support `LIKE`, `LOVE`, `LAUGH`, `SURPRISED`, `SAD`, and `ANGRY`, one current reaction per user/post. `PUT` creates or replaces the caller's reaction; `DELETE` removes it. Existing `/like` routes remain compatible and map to `LIKE`. Post responses preserve `likeCount`/`liked` and add `reactionCounts` plus `currentUserReaction`.

`DELETE /api/conversations/{conversationId}/messages/{messageId}/reaction` removes the current user's reaction. Message responses include a non-recursive `replyTo` summary, per-type `reactionCounts`, and `currentUserReaction` for the caller.

`POST /api/conversations/{conversationId}/messages/media` consumes `multipart/form-data` fields `file` (required), `mediaType` (`IMAGE` or `VIDEO`, required), and `content` (optional, max 5,000 chars). It returns the persisted message with the Cloudinary URL and media type. The API authorizes the conversation before upload and rechecks it before saving; if DB persistence fails after Cloudinary upload, the uploaded object can remain orphaned until cleanup is added.

`PUT /api/conversations/{conversationId}/nickname` accepts `{ "nickname": "Bestie" }`; send null or an empty string to clear it. `DELETE /api/conversations/{conversationId}` is a per-user hide action, not permanent deletion; a new message makes the conversation visible again. Conversation summaries include `otherParticipantNickname` when one is set.

Real-time messaging uses native WebSocket at `/ws` with STOMP. Send the access JWT as the STOMP `CONNECT` native header `Authorization: Bearer <accessToken>`, subscribe to `/user/queue/conversations/{conversationId}` and, for typing/read updates, `/user/queue/conversations/{conversationId}/typing` and `/user/queue/conversations/{conversationId}/read`. Send messages to `/app/conversations/{conversationId}/messages` using the JSON shape above; quote links are checked against the same conversation. Send typing state to `/app/conversations/{conversationId}/typing` with `{ "typing": true }` or `{ "typing": false }`. Typing events are ephemeral, limited to active sessions, and throttled per session/conversation. `PUT /api/conversations/{conversationId}/read` stores the reader's watermark and publishes `{ "conversationId": 20, "readerUserId": 15, "readAt": "..." }` after commit to the other participant's active sessions; clients mark their own messages at or before that timestamp as read. Read status is derived from the existing per-participant `lastReadAt`, so no extra table is required. The broker principal is scoped to the refresh-session ID; each subscription and send rechecks that session, participant state, and blocks. Live events are routed only to the recipient's currently active refresh sessions. `POST .../messages` is the HTTP fallback. The configured simple broker is in-memory and supports one BE instance; multi-instance deployments need a shared broker relay or equivalent transport. WebSocket Origin is restricted to the exact `CORS_ALLOWED_ORIGINS` list.

`RegisterRequest` validates full name 2–100 chars, email format, password 8–100 chars and at most 72 UTF-8 bytes for BCrypt. Optional username is normalized to lowercase and unique; optional phone is validated. Verification code is exactly six digits. New/reset/change passwords have the same BCrypt byte cap; confirmation equality is checked in the service. Post content is limited to 5,000 chars; comment content is required and limited to 2,000; a reply may include `parentCommentId` and only root-level comments may be its parent. Post visibility is `PUBLIC`, `FRIENDS`, or `PRIVATE`; legacy posts migrate as `PUBLIC`. Post updates may change content and/or visibility. Report reason is required and limited to 1,000. `UpdateProfileRequest` accepts optional `fullName`, `username`, `phone`, `birthday`, `gender`, `address`, `bio`, and `isPrivate` fields with per-field constraints in its DTO. Public profile summaries expose basic identity and privacy state; bio, posts, stories, and follow lists are gated until a private account accepts the viewer's follow request.

Mentions use the registered ASCII username grammar (3–50 letters, digits, dots, or underscores) after `@`; duplicate mentions resolve once and unknown, inactive, unverified, and self mentions do not create associations. Existing recipients are not notified again when unrelated post content changes.

`POST /api/posts/media` consumes multipart fields `content` (optional, max 5,000 chars), `visibility` (optional, defaults to `PUBLIC`), and repeated `files` fields (up to four, preserving upload order). Each image is signature-checked and limited to 10 MB; each video is signature-checked and limited to 25 MB, with no more than one video per post. The request body limit is 56 MB. Existing JSON post creation remains supported; its `imageUrl` is persisted as the first `IMAGE` media row. `PostResponse.media` is the canonical ordered media list; `imageUrl` remains for older clients.

When an account changes from private to public, outstanding follow requests are accepted transactionally and requesters receive acceptance notifications. CORS and refresh-cookie Origin checks use the same exact configured origin list; set `CORS_ALLOWED_ORIGINS` as a comma-separated list when it differs from the profile default.

Hashtags are extracted from post text, normalized to NFC and lowercase, and limited to 30 distinct tags per post (1–50 Unicode letters, marks, numbers, or underscores each). `GET /api/posts/hashtags/{hashtag}` returns a paginated visibility-filtered feed; the path value may include an encoded leading `#`.

Stories require text, an image/video, or both. They can be created in one authenticated `multipart/form-data` request to `POST /api/stories`, with text fields `content` and `visibility` and optional file field `file`; the server validates the media signature, detects `IMAGE`/`VIDEO`, uploads it, and persists the URL. Existing JSON clients can still send `mediaUrl` and optional `mediaType`; the two formats must not send both a file and URL. The standalone upload endpoints remain available. Images are capped at 10 MB; MP4/MOV/WebM videos are capped at 25 MB. Stories expire 24 hours after creation, are filtered out after expiry, and support `PUBLIC`, `FRIENDS`, or `PRIVATE` visibility. The author can list viewers; the same viewer only counts once per story. Expired metadata/media cleanup is not yet implemented.

Example multipart request:

```sh
curl -X POST http://localhost:8080/api/stories \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -F "content=Weekend trip" \
  -F "visibility=PUBLIC" \
  -F "file=@./story.mp4;type=video/mp4"
```

`GET` list routes use Spring `Pageable` query parameters: `page` (zero-based, default 0), `size` (default 20, capped at 50), and optional `sort` supported by Spring Data. Standalone upload routes expect multipart field `file`; post multipart creation expects repeated `files` fields and Story multipart creation expects optional `file`.

## Error Mapping

| Condition | Status |
|---|---|
| DTO validation / malformed JSON / parameter conversion | 400 |
| Invalid credentials or invalid/missing refresh token | 401 |
| Authenticated user lacks access / untrusted browser origin | 403 |
| Unique/data-integrity conflict | 409 |
| Upload exceeds configured request size | 413 |
| Unexpected server failure | 500 with generic client message; details are logged server-side |

## Contract Gaps

- Workbook paths use `/api/v1`; implementation plan and code use `/api`.
- Workbook request/response examples are not consistently normalized; retain exact controller behavior as the runtime contract until sheets are reconciled.
- The older API workbook describes refresh data in a request body and locates sessions at `/api/v1/account/sessions`. The runtime contract uses an HttpOnly refresh cookie and session routes under `/api/auth/sessions`; reconcile the workbook separately.
- The API workbook describes many features without matching controllers. See [Gap Analysis](GapAnalysis.md).
