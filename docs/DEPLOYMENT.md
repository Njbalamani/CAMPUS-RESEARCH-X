# CampusResearchX Deployment Guide

Operational guide for running CampusResearchX locally with H2 and in production with PostgreSQL.

## Prerequisites

- Java 21 (`java -version`)
- Node.js 20 and npm for building the frontend
- PostgreSQL 16 for production
- Redis only when using the optional cache profile
- A reverse proxy such as Nginx or a managed load balancer for TLS termination

## Local run with H2

The default `local` profile uses in-memory H2 in PostgreSQL compatibility mode and seeds synthetic demonstration data.

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The API starts at `http://localhost:8080/api`. The H2 console is at `http://localhost:8080/h2-console` with JDBC URL `jdbc:h2:mem:campusresearchx`, user `sa`, and an empty password.

Run the frontend in a second terminal:

```powershell
cd frontend
Copy-Item .env.example .env
npm ci
npm run dev
```

The frontend runs at `http://localhost:5173` and calls `http://localhost:8080/api` by default. Override `VITE_API_URL` in `frontend/.env` when needed.

To start both applications in separate PowerShell windows:

```powershell
.\scripts\dev.ps1
```

H2 data is in memory and is lost when the backend stops. Use PostgreSQL for persistent environments.

## PostgreSQL production run

1. Create the database and a dedicated least-privilege user:

```sql
CREATE USER campusresearchx WITH PASSWORD '<strong-random-password>';
CREATE DATABASE campusresearchx OWNER campusresearchx;
```

2. Provide production configuration through environment variables or your platform's secret manager. Do not commit a real `.env` file.

```powershell
$env:SPRING_PROFILES_ACTIVE = "postgres"
$env:SERVER_PORT = "8080"
$env:DATABASE_URL = "jdbc:postgresql://db.internal:5432/campusresearchx"
$env:DATABASE_USERNAME = "campusresearchx"
$env:DATABASE_PASSWORD = "<strong-random-password>"
$env:DDL_AUTO = "validate"
$env:JWT_SECRET = "<64-byte-random-secret>"
$env:JWT_ACCESS_MINUTES = "15"
$env:JWT_REFRESH_DAYS = "7"
$env:CORS_ALLOWED_ORIGINS = "https://research.example.edu"
$env:DOCUMENT_STORAGE_PATH = "/var/lib/campusresearchx/uploads"
$env:DOCUMENT_MAX_VERSIONS = "20"
```

3. Build and run:

```powershell
cd backend
.\mvnw.cmd clean package -DskipTests
java -jar target\campusresearchx-backend-1.0.0.jar
```

The PostgreSQL profile defaults to `ddl-auto=update`. For production, set `DDL_AUTO=validate` after the schema has been created through a controlled migration or DBA process. `database/schema.sql` is a reference schema; verify Hibernate validation against the live database before enabling strict validation.

Do not run the `local` or `dev` profiles in production. The local seed data and demonstration accounts must not be deployed.

## Environment variables

| Variable | Default | Purpose |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `local` | Runtime profiles, for example `postgres` or `postgres,redis` |
| `SERVER_PORT` | `8080` | HTTP port |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/campusresearchx` | PostgreSQL JDBC URL |
| `DATABASE_USERNAME` | `campusresearchx` | Database user |
| `DATABASE_PASSWORD` | `campusresearchx` | Database password |
| `DDL_AUTO` | `update` in PostgreSQL | Hibernate schema mode; use `validate` in production |
| `DB_POOL_SIZE` | `15` | Hikari maximum pool size |
| `JWT_SECRET` | development placeholder | HS256 signing secret, at least 64 bytes |
| `JWT_ACCESS_MINUTES` | `15` | Access-token lifetime in minutes |
| `JWT_REFRESH_DAYS` | `7` | Refresh-token lifetime in days |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Comma-separated allowed browser origins |
| `DOCUMENT_STORAGE_PATH` | `../uploads` | Local document storage directory |
| `DOCUMENT_MAX_VERSIONS` | `20` | Maximum retained versions per document |
| `REDIS_HOST` | `localhost` | Redis host for the optional `redis` profile |
| `REDIS_PORT` | `6379` | Redis port |
| `MILESTONE_LOOKAHEAD_DAYS` | `7` | Reminder lookahead for milestones |
| `PATENT_EXPIRY_LOOKAHEAD_DAYS` | `90` | Reminder lookahead for patent expiry |
| `VITE_API_URL` | `http://localhost:8080/api` | Frontend API base URL, applied at build time |

See the repository `.env.example` for a complete template with placeholder values.

## Generating a JWT secret

Generate a fresh secret for each environment. Never reuse the example secret.

PowerShell:

```powershell
$bytes = New-Object byte[] 64
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[Convert]::ToBase64String($bytes)
```

OpenSSL:

