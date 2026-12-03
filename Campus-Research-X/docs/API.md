# CampusResearchX API Guide

Concise reference for the CampusResearchX REST API.

## Base URL

| Environment | Base URL |
| --- | --- |
| Local | `http://localhost:8080/api` |
| Production | `https://<your-host>/api` |

Interactive documentation:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health check: `http://localhost:8080/actuator/health`

All request and response bodies use JSON unless noted. Timestamps use ISO-8601 UTC (for example, `2026-12-03T10:15:30Z`). Resource identifiers are numeric except document identifiers, which are UUIDs.

## Request ID header

Clients may send an `X-Request-ID` header with a unique correlation value for each request. The API echoes the request ID on the response and uses it in server logs so that client requests can be correlated with audit and error entries. If omitted, the server may generate one.

```http
X-Request-ID: 6f1c2a9e-8b7d-4c2f-9a41-2d5e7c8b1f03
```

Do not place secrets or personal data in the request ID.

## Authentication flow

Authentication uses short-lived JWT access tokens and rotating refresh tokens.

1. `POST /auth/login` with email and password.
2. Store `accessToken` and `refreshToken` from the response.
3. Send `Authorization: Bearer <accessToken>` on protected requests.
4. When the access token expires, call `POST /auth/refresh` with the refresh token.
5. Replace both tokens with the rotated values returned by refresh.
6. Call `POST /auth/logout` to revoke the refresh token.

### Login

```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "admin@campusresearchx.edu",
  "password": "Admin@123"
}
```

Response:

```json
{
  "accessToken": "<jwt>",
  "refreshToken": "<opaque-token>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": 1,
    "email": "admin@campusresearchx.edu",
    "fullName": "System Administrator",
    "roles": ["SUPER_ADMIN"],
    "enabled": true,
    "locked": false,
    "lastLoginAt": "2026-12-03T10:15:30Z"
  }
}
```

`expiresIn` is the access-token lifetime in seconds.

### Refresh

```http
POST /api/auth/refresh
Content-Type: application/json

{
  "refreshToken": "<opaque-token>"
}
```

The response has the same shape as login. Refresh tokens rotate on every successful call; discard the previous refresh token.

### Logout

```http
POST /api/auth/logout
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "refreshToken": "<opaque-token>"
}
```

### Current user

```http
GET /api/auth/me
Authorization: Bearer <accessToken>
```

### Registration

```http
POST /api/auth/register
Content-Type: application/json

{
  "fullName": "New Researcher",
  "email": "new.researcher@example.edu",
  "password": "<at-least-8-characters>"
}
```

Registration creates a standard account. Administrative roles are assigned by an authorized administrator.

## Roles

| Role | Typical responsibilities |
| --- | --- |
| `SUPER_ADMIN` | Full platform administration, user deletion, role assignment |
| `RESEARCH_DIRECTOR` | Research oversight, project and grant approvals, audit access |
| `RESEARCH_COORDINATOR` | Coordination of projects, grants, milestones, and reviews |
| `FACULTY_RESEARCHER` | Research profiles, projects, publications, innovations, patents |
| `PRINCIPAL_INVESTIGATOR` | Project leadership, members, milestones, grant applications |
| `FINANCE_OFFICER` | Budgets, disbursements, expenses, funding reports |
| `EXTERNAL_RESEARCH_COLLABORATOR` | Collaboration participation and limited project access |

Authorization is enforced per endpoint with method-level role checks. A `401` means authentication is missing or invalid; a `403` means the authenticated user lacks permission.

## Pagination, sorting, and filtering

Collection endpoints return Spring Data `Page` objects. Use these query parameters:

| Parameter | Meaning | Default |
| --- | --- | --- |
| `page` | Zero-based page index | `0` |
| `size` | Page size | `20` (audit logs `30`) |
| `sort` | `field,asc` or `field,desc` (repeatable) | Endpoint-specific |

Example:

```http
GET /api/projects?page=0&size=20&sort=createdAt,desc&status=ACTIVE&search=quantum
```

Page response:

```json
{
  "content": [],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "sort": { "sorted": true, "unsorted": false, "empty": false },
    "offset": 0,
    "paged": true,
    "unpaged": false
  },
  "totalElements": 0,
  "totalPages": 0,
  "last": true,
  "first": true,
  "size": 20,
  "number": 0,
  "numberOfElements": 0,
  "empty": true
}
```

Search and filter parameters vary by endpoint and are listed in Swagger.

## Error shape

Application errors use a consistent body:

```json
{
  "timestamp": "2026-12-03T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/projects",
  "validationErrors": {
    "title": "must not be blank"
  }
}
```

Validation errors populate `validationErrors`. Authentication entry-point errors may use the shorter shape:

```json
{
  "status": 401,
  "message": "Authentication required"
}
```

Common status codes:

| Status | Meaning |
| --- | --- |
| `400` | Invalid payload, parameter, or validation failure |
| `401` | Missing, expired, or invalid access token |
| `403` | Authenticated but not permitted |
| `404` | Resource not found |
| `409` | Duplicate or conflicting record |
| `500` | Unexpected server error |

