# Security Policy

CampusResearchX handles identity, grant, funding, document, and audit data. Security issues are treated as high priority. This document describes supported versions, responsible disclosure, secrets handling, JWT and refresh-token expectations, dependency updates, and production hardening.

## Supported versions

| Version | Supported |
| --- | --- |
| 1.0.x | Yes |
| < 1.0 | No |

Security fixes are applied to the latest supported release line on `main`. Older branches may not receive fixes.

## Responsible disclosure

Please do not create a public GitHub issue, pull request, or discussion for a suspected vulnerability.

1. Use GitHub's private vulnerability reporting for this repository (Security tab, then Report a vulnerability) where available.
2. If private reporting is not available, contact the repository maintainers through a private channel listed in the repository profile.
3. Include a clear description, affected component and version, reproduction steps or proof of concept, impact assessment, and any suggested remediation.
4. Allow maintainers reasonable time to investigate and prepare a fix before any public disclosure.
5. Do not access, modify, or exfiltrate data that does not belong to you. Use synthetic test data and stop testing once you have demonstrated the issue.

Response targets:

- Initial acknowledgement: within 3 business days.
- Triage and severity assessment: within 7 business days.
- Fix or mitigation plan for confirmed high-severity issues: as soon as practical, with coordinated disclosure after a patch is available.

## Secrets policy

- Never commit `.env` files, JWT secrets, database passwords, API keys, private keys, certificates, or production credentials.
- Commit only `.env.example` with clearly fake placeholder values.
- Store runtime secrets in the deployment platform's secret manager or environment injection mechanism.
- Use different secrets for development, staging, and production.
- Rotate a secret immediately if it may have been exposed, then invalidate dependent sessions and credentials.
- Do not print secrets in logs, error responses, CI output, or diagnostic dumps.
- Restrict repository, CI, and deployment access using least privilege and require multi-factor authentication for maintainers.

## JWT and refresh-token handling

- Use HS256 with a randomly generated `JWT_SECRET` of at least 64 bytes. Generate a new secret per environment.
- Keep access tokens short-lived (`JWT_ACCESS_MINUTES`, default 15 minutes).
- Keep refresh tokens limited (`JWT_REFRESH_DAYS`, default 7 days) and store only a hash in the database.
- Rotate refresh tokens on every successful refresh and revoke the previous token.
- Revoke refresh tokens on logout, password change, account lock, or suspected compromise.
- Serve the API over HTTPS only. Never send tokens over plaintext HTTP in production.
- Do not put tokens in URLs, query strings, referrer headers, or application logs.
- Treat browser token storage as sensitive. Prevent XSS through strict output encoding, a restrictive Content Security Policy, and dependency hygiene.
- Return generic authentication errors so token validity and account state are not disclosed.
- Apply rate limiting and lockout controls to login, refresh, registration, and password-change endpoints at the reverse proxy or application layer.

## Dependency updates

- Keep Java, Node.js, Spring Boot, React, Vite, and all direct dependencies on supported versions.
- Review automated dependency pull requests (Dependabot, Renovate, or equivalent) promptly.
- Run `npm audit --audit-level=high` and Maven dependency analysis regularly. CI runs the npm audit as a non-blocking signal; review and remediate high-severity findings before release.
- Prefer pinned, reproducible lock files (`package-lock.json`, Maven wrapper) and review lock file changes.
- Remove unused dependencies and avoid packages with no active maintenance.
- Rebuild and redeploy after security patches; do not assume a transitive dependency is safe because it is not directly imported.

## Production hardening checklist

- [ ] Change or remove all seeded accounts and set unique strong passwords.
- [ ] Set a unique, random `JWT_SECRET` of at least 64 bytes and store it in a secret manager.
- [ ] Run with `SPRING_PROFILES_ACTIVE=postgres` and do not enable local or dev seeding profiles.
- [ ] Use HTTPS/TLS end to end and redirect HTTP to HTTPS at the edge.
- [ ] Restrict `CORS_ALLOWED_ORIGINS` to the exact frontend origins. Do not use wildcards with credentials.
- [ ] Disable the H2 console and restrict or disable Swagger UI and OpenAPI docs in production.
- [ ] Set `DDL_AUTO=validate` after the schema is managed by migrations or a controlled DBA process.
- [ ] Use a dedicated, least-privilege database user with a strong password.
- [ ] Restrict network access to the database, Redis, and management endpoints.
- [ ] Configure backups for PostgreSQL and the document storage path, and test restores.
- [ ] Protect `DOCUMENT_STORAGE_PATH` with least-privilege filesystem permissions and malware scanning where required.
- [ ] Enable Redis authentication and TLS when Redis is reachable over a network.
- [ ] Add rate limiting, request size limits, and timeouts at the reverse proxy.
- [ ] Set security headers (HSTS, CSP, X-Content-Type-Options, Referrer-Policy, frame restrictions).
- [ ] Run the application as a non-root user with a read-only filesystem where possible.
- [ ] Centralize logs and alerts for authentication failures, authorization denials, audit events, and errors.
- [ ] Keep the host, runtime, and dependencies patched and monitored.
- [ ] Review audit logs and access to funding, document, and user-administration features.
- [ ] Document an incident response and credential rotation procedure.

## Reporting a security issue

Use the private reporting channel described in [Responsible disclosure](#responsible-disclosure). Do not include exploit details in public channels.
