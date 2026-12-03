# CampusResearchX Architecture

## High-Level Architecture

CampusResearchX is a layered Spring Boot REST API with a React/TypeScript single-page frontend. The backend exposes stateless JWT-protected endpoints under `/api`, persists operational data in PostgreSQL (or H2 locally), optionally caches in Redis, stores uploaded files on a local filesystem path, and records audit and notification activity.

```mermaid
flowchart TB
    subgraph Client["Client Tier"]
        UI["React 18 + TypeScript SPA<br/>(Vite dev server :5173)"]
        Router["React Router + Auth Context"]
        APIClient["API Client<br/>VITE_API_URL = http://localhost:8080/api"]
        UI --> Router
        Router --> APIClient
    end

    subgraph Edge["Security Edge"]
        JWT["JWT Authentication Filter<br/>Bearer access token"]
        CORS["CORS Configuration<br/>CORS_ALLOWED_ORIGINS"]
        SEC["Spring Security<br/>stateless, method-level roles"]
        JWT --> SEC
        CORS --> SEC
    end

    APIClient -->|"HTTPS / JSON"| JWT

    subgraph API["Spring Boot Application :8080"]
        direction TB
        Controllers["Controllers<br/>@RestController /api/**"]
        Services["Services<br/>business rules, transactions"]
        Repos["Repositories<br/>Spring Data JPA"]
        Entities["JPA Entities<br/>Hibernate mappings"]
        Mappers["DTOs and validation"]
        Scheduler["Scheduled Notifications<br/>NotificationScheduler"]
        Audit["Audit Logging<br/>AuditService + AOP"]
        Docs["Document Service<br/>local filesystem store"]
        Cache["Cache Abstraction<br/>simple or Redis"]

        Controllers --> Mappers
        Mappers --> Services
        Services --> Repos
        Services --> Audit
        Services --> Docs
        Services --> Cache
        Repos --> Entities
        Scheduler --> Services
    end

    SEC --> Controllers

    subgraph Data["Data Tier"]
        PG[("PostgreSQL 16<br/>primary operational store")]
        H2[("H2 in-memory<br/>local/test profiles")]
        Redis[("Redis<br/>optional redis profile cache")]
        Files[("Local document store<br/>DOCUMENT_STORAGE_PATH")]
    end

    Entities -->|"JPA / Hibernate<br/>ddl-auto"| PG
    Entities -->|"JPA / Hibernate"| H2
    Cache -->|"cache TTL 10 min"| Redis
    Docs -->|"read/write files"| Files
    Repos -->|"metadata"| PG

    subgraph Observability["Operations"]
        Actuator["Actuator<br/>/actuator/health, info, metrics"]
        Swagger["Springdoc OpenAPI<br/>/swagger-ui.html, /v3/api-docs"]
    end
    API --> Actuator
    API --> Swagger
```

## Package Structure

```
com.campusresearchx.crx
├── CampusResearchXApplication.java    Spring Boot entry point
├── analytics/                          Dashboard metrics and aggregations
│   ├── AnalyticsController.java
│   ├── AnalyticsDtos.java
│   └── AnalyticsService.java
├── audit/                              Cross-cutting audit trail
│   ├── AuditController.java
│   ├── AuditLog.java
│   ├── AuditLogRepository.java
│   └── AuditService.java
├── auth/                               JWT, login, refresh, principal
│   ├── AuthController.java
│   ├── AuthDtos.java
│   ├── AuthService.java
│   ├── CustomUserDetailsService.java
│   ├── JwtAuthenticationFilter.java
│   ├── JwtService.java
│   ├── RefreshToken.java
│   ├── RefreshTokenRepository.java
│   └── UserPrincipal.java
├── budgets/                            Project budgets and allocations
├── collaborations/                     Collaboration groups, members, activities
├── common/                             Base entity, enums, exceptions, error handler
│   ├── BaseEntity.java
│   ├── DomainEnums.java
│   ├── GlobalExceptionHandler.java
│   └── ... exceptions
├── config/                             Security, CORS, OpenAPI, Redis, seeding
│   ├── DataSeeder.java                 local/dev synthetic data
│   ├── OpenApiConfig.java
│   ├── RedisConfig.java                @Profile("redis")
│   ├── SecurityConfig.java
│   └── ...
├── departments/                        Academic departments
├── documents/                          File upload, versioning, document audit
├── funding/                            Disbursements and expenses
├── grants/                             Opportunities, applications, history
├── milestones/                         Milestones and reviews
├── notifications/                      In-app notifications and scheduler
├── patents/                            Innovations, patents, inventors
├── projects/                           Projects, members, approvals
├── publications/                       Publications, authors, history
├── researchers/                        Researcher profiles, qualifications, experience
└── users/                              Users, roles, role seeding
```

