# Backend Delivery and CI/CD Readiness

## Current CI

`.github/workflows/be-ci.yml` runs on BE/backend-doc/Compose changes for pushes to `main`/`master`, pull requests, and manual `workflow_dispatch`. It:

1. Checks out the repo and installs Java 21 with Maven caching.
2. Starts an isolated MySQL 8.4 service in the hosted runner.
3. Runs `mvn --batch-mode --no-transfer-progress verify` with `RUN_DB_INTEGRATION=true`. The integration context applies Flyway V1–V27, validates the Hibernate schema and Spring Data query definitions, executes notification preference upsert, report assignment, dashboard/audit, messaging, mention, post-media, reply, reaction, and OAuth identity schema checks plus conversation visibility, unread-count, active-session, latest-message, read-watermark, mention-resolution, media, post-reaction aggregate, and message-reaction aggregate queries.
4. Uploads Surefire/Failsafe XML reports for seven days even if verification fails, when reports exist.
5. Builds the BE Docker image without pushing it to a registry.
6. Runs the image with the `prod` profile against the same job-scoped MySQL and waits for `/actuator/health/readiness` plus Docker's `healthy` state; cleanup runs even if the smoke test fails.

Unit tests can run locally with `cd BE; mvn test`. Database migration verification is opt-in locally and requires explicit `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`; there is no localhost fallback. Start a disposable MySQL instance, point `DB_URL` at it, and set `RUN_DB_INTEGRATION=true` before enabling it.

The local Docker daemon is currently unavailable, so the image build and MySQL integration tests cannot be reproduced on this machine. `docker compose config --quiet` succeeds, confirming the Compose file parses. Local Maven verification after OAuth hardening previously passed: 119 tests, 116 passed, no failures/errors, and 3 opt-in MySQL integration tests skipped. The repository owner reports BE Actions runs are failing, but their run URL/logs are not present in this workspace, so the failed step is not identified. See [Testing Strategy](TestingStrategy.md) for local verification results.

## Container Runtime

- `BE/Dockerfile` uses a multi-stage Java 21 build, runs the application as a non-root user, and includes a readiness health check.
- Actuator exposes only health endpoints; readiness checks the database and liveness remains independent of MySQL.
- The optional Compose BE service uses the `dev` profile and is for local demonstration only. It is not a production deployment recipe.
- The workflow builds an image but does not publish it. No registry or host provider is configured.

## CI Status vs CD Status

**CI is not yet proven green.** The repository owner reports hosted BE Actions runs fail, but the exact failed step has not been reviewed. A successful run must pass V1–V27 MySQL migration/context tests, image build, and readiness smoke test before CI is treated as verified. The workflow and Compose configuration parse; the local Docker daemon is currently unreachable, while GitHub-hosted runners provide their own daemon. See [Testing Strategy](TestingStrategy.md). The workflow builds and smoke-tests an image but does not publish it or deploy it.

Before relying on CI for merges:

- Push the workflow to GitHub and run `BE CI` once with `workflow_dispatch`; review the MySQL integration results, image build, readiness smoke test, and uploaded reports.
- In repository settings, require the `verify` job for protected-branch merges after its first successful run. This setting cannot be enforced by a workflow file alone.
- Keep this workflow free of deployment credentials. Its database and JWT values are disposable CI-only values, and the job does not publish an image.

**CD is not ready to deploy.** The repository does not identify the target host, container registry, domain/TLS termination, managed MySQL, environment/secret store, deployment health policy, or rollback strategy. A safe CD pipeline depends on those choices and should deploy to staging before production.

CD prerequisites to settle are: hosting provider and deployment topology; registry and immutable image tag policy; staging hostname/TLS and FE/BE cookie-domain relationship; managed MySQL, backup/restore test, and migration policy; provider-managed secrets; readiness/rollback behavior; and whether the service will run multiple instances. Until these are selected, only the build-and-smoke-test portion should run automatically.

Before production deployment, provision these secrets through the selected platform: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (random and at least 32 bytes), `FRONTEND_URL`, SMTP/Resend credentials, `MAIL_FROM`, and all three Cloudinary credentials. The current `prod` profile requires Cloudinary values at startup, and uploads also depend on them. If OAuth is enabled, provision Google/Facebook client IDs and secrets and set `OAUTH_REDIRECT_BASE_URL`, `OAUTH_CALLBACK_URL`, and the selected `FACEBOOK_GRAPH_VERSION`; register both provider callback URLs exactly. Both OAuth redirect origins must use HTTPS under `prod`. Configure `CORS_ALLOWED_ORIGINS` with exact browser origins when more than one is needed; production otherwise allows only `FRONTEND_URL`. Configure `AUTH_REFRESH_COOKIE_SECURE=true` and `SameSite` for the chosen FE/BE domains. Keep Flyway migrations backward compatible across rolling deployment; take a DB backup before first rollout and verify migration status on staging. Before running more than one BE instance, replace the process-local STOMP simple broker and in-memory auth limiter with shared infrastructure.

## First-run checklist

- Push the branch and inspect `.github/workflows/be-ci.yml` results.
- Confirm V1–V27 migration history and Hibernate validation pass against the workflow's disposable MySQL, including OAuth identity FK/unique indexes, post feeling mapping, notification preference upsert, report constraints/assignment FK/index/queries, audit filters/indexes, Story media type, account-event table/index, messaging schema/queries, read-watermark query, ranked friend-suggestion query, post mention schema/queries, post-media backfill/queries, message reply FK, message reactions, and typed post reactions.
- Confirm the Docker build and container smoke test succeed, with `/actuator/health/readiness` reporting UP against MySQL.
- Choose a registry and deployment platform, then add a separate protected deployment workflow only after staging secrets and rollback are configured.
