# Backend Data Model

## Current Flyway Schema

`V1__create_minisocial_schema.sql` creates the initial v1 tables. V2 hashes auth tokens, V3 supports multi-device refresh sessions, V4 adds post visibility/comment replies, V5 adds directional follows, V6 adds normalized hashtags, V7 adds stories/views, V8 adds private profiles/follow requests, V9 tracks edited posts, V10 adds a profile cover URL, V11 adds admin user-action audit records, V12 adds comment reports plus reviewer metadata, V13 indexes audit actor/action timelines, V14 adds a story media type, V15 records self-service account deactivation, V16 adds one-to-one messaging, V17 adds message media attachments, V18 adds per-user conversation preferences, V19 stores resolved post mentions, V20 adds ordered post media with an image backfill, V21 adds reply references, V22 adds typed message reactions, V23 adds typed reactions to existing post likes, V24 adds report assignment to admins, V25 adds per-user notification preferences, V26 adds optional post-feeling text, and V27 adds Google/Facebook OAuth identity associations. JPA entities currently cover these 27 tables:

| Table | Entity | Main role/relationships |
|---|---|---|
| `users` | `User` | Credentials, profile fields and image URLs, role, active/verified flags, private-profile state |
| `oauth_identities` | `OAuthIdentity` | Unique provider subject mapped to one user; stores provider email snapshot but no provider access token |
| `posts` | `Post` | Author, content, optional short feeling, image URL, visibility, shared-post self-reference, soft-delete flag |
| `post_media` | `PostMedia` | Ordered image/video URL and type for each post; unique position within a post |
| `hashtags` | `Hashtag` | Unique normalized hashtag name |
| `post_hashtags` | `PostHashtag` | Unique post/hashtag association |
| `post_mentions` | `PostMention` | Unique post/user association resolved from `@username`; used for response metadata and mention notifications |
| `stories` | `Story` | Text/image/video URL and media type, author, visibility, 24-hour expiry, soft deletion |
| `story_views` | `StoryView` | Unique viewer per story and first-view timestamp |
| `comments` | `Comment` | Post + author, optional root parent, content, soft-delete flag |
| `post_likes` | `PostLike` | Unique user/post reaction; V23 backfills existing likes as `LIKE` |
| `post_saves` | `PostSave` | Unique user/post save |
| `friendships` | `Friendship` | Requester/addressee and pending/accepted status |
| `follows` | `Follow` | Directional follower/followee relationship with pending/accepted state; independent of friendship |
| `user_blocks` | `UserBlock` | Directional block relationship |
| `notifications` | `Notification` | Recipient, optional sender/post, type, read state |
| `notification_preferences` | `NotificationPreference` | Per-user social/message notification switches; admin warnings remain enabled |
| `reports` | `Report` | Reporter, exactly one post/comment target, reason, pending/resolved/dismissed state, assignee/time, reviewer/time/note |
| `refresh_tokens` | `RefreshToken` | Multiple token-history rows per user/device session; token hash, expiry, revocation and rotation history |
| `password_reset_tokens` | `PasswordResetToken` | Hashed, expiring reset token |
| `email_verification_tokens` | `EmailVerificationToken` | Hashed OTP, expiry, attempt count |
| `admin_audit_logs` | `AdminAuditLog` | Admin actor, target user, action, reason, and timestamp |
| `user_account_events` | `UserAccountEvent` | User account state events such as self-deactivation |
| `conversations` | `Conversation` | Canonical low/high user pair, unique per pair, with last-message time |
| `conversation_participants` | `ConversationParticipant` | Conversation membership, last-read timestamp, private contact nickname, and hide state; unique per user/conversation |
| `direct_messages` | `DirectMessage` | Sender, conversation, optional text, optional image/video URL and type, creation time |
| `direct_message_reactions` | `DirectMessageReaction` | Unique message/user reaction with a constrained reaction type |

## Migration Rules

