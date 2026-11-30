# MiniSocial Backend Knowledge Base

## Status

The Spring Boot backend implements an expanding v1 subset: password and Google/Facebook OAuth authentication/device sessions, users with private-profile follow requests, cover images and password-confirmed deactivation, posts with ordered image/video media, visibility, hashtags, edit markers, username mentions, and typed reactions, 24-hour text/image/video stories with views, comments/replies/reporting, friendships/follows/blocks, in-app notifications, one-to-one text/image/video messaging with replies, reactions, read receipts, ephemeral typing indicators, per-user hide/nicknames over REST and STOMP, an admin dashboard with daily/monthly activity, admin user controls/audit, post/comment report review, and image/video upload. The FE now uses the HttpOnly refresh-cookie contract and in-memory access-token state; browser QA and optional OAuth provider QA remain. The current runtime still implements only part of the product backlog and is materially smaller than the two design workbooks.

Unit tests cover Auth cookies/sessions and password recovery, OAuth provider configuration/identity/email safeguards/callbacks, private-profile rules, content/media validation, direct-message access and realtime delivery, notifications, CORS, admin actions, and reports. Full `mvn --batch-mode --no-transfer-progress -DforkCount=0 verify` passed on 2026-11-27 after V27/OAuth hardening: 119 tests, 116 passed, 0 failures/errors, and 3 opt-in MySQL integration tests skipped because `RUN_DB_INTEGRATION` was not enabled. On this Windows host, Maven tests require the cached Byte Buddy agent in `JAVA_TOOL_OPTIONS`. The DB tests are gated on `RUN_DB_INTEGRATION=true` and are configured to run in CI against clean MySQL. No migration was applied to the user's database; V3–V27 and the Docker image still need a successful hosted CI run and manual provider callback/Postman/browser verification. Earlier v1 API flows do not verify these latest changes.

## Code Map

| Area | Source | Responsibility |
|---|---|---|
| Application/configuration | `BE/src/main/java/com/minisocial/MinisocialApplication.java`, `config/` | Spring Boot, CORS, security, pagination, async email, Cloudinary, WebSocket/STOMP |
| HTTP API | `BE/src/main/java/com/minisocial/controller/` | REST routes and request/response envelopes |
| Business logic | `BE/src/main/java/com/minisocial/service/` | Transactions, authorization checks, feature behavior |
| Persistence | `BE/src/main/java/com/minisocial/entity/`, `repository/` | JPA model and queries |
| API DTOs | `BE/src/main/java/com/minisocial/dto/` | Validated requests and response projections |
| JWT/security | `BE/src/main/java/com/minisocial/security/`, `util/` | Bearer access-token validation, refresh-cookie handling, token hashing |
| Database history | `BE/src/main/resources/db/migration/` | Flyway-owned MySQL schema changes |
| Runtime configuration | `BE/src/main/resources/application*.yml` | Defaults and `dev`/`prod` profiles |

## Related Documents

- [Architecture](Architecture.md)
- [API contract](API.md)
- [Data model](DataModel.md)
- [Security and non-functional notes](Security.md)
- [Local operations](Operations.md)
- [Delivery and CI/CD readiness](Delivery.md)
- [Testing strategy and verification status](TestingStrategy.md)
- [Gap analysis against design inputs](GapAnalysis.md)
- [Work tracking and implementation plan](WorkTracking.md)
- [Project documentation index](../DOC_INDEX.md)

## Source Priority

1. Explicit user decisions (currently: refresh token in an HttpOnly cookie).
2. The broader database/API workbooks as the intended target model.
3. Current code and the smaller `implementation_plan.md` as the existing v1 implementation baseline.

Do not describe a target workbook feature as implemented until a controller, service, persistence model, and migration exist.
