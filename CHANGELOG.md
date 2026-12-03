# Changelog

All notable changes to CampusResearchX are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- GitHub Actions CI for backend tests and frontend type check and build, with dependency caching and a non-blocking npm audit.
- Contribution guide, security policy, changelog, API guide, deployment guide, and project operations links.
- Postman v2.1 collection covering authentication, dashboard, projects, grants, funding, notifications, and CSV exports.
- Windows PowerShell development and test scripts.
- Root editor configuration and repository-wide ignore rules.

## [1.0.0] - 2026-12-03

### Added

- Spring Boot 3.3 / Java 21 REST API with Spring Security, Spring Data JPA, Bean Validation, Actuator, Springdoc OpenAPI, and JJWT access and refresh tokens.
- React 18 / TypeScript / Vite single-page application with role-aware navigation, dashboards, data tables, filters, forms, and workflow actions.
- Authentication and account management: login, registration, token refresh and rotation, logout, current-user profile, password change, user administration, and role assignment.
- Role-based access control for super administrators, research directors, research coordinators, faculty researchers, principal investigators, finance officers, and external research collaborators.
- Department and researcher management, including research profiles, qualifications, and experience records.
- Research project lifecycle management with members, submission, approval, completion, participation history, and project export support.
- Grant management with funding opportunities, applications, application history, submission, evaluation, and CSV export support.
- Budget management with allocations, approvals, closure, and project budget lookup.
- Funding management with disbursements, expense claims, approval and payment workflows, utilization reporting, and CSV export support.
- Milestone tracking with due-date monitoring, submission, review, progress reporting, and overdue views.
- Publication management with authors, submission, approval, publishing, and history tracking.
- Innovation and patent management with inventors, status transitions, and patent expiry tracking.
- Collaboration groups with membership invitations, acceptance, activities, and group lifecycle management.
- Document management with local filesystem storage, versioning, access levels, checksums, download, restore, and document audit history.
- In-app notifications with unread counts, mark-as-read, mark-all-read, and scheduled milestone and patent reminders.
- Analytics dashboards and reports for departments, publications, patents, budget utilization, and performance.
- Cross-cutting audit logging with searchable filters and CSV export support.
- H2 local profile with synthetic seed data, PostgreSQL production profile, optional Redis cache profile, and configurable CORS and document storage.
- Standalone PostgreSQL reference schema and synthetic seed data under `database/`.
- Architecture and entity-relationship documentation under `docs/`.