```bash
openssl rand -base64 64
```

Store the output in the platform secret manager and set it as `JWT_SECRET`. Rotating the secret invalidates existing access tokens; plan for reauthentication.

## Reverse proxy and CORS

Terminate TLS at the reverse proxy and forward traffic to the backend. Common requirements:

- Forward `Host`, `X-Forwarded-For`, `X-Forwarded-Proto`, and `X-Forwarded-Host`.
- Allow request bodies up to at least 30 MB for document uploads.
- Set timeouts suitable for uploads and CSV exports.
- Rate limit authentication endpoints.
- Add security headers such as HSTS, Content Security Policy, `X-Content-Type-Options`, and `Referrer-Policy`.
- Keep the backend port private; expose only the proxy.

Nginx example:

```nginx
server {
    listen 443 ssl http2;
    server_name research.example.edu;

    ssl_certificate     /etc/ssl/certs/research.example.edu.pem;
    ssl_certificate_key /etc/ssl/private/research.example.edu.key;

    client_max_body_size 30m;

    location /api/ {
        proxy_pass http://127.0.0.1:8080/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header X-Forwarded-Host $host;
        proxy_read_timeout 120s;
    }

    location /actuator/health {
        proxy_pass http://127.0.0.1:8080/actuator/health;
        proxy_set_header Host $host;
    }

    location / {
        root /var/www/campusresearchx;
        try_files $uri $uri/ /index.html;
    }
}
```

CORS:

- Set `CORS_ALLOWED_ORIGINS` to the exact frontend origin or origins, for example `https://research.example.edu`.
- Do not use `*` with credentialed requests.
- When the frontend and API share the same origin through the proxy, CORS is not required for that origin.
- Include the production origin before deployment; changing it requires a backend restart.

## Health check

```http
GET /actuator/health
```

Use this endpoint for load balancer and container health checks. `health,info,metrics` are exposed by default. Health details are shown only to authorized callers. Restrict actuator endpoints at the proxy if they should not be reachable externally.

## Swagger and OpenAPI

- Swagger UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`

These endpoints are public in the default configuration. In production, restrict them at the reverse proxy, disable springdoc, or require authentication. Do not expose internal-only API documentation publicly unless intended.

## Redis (optional)

Redis is optional. Enable the `redis` profile in addition to the runtime profile:

```powershell
$env:SPRING_PROFILES_ACTIVE = "postgres,redis"
$env:REDIS_HOST = "redis.internal"
$env:REDIS_PORT = "6379"
```

The profile configures a `RedisCacheManager` with a 10-minute default TTL and JSON serialization. Redis health checks are disabled by default because the profile is optional. When Redis is reachable over a network, enable authentication and TLS, restrict network access, and monitor memory and eviction.

## Document storage

Uploaded documents are written to the local filesystem path configured by `DOCUMENT_STORAGE_PATH`. Defaults resolve `../uploads` relative to the backend working directory.

- Use an absolute path in production.
- Mount a persistent volume or shared storage for containers and multi-node deployments.
- Grant the application user read/write access and no broader permissions.
- Back up the storage directory in coordination with database backups.
- Local storage does not replicate automatically. Use a shared volume or an external object store for horizontal scaling.
- Maximum upload size is 25 MB per file and 30 MB per request.
- Retain only the configured `DOCUMENT_MAX_VERSIONS` per document.

## Backups and restore

Back up both the database and the document storage directory. Keep backups encrypted and test restores regularly.

PostgreSQL:

```bash
pg_dump --format=custom --file=campusresearchx-$(date +%Y%m%d).dump campusresearchx
pg_restore --clean --if-exists --dbname=campusresearchx campusresearchx-20261203.dump
```

Documents:

```bash
tar -czf campusresearchx-uploads-$(date +%Y%m%d).tar.gz /var/lib/campusresearchx/uploads
```

Also back up deployment configuration and secret references, but never place secrets in unencrypted backup archives. Define a retention policy that meets institutional requirements.

Restore procedure:

1. Stop the application or put it in maintenance mode.
2. Restore the database and document storage to a consistent point in time.
3. Verify file ownership and permissions.
4. Start the application and check `/actuator/health`.
5. Validate login, document download, and audit log access.

## Production checklist

- Use a unique random `JWT_SECRET` and strong database credentials from a secret manager.
- Set `SPRING_PROFILES_ACTIVE=postgres` and never enable local seeding in production.
- Set `DDL_AUTO=validate` after schema validation.
- Restrict CORS to known origins and serve the API over HTTPS.
- Disable the H2 console and restrict Swagger UI.
- Protect and back up `DOCUMENT_STORAGE_PATH` and PostgreSQL.
- Run behind a reverse proxy with rate limiting and request size limits.
- Monitor health, authentication failures, errors, and audit events.
- Keep the runtime and dependencies patched.