## Profile and self-service

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/users/me` | Current user summary |
| `GET` | `/auth/me` | Current user summary through the auth namespace |
| `PUT` | `/users/me` | Update the current user's display profile |
| `POST` | `/users/me/change-password` | Change the current user's password |
| `GET` | `/researchers/me` | Research profile linked to the current user |

Update own profile:

```http
PUT /api/users/me
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "fullName": "Dr. Ada Lovelace"
}
```

Change password:

```http
POST /api/users/me/change-password
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "currentPassword": "<current-password>",
  "newPassword": "<new-password-at-least-8-characters>"
}
```

Password change should be followed by revoking existing refresh tokens and signing in again.

## CSV exports

CSV export endpoints return `text/csv` with a `Content-Disposition: attachment` filename. They accept the same filters and sort parameters as their corresponding list endpoints where applicable. Access is role-restricted in the same way as the underlying data.

| Method | Path | Exports |
| --- | --- | --- |
| `GET` | `/projects/export` | Research projects |
| `GET` | `/grant-applications/export` | Grant applications |
| `GET` | `/funding/export` | Funding disbursements, expenses, and utilization data |
| `GET` | `/audit/logs/export` | Audit log entries |

Example:

```http
GET /api/projects/export?status=ACTIVE&search=quantum
Authorization: Bearer <accessToken>
Accept: text/csv
X-Request-ID: 6f1c2a9e-8b7d-4c2f-9a41-2d5e7c8b1f03
```

Audit export accepts `entityType`, `action`, `actorEmail`, `from`, and `to`, matching the audit search filters. Audit access requires `SUPER_ADMIN` or `RESEARCH_DIRECTOR`.

## Endpoint groups

| Group | Base path | Main operations |
| --- | --- | --- |
| Auth | `/auth` | `POST /login`, `/register`, `/refresh`, `/logout`; `GET /me` |
| Users | `/users` | `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `PUT /{id}/roles`, `DELETE /{id}`; self-service under `/me` |
| Departments | `/departments` | `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Researchers | `/researchers` | `GET`, `GET /me`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`; qualifications and experiences |
| Projects | `/projects` | Search, create, update, submit, approve, complete, members, participation history, delete, export |
| Grant opportunities | `/grant-opportunities` | Search, create, update, delete |
| Grant applications | `/grant-applications` | Search, create, update, submit, evaluate, history, delete, export |
| Budgets | `/budgets` | Search, create, update, approve, close, allocations, disbursements, expenses, delete |
| Funding | `/funding` | Disbursements, expenses, approvals, payments, utilization, reports, export |
| Milestones | `/milestones` | Search, overdue, progress, create, update, submit, review, delete |
| Publications | `/publications` | Search, create, update, authors, submit, approve, publish, delete |
| Innovations | `/innovations` | Search, create, update, delete |
| Patents | `/patents` | Search, expiring, create, update, inventors, status, delete |
| Collaborations | `/collaborations/groups` | Search, create, update, members, invitations, activities, delete |
| Documents | `/documents` | Search, metadata, versions, audit, download, upload, restore, delete |
| Notifications | `/notifications` | List, unread count, mark read, mark all read, generate reminders |
| Analytics | `/analytics` | Dashboard, departments, publications, patents, budget utilization, performance |
| Audit | `/audit/logs` | Search, export |

### Selected collection filters

| Endpoint | Useful filters |
| --- | --- |
| `GET /projects` | `search`, `status`, `category`, `departmentId`, `researcherId` |
| `GET /grant-opportunities` | `search`, `status` |
| `GET /grant-applications` | `search`, `status`, `projectId`, `opportunityId` |
| `GET /budgets` | `search`, `status`, `projectId` |
| `GET /milestones` | `search`, `projectId`, `status`, `overdue` |
| `GET /publications` | `search`, `status`, `type`, `projectId` |
| `GET /patents` | `search`, `status`, `innovationId` |
| `GET /documents` | `search`, `category`, `entityType`, `entityId`, `accessLevel` |
| `GET /audit/logs` | `entityType`, `action`, `actorEmail`, `from`, `to` |

## Documents

Document upload is a multipart request:

```http
POST /api/documents/upload
Authorization: Bearer <accessToken>
Content-Type: multipart/form-data
```

Fields: `file` (required), `category` (required), `entityType` (required), `entityId` (required), `accessLevel` (optional, default `INTERNAL`), and `versionOf` (optional UUID for a new version). Maximum file size is 25 MB and maximum request size is 30 MB.

## Notifications

```http
GET /api/notifications
GET /api/notifications/unread-count
POST /api/notifications/{id}/read
POST /api/notifications/read-all
```

Unread count returns a plain number. Mark-all-read returns the number of notifications updated.

## Health and documentation

```http
GET /actuator/health
GET /v3/api-docs
GET /swagger-ui.html
```

Health and documentation endpoints are public in the default configuration. Restrict or disable Swagger UI in production.
