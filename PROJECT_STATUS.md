# SyncERPal — Project status

## Overview

SyncERPal is an ERP-lite inventory application for small businesses and warehouse employees and a full-stack portfolio project. The target release is v1.0.0. The main functionality is implemented, and remaining work focuses on stabilization. [Repository](https://github.com/yb50/SyncERPal)

- **Backend.** Java 17, Spring Boot 4.0.6, Spring Data JPA, Spring Security, Maven, H2, REST, and Swagger/OpenAPI. Controllers handle HTTP, services own business rules and transactions, repositories manage persistence, and request DTOs define accepted input.
- **Frontend.** React, JavaScript, Vite, and React Router, organized around function components, hooks, API modules, and reusable UI components.
- **Development tools.** IntelliJ IDEA, VS Code, Git, GitHub, and Codex.

## Implemented functionality

- First-admin setup, token-based login and logout, session restoration, and role-based permissions for ADMIN, MANAGER, and WORKER. User management includes role changes and guards against self-deletion and removal of the final administrator.
- Item and location management, SKU validation, low-stock indicators, search, filters, sorting, pagination, and item-specific movement history.
- Stock receipts, issues, adjustments, and transfers. Transactional stock operations track per-location balances, item totals, and stock history.
- Dashboard, recent activity, audit logs, CSV item import with duplicate handling, and CSV exports for items, low stock, movements, transfers, balances, and audit logs.
- Swagger/OpenAPI, health endpoint, global exception handling, development and production profiles, server-side pagination endpoints, loading states, and toast notifications.
- Server-generated IDs for item, location, and stock movement creation, covered by backend regression tests.

## Development workflow and learning goals

The learning-first workflow is established. The owner chooses and authorizes manual (A), assisted (B), or automated (C) implementation, performs manual verification, and controls Git. ChatGPT supports planning, education, and independent review. Codex investigates the local repository, performs authorized edits, and runs authorized checks. [Agent instructions](AGENTS.md)

Prioritize learning Java, Spring Boot, React, JavaScript, API design, data integrity, security, testing, debugging, and Git. Use manual implementation for unfamiliar concepts, assisted implementation for mixed work, and automation for repetitive work, tooling problems, or persistent bugs.

## Run and verify

- **Backend from `backend/`.** Run development with IntelliJ IDEA or `.\mvnw.cmd spring-boot:run` using the appropriate profile. Standard Maven goals are `.\mvnw.cmd test`, `.\mvnw.cmd package`, and `.\mvnw.cmd clean package`. Use disposable in-memory H2 for automated tests, including any class that otherwise inherits the development datasource.
- **Frontend from `frontend/`.** Use `npm ci` when dependencies need installation, `npm run dev` for development, `npm run build` for production output, and `npm run lint` for lint. There was no automated frontend test script at baseline.
- Use isolated data for manual verification. Preserve the existing file-backed inventory database and review schema and migration implications before changing it.

### Latest available results

| Check | Result |
| --- | --- |
| Backend automated tests | 4 passed, 0 failed on 2026-12-07. The startup test and three regression tests used disposable in-memory H2. |
| Backend Maven package | The standard wrapper `clean package` build passed on 2026-12-07 and produced an executable JAR. Missing Maven plugin files were fetched without changes to `pom.xml`. |
| Frontend build | Passed at baseline. |
| Frontend lint | Baseline reported 4 errors and 5 warnings. Resolution remains open. |
| Manual verification | The owner previously reported a manual check of the record-ID change. Detailed results were not recorded. |

Backend results are supported by local test reports and the retained build artifact. Application checks were not rerun as part of this documentation update.

## Recent completed work and Git history

As of 2026-12-10, local `main` and the locally recorded `origin/main` both point to `a9cb966`. The server-generated record ID implementation and development workflow are committed. This status is based on local references.

| Commit | Milestone |
| --- | --- |
| `a9cb966` | Establish the learning-first AI development workflow and project documentation. |
| `d82d51d` | Generate record IDs on inventory creation. Regression tests verify that original records stay intact, new records receive distinct IDs, and a stock movement adds one history entry and applies the quantity once. |
| `573e29d` | Exclude local H2 database files from Git. |
| `ec7da62` | Skip existing and repeated SKUs during CSV item import. |
| `dcb3ada` | Consolidate item CSV exports. |
| `1642f4b` | Improve inventory audit messages. |
| `c59099a` | Improve Recent Activity list readability. |
| `02f34a4` | Introduce toast notifications. |
| `416e7ee` | Fix View History navigation. |

## Roadmap

### Phase 0 — Establish a baseline

- [x] Initial project analysis
- [x] Establish build and testing baseline
- [x] Resolve Maven tooling issues
- [x] Establish learning-first AI development workflow

### Phase 1 — Data integrity

- [x] Prevent client-controlled record IDs
- [ ] Protect against concurrent stock modifications
- [ ] Add database uniqueness constraints
- [ ] Ensure catalog, user and audit operations are atomic
- [ ] Allow stock adjustments to zero

### Phase 2 — Security

- [ ] Harden development and production configuration
- [ ] Improve first-administrator provisioning safety
- [ ] Verify endpoint authorization and role permissions
- [ ] Improve session and logout handling
- [ ] Strengthen password requirements
- [ ] Assess login throttling requirements

### Phase 3 — Bug fixes and UX

- [x] Fix View History navigation
- [x] Introduce toast notifications
- [x] Improve Recent Activity list
- [x] Improve inventory audit messages
- [x] Improve duplicate SKU import handling
- [ ] Correct dashboard counts
- [ ] Improve API error responses
- [ ] Prevent duplicate submissions
- [ ] Improve request and refresh error handling
- [ ] Fix pagination after deletion
- [ ] Fix CSV import success notifications and result counts
- [ ] Improve CSV exports
- [ ] Review visible H2 page headings
- [ ] Review responsive UI and table layouts

### Phase 4 — Quality assurance and polish

- [ ] Resolve ESLint errors and warnings
- [ ] Add remaining integration tests
- [ ] Evaluate focused frontend tests
- [ ] Improve accessibility and modal keyboard behavior
- [ ] Review logging and OpenAPI documentation
- [ ] Review environment configuration and .env.example
- [ ] Review dependency security
- [ ] Perform final targeted code cleanup
- [ ] Perform comprehensive manual testing
- [ ] Verify clean builds, tests and lint results

### Phase 5 — Portfolio preparation

- [ ] Create root README and consolidate documentation
- [ ] Update feature list and setup instructions
- [ ] Add application screenshots
- [ ] Document architecture and business logic
- [ ] Document automated testing
- [ ] Prepare disposable demo data and setup notes
- [ ] Prepare a demonstration walkthrough
- [ ] Verify release readiness
- [ ] Release SyncERPal v1.0.0

**Next recommended assignment.** Investigate concurrent stock modifications in manual or assisted mode. Add regression tests alongside individual fixes.

## Deferred or optional

Server-side pagination in the frontend, a PostgreSQL migration, and a public demo can be evaluated when scale or deployment needs justify them. Advanced reporting, additional ERP modules or roles, and major architectural restructuring remain outside the v1.0.0 scope.

## Status maintenance

Update this file after authorized assignments. Record Git references and actual outcomes, distinguishing implemented, automatically tested, manually verified, committed, and pushed work. Remove obsolete entries and keep sensitive details private.
