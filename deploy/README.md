# Full-stack Docker deployment

This production stack runs the React FE, Spring Boot BE, MySQL, and Caddy reverse proxy with Docker Compose. Caddy is the only public service: it obtains HTTPS certificates for `APP_DOMAIN`, serves the FE at `/`, and forwards `/api`, WebSocket `/ws`, and OAuth routes to the BE. MySQL is on the private Compose network and has a named persistent volume. Mailpit is intentionally excluded; production email uses the configured SMTP provider.

## Requirements

- A Linux VPS with a public IPv4 address, at least 2 GB RAM recommended, and Docker Engine plus the Docker Compose plugin.
- A domain or subdomain whose DNS `A` record points to the VPS public IP.
- Inbound TCP ports 80 and 443, and UDP port 443, allowed by the VPS firewall/security group. Port 22 should be restricted to the administrator's IP where possible.
- Resend SMTP credentials and Cloudinary credentials.

This deployment requires a publicly reachable VPS/domain; Docker Compose by itself does not create a public URL. Choose a server size with enough memory for MySQL and the Java process.

## Configure

1. Clone the repository onto the VPS and enter its root directory.
2. Create the private environment file:

   ```sh
   cp .env.production.example .env.production
   chmod 600 .env.production
   ```

3. Edit `.env.production`:
   - Set `APP_DOMAIN` and `PUBLIC_APP_URL` to the same real HTTPS hostname.
   - Generate unique database passwords and a `JWT_SECRET` with at least 32 random bytes.
   - Add the Resend SMTP API key as `SMTP_PASSWORD`; set `MAIL_FROM` to a verified sender.
   - Add Cloudinary credentials.
4. Point the hostname's DNS `A` record to the VPS public IPv4 address. Wait for DNS to resolve before starting Caddy so it can issue the HTTPS certificate.
5. Make sure no other host service is already using ports 80 or 443.

Do not commit `.env.production`. It contains the JWT signing key, database passwords, and third-party service credentials.

## Start

From the repository root:

```sh
docker compose --env-file .env.production -f compose.production.yaml config --quiet
docker compose --env-file .env.production -f compose.production.yaml up --build -d
docker compose --env-file .env.production -f compose.production.yaml ps
```

The only public application URL is `https://<APP_DOMAIN>`. Caddy routes API and WebSocket traffic through that same origin, so the FE uses `/api` and the refresh cookie stays first-party. The BE runs the `prod` profile; Flyway creates the schema in a new MySQL database at first startup.

Check startup and migration output with:

```sh
docker compose --env-file .env.production -f compose.production.yaml logs -f backend
docker compose --env-file .env.production -f compose.production.yaml logs -f caddy
```

The readiness endpoint is intentionally not exposed through the public proxy. The Dockerfile health check uses it internally; check the backend container health instead:

```sh
docker compose --env-file .env.production -f compose.production.yaml ps
```

## Update and data safety

To deploy a later commit, pull it on the VPS and rerun the `up --build -d` command above. The MySQL data volume survives container rebuilds, but it does not protect against VPS loss or accidental volume deletion; configure and periodically verify off-server database backups. Never run `docker compose down -v` on a server with data you need.

The existing backend README notes that migrations V3–V27 have not been validated against a disposable MySQL instance. Use a fresh demo database for the first deployment, review Flyway logs carefully, and do not point this first deployment at valuable existing data.

## Authentication and browser access

The FE and API are served from one HTTPS origin. The deployment sets the refresh cookie to `Secure` and `SameSite=Lax` and configures the BE CORS/Origin allowlist with `PUBLIC_APP_URL`. Keep the FE API base path `/api`; do not use `localhost` in the deployed bundle.