Each feature package follows the same convention:

- `*Controller` — HTTP endpoints, request mapping, role checks
- `*Service` — business rules, workflow transitions, transactions
- `*Repository` — Spring Data JPA persistence interfaces
- Entity classes — Hibernate mappings (many use public fields and `BaseEntity`)
- `*Dtos` — request/response records and validation annotations

## Request Flow

1. The browser SPA runs at `http://localhost:5173` and reads `VITE_API_URL` (default `http://localhost:8080/api`).
2. The client sends JSON requests with `Authorization: Bearer <accessToken>` after login at `/api/auth/login`.
3. `JwtAuthenticationFilter` validates the token, loads the user via `CustomUserDetailsService`, and populates the security context.
4. CORS is applied from `CORS_ALLOWED_ORIGINS`. Spring Security enforces stateless access and method-level roles (`@EnableMethodSecurity`).
5. A `@RestController` validates the request DTO and delegates to a service.
6. The service applies business rules, emits audit records through `AuditService`, and reads/writes via Spring Data repositories.
7. Hibernate translates entity operations to SQL against PostgreSQL (or H2 locally).
8. Optional caching uses the Spring Cache abstraction; the `redis` profile replaces simple caching with `RedisCacheManager` (10-minute TTL).
9. Document uploads are written to the local path from `DOCUMENT_STORAGE_PATH`; metadata and an audit trail are persisted in `documents` and `document_audit`.
10. `NotificationScheduler` periodically evaluates milestone and patent-expiry lookaheads and creates notifications.
11. Responses are serialized to JSON; `GlobalExceptionHandler` maps domain exceptions to consistent HTTP error payloads.

## Authentication and Authorization

- `POST /api/auth/login` returns a short-lived access token and a rotating refresh token.
- Access tokens default to 15 minutes (`JWT_ACCESS_MINUTES`); refresh tokens default to 7 days (`JWT_REFRESH_DAYS`).
- Refresh tokens are stored hashed (`refresh_tokens.token_hash`) and can be revoked.
- Roles: `SUPER_ADMIN`, `RESEARCH_DIRECTOR`, `RESEARCH_COORDINATOR`, `FACULTY_RESEARCHER`, `PRINCIPAL_INVESTIGATOR`, `FINANCE_OFFICER`, `EXTERNAL_RESEARCH_COLLABORATOR`.
- Public endpoints: `/api/auth/login`, `/api/auth/register`, `/api/auth/refresh`, Swagger, `/actuator/health`, `/actuator/info`, `/h2-console/**`.

## Data and Profiles

| Profile | Datastore | DDL | Seeding | Cache |
| --- | --- | --- | --- | --- |
| `local` (default) | H2 in-memory, PostgreSQL mode | `create-drop` | Yes (`DataSeeder`) | Simple |
| `test` | H2 in-memory | `create-drop` | No | None |
| `postgres` | PostgreSQL 16 | `update` (configurable via `DDL_AUTO`) | No (unless combined with `local`/`dev`) | Simple |
| `redis` (add-on) | Uses active datastore | Inherited | Inherited | Redis |

## Design Notes

- Stateless API: no server-side HTTP sessions; JWT carries identity.
- Hibernate uses UTC JDBC time zone and ISO-8601 JSON date serialization.
- Monetary values use `numeric(19,2)` / `BigDecimal`.
- Enumerations are persisted as strings for readability and schema stability.
- Audit records are written for important state transitions and document actions.
- Local document storage is suitable for single-node deployments; use shared storage for horizontal scaling.
- `database/schema.sql` is a standalone reference schema and is not applied automatically.
