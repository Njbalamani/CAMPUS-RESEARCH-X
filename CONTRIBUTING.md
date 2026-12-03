# Contributing to CampusResearchX

Thank you for contributing to CampusResearchX. This guide covers the branch strategy, commit conventions, coding standards, local setup, required checks, pull request expectations, and security reporting.

## Branch strategy

- `main` is the protected, releasable branch. All changes reach `main` through pull requests.
- Create short-lived branches from `main` and keep them focused on one change.
- Use descriptive branch names:
  - `feature/<short-description>` for new functionality
  - `fix/<short-description>` for bug fixes
  - `chore/<short-description>` for tooling, dependencies, or maintenance
  - `docs/<short-description>` for documentation-only changes
  - `refactor/<short-description>` for internal restructuring without behavior changes
- Rebase or merge `main` into your branch before requesting review. Do not force-push a branch while it is under active review.
- Delete branches after merge.
- Release versions are tagged from `main` (for example, `v1.0.0`).

## Conventional commits

Use the Conventional Commits format for commit subjects and pull request titles:

```text
<type>(<optional scope>): <short summary>
```

Common types:

| Type | Purpose |
| --- | --- |
| `feat` | New user-facing functionality |
| `fix` | Bug fix |
| `docs` | Documentation only |
| `refactor` | Code change that is not a feature or fix |
| `test` | Tests or test infrastructure |
| `chore` | Build, tooling, dependency, or maintenance work |
| `perf` | Performance improvement |
| `ci` | CI/CD configuration |
| `style` | Formatting or whitespace only |

Examples:

```text
feat(projects): add CSV export for project search results
fix(auth): rotate refresh tokens on every refresh
docs(api): document profile self-service endpoints
ci: cache Maven and npm dependencies
```

Keep the subject in the imperative mood, under 72 characters, and explain the reason for the change in the commit body when it is not obvious.

## Coding standards

### General

- Do not commit secrets, credentials, tokens, private keys, or production data.
- Keep changes focused. Avoid unrelated refactors in a feature or fix pull request.
- Follow the existing package, file, and naming conventions.
- Add or update tests when behavior changes.
- Preserve backwards compatibility unless the change is explicitly breaking and documented.

### Backend (Java 21 / Spring Boot)

- Use Java 21 language features where they improve clarity.
- Follow the existing layered structure: controller, service, repository, DTO, entity.
- Use constructor injection. Do not use field injection.
- Keep controllers thin; put business rules in services.
- Use Bean Validation on request DTOs and return consistent error responses through the global exception handler.
- Apply authorization with `@PreAuthorize` on state-changing endpoints.
- Use transactions for multi-step write operations.
- Never log secrets, passwords, raw tokens, or full request bodies containing sensitive data.
- Add unit or integration tests with the `test` profile.

### Frontend (React / TypeScript / Vite)

- Use TypeScript and keep strict typing. Avoid `any`; prefer explicit types or `unknown` with narrowing.
- Use functional components and hooks. Follow the existing component, page, context, and service organization.
- Route all HTTP calls through the shared API client and resource helpers.
- Keep state local unless it must be shared through a context.
- Reuse existing UI components and formatting utilities.
- Run `npm run typecheck` before opening a pull request.
- Do not hardcode API URLs, credentials, or environment-specific values; use Vite environment variables.

### Documentation and configuration

- Update `docs/` and `README.md` when behavior, configuration, or operations change.
- Keep environment examples in `.env.example` with placeholder values only.
- Validate JSON files before committing.
- Use the repository `.editorconfig` settings for whitespace and line endings.

## Local setup

Prerequisites:

- Java 21
- Node.js 20 (Node.js 18 or newer is supported locally)
- npm
- PostgreSQL 16 only when using the production-like profile
- Redis only when using the optional `redis` profile

Backend:

```powershell
cd backend
.\mvnw.cmd clean install -DskipTests
.\mvnw.cmd spring-boot:run
```

Frontend:

```powershell
cd frontend
Copy-Item .env.example .env
npm ci
npm run dev
```

Full local checks:

```powershell
.\scripts\test.ps1
```

Running both applications in separate windows:

```powershell
.\scripts\dev.ps1
```

The local profile uses H2 in PostgreSQL compatibility mode and seeds synthetic demonstration data. See `README.md` and `docs/DEPLOYMENT.md` for PostgreSQL and production guidance.

## Required checks

A pull request is ready to merge only when:

- The `CI / Backend (Java 21)` job passes (`./mvnw -q test`).
- The `CI / Frontend (Node 20)` job passes (`npm ci`, `npm run typecheck`, `npm run build`).
- The non-blocking dependency audit has been reviewed for high-severity findings.
- At least one maintainer review is approved.
- No merge conflicts remain with `main`.
- Documentation and tests are updated where required.

## Pull request checklist

- [ ] The change is scoped to a single purpose and linked to an issue when applicable.
- [ ] Conventional commit format is used for the title and commits.
- [ ] Backend tests pass and new behavior has test coverage.
- [ ] Frontend type check and production build pass.
- [ ] API, configuration, or deployment changes are documented.
- [ ] No secrets, real credentials, or production data are included.
- [ ] New endpoints follow existing auth, validation, pagination, and error conventions.
- [ ] Dependencies are justified and audited.
- [ ] The pull request description explains the change, the testing performed, and any rollout or migration notes.
- [ ] Screenshots or recordings are included for user-visible frontend changes.

## Security reporting

Do not report security vulnerabilities through public issues, pull requests, or discussions. Follow the responsible disclosure process in [SECURITY.md](SECURITY.md).
