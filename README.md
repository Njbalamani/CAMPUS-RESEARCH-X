<div align="center">

# CampusResearchX

### Enterprise University Research, Innovation & Grant Management Platform

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=white)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![Vite](https://img.shields.io/badge/Vite-6-646CFF?logo=vite&logoColor=white)](https://vitejs.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](./LICENSE)
[![Build](https://img.shields.io/badge/build-passing-brightgreen.svg)](#testing)

**Author:** N J Bala Manikantan

</div>

---

## Overview

**CampusResearchX** is an end-to-end platform for managing the full lifecycle of university research — from grant discovery and application, through project approvals, budgets, disbursements, expenses and milestones, to publications, innovations, patents, collaboration groups, document management, notifications, analytics and a complete audit trail.

It is delivered as a **layered Spring Boot REST API** with a **React + TypeScript single-page application**, backed by **PostgreSQL** (or **H2** for local development) and an optional **Redis** cache.

> **Repository layout:** the deployable application lives in the [`Campus-Research-X/`](./Campus-Research-X) folder. This root README mirrors the [application README](./Campus-Research-X/README.md) and adds the repository-level structure.

---

## Table of Contents

- [Repository Layout](#repository-layout)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [System Architecture](#system-architecture)
- [Request Lifecycle](#request-lifecycle)
- [Domain Workflows](#domain-workflows)
- [Entity Relationship Overview](#entity-relationship-overview)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Running Locally (H2)](#running-locally-h2)
- [Running with PostgreSQL](#running-with-postgresql)
- [Environment Variables](#environment-variables)
- [Default Seeded Credentials](#default-seeded-credentials)
- [API & Swagger](#api--swagger)
- [Testing](#testing)
- [Production Build](#production-build)
- [Project Structure](#project-structure)
- [Deployment](#deployment)
- [Security Notes](#security-notes)
- [License](#license)

---

## Repository Layout

```text
CAMPUS-RESEARCH-X/                  GitHub repository root
├── Campus-Research-X/              Deployable application
│   ├── backend/                    Spring Boot REST API
│   ├── frontend/                   React + TypeScript SPA
│   ├── database/                   PostgreSQL schema + seed
│   ├── docs/                       Architecture, API, ER diagrams
│   ├── postman/                    API collection
│   ├── scripts/                    Dev & test scripts
│   ├── uploads/                    Local document storage
│   ├── README.md                   Application README
│   └── LICENSE
├── README.md                       This file
└── LICENSE
```

---

## Features

| Module | Capabilities |
| --- | --- |
| **Authentication** | JWT access + rotating refresh tokens, hashed refresh storage, login & registration |
| **Users & Roles** | Account lifecycle, seven role types, role assignment |
| **Departments** | Academic departments, metadata and researcher grouping |
| **Researchers** | Research profiles, qualifications, experience and status |
| **Projects** | Project lifecycle, membership, submission and approval decisions |
| **Grants** | Funding opportunities, applications, review and decision history |
| **Budgets** | Project budgets and budget allocations |
| **Funding** | Disbursements and expense claims with approval workflow |
| **Milestones** | Milestone tracking, evidence submission and reviews |
| **Publications** | Publications, authors, review and publication history |
| **Patents & Innovation** | Innovations, patent filings, inventors and expiry tracking |
| **Collaborations** | Collaboration groups, members and activities |
| **Documents** | Upload, versioning, access levels, checksums and document audit trail |
| **Notifications** | In-app notifications and scheduled milestone / patent-expiry reminders |
| **Analytics** | Dashboard metrics and cross-module reporting |
| **Audit** | Cross-cutting, immutable audit log of significant actions |

---

## Technology Stack

<table>
<tr><td valign="top" width="33%">

**Backend**
- Java 21
- Spring Boot 3.3.5
- Spring Web, Security, Data JPA
- Hibernate / Bean Validation
- JJWT 0.12.6
- Springdoc OpenAPI
- Spring Cache + Redis
- Actuator
- Maven wrapper

</td><td valign="top" width="33%">

**Frontend**
- React 18
- TypeScript 5
- Vite 6
- React Router 6
- Recharts
- Axios-style service layer

</td><td valign="top" width="33%">

**Data & Infra**
- PostgreSQL 16
- H2 (local/test)
- Redis (optional cache)
- Local filesystem document store
- Docker-ready deployment

</td></tr>
</table>

---

## System Architecture

```mermaid
flowchart TB
    subgraph Client["Client Tier"]
        UI["React 18 + TypeScript SPA<br/>(Vite :5173)"]
        Router["React Router + Auth Context"]
        APIClient["API Client<br/>VITE_API_URL"]
        UI --> Router --> APIClient
    end

    subgraph Edge["Security Edge"]
        JWT["JWT Authentication Filter"]
        CORS["CORS Configuration"]
        SEC["Spring Security<br/>Stateless + Method Roles"]
        JWT --> SEC
        CORS --> SEC
    end

    APIClient -->|"HTTPS / JSON + Bearer"| JWT

    subgraph API["Spring Boot API :8080"]
        direction TB
        Controllers["Controllers<br/>@RestController /api/**"]
        Services["Services<br/>Business Rules / Transactions"]
        Repos["Repositories<br/>Spring Data JPA"]
        Entities["JPA Entities<br/>Hibernate"]
        Scheduler["Notification Scheduler"]
        Audit["Audit Service + AOP"]
        Docs["Document Service"]
        Cache["Cache Abstraction"]
        Controllers --> Services
        Services --> Repos
        Services --> Audit
        Services --> Docs
        Services --> Cache
        Repos --> Entities
        Scheduler --> Services
    end

    SEC --> Controllers

    subgraph Data["Data Tier"]
        PG[("PostgreSQL 16")]
        H2[("H2 In-Memory")]
        Redis[("Redis Cache<br/>Optional")]
        Files[("Local Document Store")]
    end

    Entities -->|"JPA / Hibernate"| PG
    Entities -->|"JPA / Hibernate"| H2
    Cache -.->|"TTL 10 min"| Redis
    Docs -->|"Read / Write"| Files

    subgraph Ops["Observability"]
        Actuator["Actuator<br/>/actuator/health"]
        Swagger["OpenAPI<br/>/swagger-ui.html"]
    end
    API --> Actuator
    API --> Swagger
```

---

## Request Lifecycle

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant SPA as React SPA
    participant API as Spring Boot API
    participant JWT as JWT Filter
    participant SVC as Service Layer
    participant DB as PostgreSQL / H2

    User->>SPA: Sign in
    SPA->>API: POST /api/auth/login
    API->>DB: Verify credentials
    API-->>SPA: Access token + refresh token
    SPA->>API: GET /api/projects (Bearer token)
    API->>JWT: Validate access token
    JWT->>SVC: Authorize + dispatch
    SVC->>DB: Query / persist
    DB-->>SVC: Rows
    SVC-->>API: DTO
    API-->>SPA: JSON response
    SPA-->>User: Render dashboard
```

---

## Domain Workflows

### Grant Application Lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> SUBMITTED: submit
    SUBMITTED --> UNDER_REVIEW: assign reviewer
    UNDER_REVIEW --> APPROVED: approve
    UNDER_REVIEW --> REJECTED: reject
    DRAFT --> WITHDRAWN: withdraw
    SUBMITTED --> WITHDRAWN: withdraw
    UNDER_REVIEW --> WITHDRAWN: withdraw
    APPROVED --> [*]
    REJECTED --> [*]
    WITHDRAWN --> [*]
```

### Project Approval Workflow

```mermaid
flowchart LR
    D[DRAFT] -->|submit| S[SUBMITTED]
    S -->|review| R[UNDER_REVIEW]
    R -->|approve| A[APPROVED]
    R -->|reject| X[REJECTED]
    A -->|start| ACT[ACTIVE]
    ACT -->|pause| H[ON_HOLD]
    H -->|resume| ACT
    ACT -->|finish| C[COMPLETED]
```

### Funding & Expense Workflow

```mermaid
flowchart LR
    P[PENDING] -->|approve| A[APPROVED]
    P -->|reject| R[REJECTED]
    A -->|disburse| PAID[PAID]
    subgraph Expenses
        ED[DRAFT] --> ES[SUBMITTED]
        ES --> EA[APPROVED]
        EA --> EP[PAID]
        ES --> ER[REJECTED]
    end
```

---

## Entity Relationship Overview

```mermaid
erDiagram
    DEPARTMENT ||--o{ RESEARCHER : employs
    DEPARTMENT ||--o{ PROJECT : hosts
    USER ||--o| RESEARCHER : owns
    PROJECT ||--o{ PROJECT_MEMBER : has
    RESEARCHER ||--o{ PROJECT_MEMBER : joins
    PROJECT ||--o{ GRANT_APPLICATION : applies
    PROJECT ||--o{ MILESTONE : tracks
    PROJECT ||--o{ BUDGET : funds
    PROJECT ||--o{ PUBLICATION : produces
    PROJECT ||--o{ PATENT : generates
    PROJECT ||--o{ DOCUMENT : stores

    USER {
        long id
        string email
        string fullName
        string role
    }
    RESEARCHER {
        long id
        string fullName
        string status
    }
    PROJECT {
        long id
        string title
        string status
        string category
    }
    GRANT_APPLICATION {
        long id
        string status
        decimal requestedAmount
    }
    BUDGET {
        long id
        decimal totalAmount
        string status
    }
    MILESTONE {
        long id
        string title
        string status
        date dueDate
    }
```

> Full schema: [`Campus-Research-X/database/schema.sql`](./Campus-Research-X/database/schema.sql) &nbsp;|&nbsp; Deep dive: [`Campus-Research-X/docs/ARCHITECTURE.md`](./Campus-Research-X/docs/ARCHITECTURE.md) and [`Campus-Research-X/docs/ER-DIAGRAM.md`](./Campus-Research-X/docs/ER-DIAGRAM.md)

---

## Prerequisites

| Tool | Version | Required |
| --- | --- | --- |
| Java JDK | 21 | Yes |
| Node.js + npm | 18+ | Yes |
| PostgreSQL | 16 | Only for `postgres` profile |
| Redis | 7+ | Optional (`redis` profile) |
| Maven wrapper | Included (`mvnw` / `mvnw.cmd`) | Yes |

### Install requirements

**Windows (winget)**

```powershell
winget install EclipseAdoptium.Temurin.21.JDK
winget install OpenJS.NodeJS.LTS
winget install PostgreSQL.PostgreSQL.16
# Optional cache — run Redis via Docker
docker run -d --name redis -p 6379:6379 redis:7
```

**macOS (Homebrew)**

```bash
brew install openjdk@21 node postgresql@16 redis
```

**Ubuntu / Debian**

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk nodejs npm postgresql redis-server
```

### Verify installation

```bash
java -version     # should report 21.x
node -v            # should report 18+ or 20+
npm -v
psql --version     # PostgreSQL 16 (optional)
```

---

## Installation

```bash
git clone https://github.com/Njbalamani/CAMPUS-RESEARCH-X.git
cd CAMPUS-RESEARCH-X/Campus-Research-X
```

### 1. Backend dependencies

**Windows**

```powershell
cd Campus-Research-X\backend
.\mvnw.cmd clean install -DskipTests
```

**macOS / Linux**

```bash
cd Campus-Research-X/backend
./mvnw clean install -DskipTests
```

### 2. Frontend dependencies

```bash
cd Campus-Research-X/frontend
npm install
```

---

## Running Locally (H2)

The default `local` profile uses an in-memory H2 database in PostgreSQL compatibility mode and auto-seeds demo data.

```powershell
cd Campus-Research-X\backend
.\mvnw.cmd spring-boot:run
```

```bash
# macOS / Linux
cd Campus-Research-X/backend
./mvnw spring-boot:run
```

| Service | URL |
| --- | --- |
| API base | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| H2 Console | http://localhost:8080/h2-console |
| Health | http://localhost:8080/actuator/health |

H2 connection: JDBC URL `jdbc:h2:mem:campusresearchx`, user `sa`, empty password.

### Start the frontend

```powershell
cd Campus-Research-X\frontend
Copy-Item .env.example .env
npm run dev
```

```bash
# macOS / Linux
cd Campus-Research-X/frontend
cp .env.example .env
npm run dev
```

Open **http://localhost:5173**. The SPA calls `http://localhost:8080/api` unless `VITE_API_URL` overrides it.

---

## Running with PostgreSQL

**1. Create the database and user**

```sql
CREATE USER campusresearchx WITH PASSWORD 'campusresearchx';
CREATE DATABASE campusresearchx OWNER campusresearchx;
```

**2. Configure environment variables** (PowerShell example)

```powershell
$env:SPRING_PROFILES_ACTIVE = "postgres"
$env:DATABASE_URL           = "jdbc:postgresql://localhost:5432/campusresearchx"
$env:DATABASE_USERNAME      = "campusresearchx"
$env:DATABASE_PASSWORD      = "campusresearchx"
$env:JWT_SECRET             = "replace-with-a-long-random-secret-at-least-64-bytes"
$env:CORS_ALLOWED_ORIGINS   = "http://localhost:5173"
$env:DOCUMENT_STORAGE_PATH  = "../uploads"
```

**3. Run the backend**

```powershell
cd Campus-Research-X\backend
$env:SPRING_PROFILES_ACTIVE = "postgres"
.\mvnw.cmd spring-boot:run
```

> The `postgres` profile defaults to `ddl-auto=update`. Set `DDL_AUTO=validate` to validate against a managed schema. [`Campus-Research-X/database/schema.sql`](./Campus-Research-X/database/schema.sql) is a standalone reference schema and is **not** applied automatically.

---

## Environment Variables

| Variable | Default | Description |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `local` | Active profile (`local`, `test`, `postgres`, `redis`) |
| `SERVER_PORT` | `8080` | API port |
| `DATABASE_URL` | — | JDBC URL (PostgreSQL profile) |
| `DATABASE_USERNAME` | — | Database user |
| `DATABASE_PASSWORD` | — | Database password |
| `DDL_AUTO` | `update` | Hibernate schema strategy |
| `DB_POOL_SIZE` | `15` | Connection pool size |
| `JWT_SECRET` | — | HS256 signing secret (≥ 64 bytes) |
| `JWT_ACCESS_MINUTES` | `15` | Access token lifetime |
| `JWT_REFRESH_DAYS` | `7` | Refresh token lifetime |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Allowed frontend origins |
| `DOCUMENT_STORAGE_PATH` | `../uploads` | Local document storage root |
| `DOCUMENT_MAX_VERSIONS` | `20` | Max document versions per file |
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | Redis connection (redis profile) |
| `VITE_API_URL` | `http://localhost:8080/api` | Frontend → API base URL |

> Copy [`Campus-Research-X/.env.example`](./Campus-Research-X/.env.example) to `.env` and replace every secret before any non-local deployment.

---

## Default Seeded Credentials

Available only under the `local` / `dev` profiles via `DataSeeder`.

| Role | Email | Password |
| --- | --- | --- |
| Super Admin | `admin@campusresearchx.edu` | `Admin@123` |
| Research Director | `director@campusresearchx.edu` | `Director@123` |
| Research Coordinator | `coordinator@campusresearchx.edu` | `Coordinator@123` |
| Finance Officer | `finance@campusresearchx.edu` | `Finance@123` |
| Faculty Researcher | `faculty@campusresearchx.edu` | `Faculty@123` |
| Principal Investigator | `pi@campusresearchx.edu` | `Pi@12345` |
| External Collaborator | `collaborator@campusresearchx.edu` | `Collab@123` |

> **Change all seeded credentials before any shared or production deployment.**

---

## API & Swagger

- **API base URL:** `http://localhost:8080/api`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
- **Actuator health:** `http://localhost:8080/actuator/health`

All protected endpoints require:

```http
Authorization: Bearer <accessToken>
```

A ready-to-import Postman collection is provided at [`Campus-Research-X/postman/CampusResearchX.postman_collection.json`](./Campus-Research-X/postman/CampusResearchX.postman_collection.json). See the full [API guide](./Campus-Research-X/docs/API.md).

---

## Testing

Backend tests run against H2 with the `test` profile (no cache):

```powershell
cd Campus-Research-X\backend
.\mvnw.cmd test
```

```bash
# macOS / Linux
cd Campus-Research-X/backend
./mvnw test
```

Frontend type-checking and production build:

```bash
cd Campus-Research-X/frontend
npm run typecheck
npm run build
```

Convenience scripts are also available:

```powershell
./Campus-Research-X/scripts/dev.ps1    # start backend + frontend
./Campus-Research-X/scripts/test.ps1   # run backend + frontend checks
```

---

## Production Build

```bash
# Backend fat JAR
cd Campus-Research-X/backend
./mvnw clean package -DskipTests
# -> target/campusresearchx-backend-1.0.0.jar

# Frontend static bundle
cd Campus-Research-X/frontend
npm run build
# -> dist/
```

Run the backend JAR:

```bash
java -jar Campus-Research-X/backend/target/campusresearchx-backend-1.0.0.jar
```

Serve `Campus-Research-X/frontend/dist` behind any static host or reverse proxy (Nginx, Caddy, CDN).

---

## Project Structure

```text
CAMPUS-RESEARCH-X/                     Repository root
├── Campus-Research-X/                 Deployable application (Java + React)
│   ├── backend/                       Spring Boot API (Java 21)
│   │   ├── mvnw / mvnw.cmd            Maven wrapper
│   │   ├── pom.xml
│   │   └── src/main/java/com/campusresearchx/crx/
│   │       ├── auth, users, departments, researchers
│   │       ├── projects, grants, budgets, funding, milestones
│   │       ├── publications, patents, collaborations
│   │       ├── documents, notifications, analytics, audit
│   │       └── common, config
│   ├── frontend/                      React + TypeScript + Vite SPA
│   │   └── src/
│   │       ├── components, context, pages, services, types, utils
│   ├── database/
│   │   ├── schema.sql                 PostgreSQL reference schema
│   │   └── seed.sql                   Synthetic reference seed data
│   ├── docs/
│   │   ├── ARCHITECTURE.md            System architecture
│   │   ├── API.md                     Endpoint reference
│   │   ├── DEPLOYMENT.md              Deployment guide
│   │   └── ER-DIAGRAM.md              Entity relationship model
│   ├── postman/                       Postman collection
│   ├── scripts/                       Dev & test helper scripts
│   ├── uploads/                       Default document storage
│   ├── .env.example
│   ├── CONTRIBUTING.md
│   ├── SECURITY.md
│   ├── CHANGELOG.md
│   ├── README.md                      Application README
│   └── LICENSE
├── README.md                          This file
└── LICENSE
```

---

## Deployment

Docker, PostgreSQL, reverse-proxy and environment guidance is documented in the [Deployment Guide](./Campus-Research-X/docs/DEPLOYMENT.md). Key points:

- Use the `postgres` profile with a strong `JWT_SECRET`.
- Set `CORS_ALLOWED_ORIGINS` to your real frontend origin.
- Mount a persistent volume for `DOCUMENT_STORAGE_PATH`.
- Enable the `redis` profile for a shared cache across nodes.
- Run behind TLS (Nginx / Caddy / load balancer).
- Review [SECURITY.md](./Campus-Research-X/SECURITY.md) before going live.

---

## Security Notes

- Stateless JWT auth; refresh tokens are stored **hashed** and rotate on use.
- Role-based, method-level authorization via Spring Security.
- Input validation on every DTO with Bean Validation.
- Consistent JSON error handling via `GlobalExceptionHandler`.
- Audit logging for sensitive state transitions and document actions.
- Never commit `.env` files or real secrets — `.gitignore` excludes them.

---

## License

This project is licensed under the **MIT License**. See the [LICENSE](./LICENSE) file for details.

```
MIT License — Copyright (c) 2026 N J Bala Manikantan
```

<div align="center">

**Built with care by N J Bala Manikantan**

⭐ Star this repository if you find it useful.

</div>