- `ddl-auto: validate`; Flyway is the only schema-evolution mechanism.
- V1 creates missing v1 tables and supports Flyway baselining, but it does not transform arbitrary pre-existing table definitions because it uses `CREATE TABLE IF NOT EXISTS`.
- V2 clears prior refresh/reset/verification tokens, then renames raw-token columns to hash columns and adds OTP attempts. Existing users/content are retained, but old sessions/links are invalidated.
- V3 removes the single-session-per-user constraint, backfills session IDs, and records revocation/rotation history.
- V4 makes existing posts `PUBLIC` and adds an optional self-reference from replies to root comments.
- V5 adds independent one-way follow relationships with unique follower/followee pairs; blocking removes follows in both directions.
- V6 adds normalized hashtag records and unique post/hashtag associations; post text remains the source and associations are synchronized on create/edit.
- V7 adds expiring stories and unique story/viewer records; expired stories are hidden by queries but are not physically cleaned up yet.
- V8 adds private-profile state; existing follows migrate as `ACCEPTED`, new follows to private profiles start `PENDING`, and notification type storage is widened for request events.
- V9 adds `posts.is_edited` with a false default for existing posts; content or visibility changes set it true.
- V10 adds nullable `users.cover_url`; existing profile rows remain valid without a cover image.
- V11 adds indexed audit records for admin suspension, activation, and warning actions; actor/target users are retained through restrictive foreign keys.
- V12 allows a report to target either one post or one comment, adds a unique reporter/target constraint and a target check, and records the reviewing admin, review time, note, and dismissed state.
- V13 adds composite indexes used by actor/action audit-history filters.
- V14 adds nullable `stories.media_type` and backfills existing media URLs as `IMAGE`; text-only stories remain null.
- V15 adds a retained account-event record for self-deactivation; reactivation remains an admin action and does not erase the event.
- V16 adds a canonical two-user conversation, participant/read marker rows, and text messages. Account deletion is restricted by foreign keys; existing account deactivation hides the conversation through runtime filters. This migration does not add attachments, per-message receipts/reactions, or calls.
- V17 allows text-only, media-only, or combined message content and adds an optional media URL/type pair. A check constraint prevents empty messages and incomplete media metadata; accepted media is uploaded to Cloudinary before the message row is written.
- V18 adds a per-user contact nickname and hidden timestamp. Hiding affects only the current participant and a new message clears both participants' hidden state so the conversation returns to active lists.
- V19 adds normalized user/post mention associations with a unique pair and a user timeline index. Mentioned users are resolved from current post text; edits replace associations and notify only newly mentioned users who can view the post.
- V20 adds ordered post media rows, backfills legacy `posts.image_url` values as the first image, and keeps `image_url` as a compatibility field. New media posts accept up to four files and one video; video transcoding and Cloudinary cleanup are not included.
- V21 adds a nullable self-reference for message replies; runtime checks ensure the quoted message belongs to the same visible conversation.
- V22 adds one reaction per user/message with `LIKE`, `LOVE`, `LAUGH`, `SURPRISED`, `SAD`, and `ANGRY` types. Responses include aggregate counts and the requesting user's reaction.
- V23 adds a constrained `reaction_type` to `post_likes`, defaults existing rows to `LIKE`, and indexes post/type for aggregated reaction counts. The one-user/post uniqueness rule and existing like routes remain intact.
- V24 adds nullable `assigned_to`/`assigned_at` columns and a user FK/index to the existing reports table. Assignment/reassignment is limited to active admins and pending reports; sending a null assignee returns a report to the unassigned queue. All assignment changes are audited.
- V25 adds one preference row per user with social and message notification switches. Missing rows mean both categories are enabled; admin warnings are always retained. This controls creation of new in-app notification rows only and does not imply email/push delivery.
- V26 adds nullable `posts.feeling` text (80 characters maximum) for author-supplied mood/context. Create/update APIs trim it; blank update values clear it, and changes participate in the post edited marker.
- V27 adds `oauth_identities`, unique by provider/subject and user/provider. OAuth provider subjects are the stable identity keys; Google verified email may link a local account, while Facebook email is stored only as a provider snapshot and cannot auto-link an existing local account.
- New schema work should use additive Flyway migrations; do not edit an applied migration.
- If a local legacy schema differs from v1 columns, back it up and add an explicit forward migration before starting the app.

## Relationship Summary

- One user owns many posts/comments and may have multiple device sessions plus expiring reset/verification records.
- Posts reference an author and optionally a shared source post; posts have ordered media, comments, likes, saves, reports, normalized hashtag associations, and normalized mention associations. Reports point to exactly one post or comment, may be assigned to one admin, and retain review metadata. Stories reference an author and expire after 24 hours; one viewer row is allowed per story.
- Friendships, follows, and blocks are separate user-to-user records. Follow requests use follow-row state; accepted follows gate private content while post/story visibility remains an additional rule.
- Notifications belong to a recipient and may reference a sender/post; optional preference rows control future social/message notification creation, while admin warnings are not suppressible.
- Deactivation sets `users.is_active=false`, revokes active sessions, hides user-authored posts/stories/comments from user-facing reads, and records an account event. It retains account/content rows so an admin can reactivate the account.

## Difference From the Target Workbook

The database design workbook describes 51 relations and a more normalized model. Current v1 combines user profile/auth data in `users`, stores image URLs directly, represents social connections as `friendships` plus basic `follows`, and stores post reactions in the legacy `post_likes` table. It still lacks generalized media/story assets, group chat/call tables, registered notification devices and delivery state, system-wide audit logs (only admin user-action audit is present), and dynamic permissions. These gaps are inventoried in [Gap Analysis](GapAnalysis.md); do not infer target tables from the current JPA entities.
