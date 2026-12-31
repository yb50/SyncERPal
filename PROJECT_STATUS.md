# SyncERPal — Project status

## 1. Project overview

- Repository: https://github.com/yb50/SyncERPal
- Purpose: Reliable, secure and user-friendly ERP-lite inventory management for small businesses and warehouse employees.
- Target release: v1.0.0.
- Current stage: Final development and stabilization.
- Objective: Demonstrate practical business logic and professional full-stack software engineering skills.

Main functionality is implemented. Remaining work focuses on data integrity, security, reliability, usability, testing and portfolio documentation.

## 2. Technology stack

### Backend

- Java 17
- Spring Boot 4.0.6
- Spring Data JPA
- Spring Security
- Maven
- JUnit

### Frontend

- React
- JavaScript
- Vite
- React Router

### Database and API

- H2 for local development and testing
- REST
- Swagger/OpenAPI

### Development tools

- IntelliJ IDEA
- VS Code
- Git
- GitHub

## 3. Architecture

Backend:

Controllers handle HTTP requests, services manage business logic and transactions, repositories manage persistence, entities represent database records and DTOs define API input.

Frontend:

React function components, hooks, API modules, routing and reusable UI components.

Development principles and workflow are documented in DEVELOPMENT_GUIDE.md.

## 4. Implemented functionality

### Authentication and authorization

- First-administrator setup.
- Token-based login and logout.
- Session restoration.
- Role-based permissions: ADMIN, MANAGER and WORKER.
- User management and role changes.
- Guards against self-deletion and removal of the final administrator.

### Inventory management

- Item and location management.
- SKU validation.
- Low-stock indicators.
- Per-location inventory balances.
- Stock receipts, issues and adjustments.
- Stock transfers.
- Transactional stock operations.
- Stock movement and transfer history.
- Zero-quantity stock adjustments with movement-type-specific frontend and backend validation.

### User interface

- Dashboard and recent activity.
- Search, filtering, sorting and pagination.
- Item-specific movement history.
- Loading states and toast notifications.
- React Router navigation.

### Data management

- CSV item import with duplicate SKU handling.
- CSV exports for items, low stock, movements, transfers, balances and audit logs.
- Audit logging.
- Server-generated record IDs for item, location and stock movement creation.
- Atomic catalog, user management and CSV import operations.
- Mandatory transaction participation for audit log creation.
- Automated transaction rollback verification.

### Backend infrastructure

- Swagger/OpenAPI documentation.
- Health endpoint.
- Global exception handling.
- Development and production profiles.
- Server-side pagination endpoints.
- Initial automated integration and regression tests.
- Database-level uniqueness and non-null identifier constraints.
- Composite uniqueness constraint for inventory balances.
- HTTP 409 handling for database uniqueness violations.
- Manual H2 schema migration script.

Runtime verification limitations remain documented below.

## 5. Run and verify

### Backend

Working directory: backend/

Development:

    .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"

Automated tests:

    .\mvnw.cmd test

Build:

    .\mvnw.cmd clean package

Use the appropriate application profile and disposable in-memory H2 for automated testing.

### Frontend

Working directory: frontend/

Install dependencies when necessary:

    npm ci

Development:

    npm run dev

Production build:

    npm run build

Lint:

    npm run lint

No automated frontend test script was configured at baseline.

### Data safety

Preserve the existing file-backed inventory database. Use isolated data for manual verification and automated tests.

Discuss schema changes and migrations before implementation.

## 6. Development roadmap

### Phase 0 — Establish a baseline

- [x] Initial project analysis
- [x] Establish build and testing baseline
- [x] Resolve Maven tooling issues
- [x] Establish learning-first development workflow

### Phase 1 — Data integrity

- [x] Prevent client-controlled record IDs
- [x] Protect against concurrent stock modifications
- [x] Add database uniqueness constraints
- [x] Ensure catalog, user and audit operations are atomic
- [x] Allow stock adjustments to zero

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

## 7. Current major assignment

- Phase: Phase 2 — Security
- Assignment: Harden development and production configuration
- Priority: Critical
- Status: Not started
- Recommended reasoning effort: GPT-6.2 Sol High

### Objective

Ensure development and production configurations are
appropriately separated and that development-only
functionality, insecure defaults and sensitive configuration
do not create unnecessary production security risks.

### Next implementation step

Review application properties, Spring profiles, security
configuration, CORS settings, H2 console accessibility
and environment variable handling.

## 8. Latest available verification results

| Check | Result |
|---|---|
| Backend automated tests | 90 passed (2026-12-30) |
| Transaction atomicity tests | 15 passed |
| Stock adjustment tests | 13 passed |
| Stock adjustment frontend validation | Passed |
| Stock adjustment manual end-to-end verification | 9/9 checks passed (2026-12-30) |
| Backend Maven package | Passed (2026-12-29) |

Runtime verification results are reported by the developer.

## 9. Recent completed work

| Commit | Outcome |
|---|---|
| e1f4a98 | Permit zero adjustments in frontend |
| 08b3f92 | Verify stock adjustment quantities |
| 8182ef4 | Allow zero-quantity stock adjustments |
| 972448e | Document transaction atomicity milestone |
| cdd5293 | Verify CSV import atomicity |
| 2bafa89 | Verify user management atomicity |
| eb9553c | Verify catalog update and deletion rollback |
| 037452d | Verify catalog creation rollback |
| 20368bd | Require transactions for audit logs |
| d3928fe | Make user management atomic |
| 1b9955d | Make catalog creation atomic |
| 8a09096 | Document database uniqueness milestone |
| b634a12 | Document manual uniqueness migration |
| e1ac7e4 | Verify database conflict handling |
| 5e22719 | Handle database uniqueness violations |
| ae7192d | Verify database uniqueness constraints |
| e07591e | Enforce unique inventory balances |
| 3584583 | Enforce unique entity identifiers |
| 6db00a9 | Isolate application context test database |
| 853a0ce | Verify overflow protection and rollback |
| 7d10102 | Verify concurrent catalog changes |
| 9f422e8 | Verify concurrent stock transfers |
| 1cb62ed | Reconcile project status and roadmap |
| a9cb966 | Establish development workflow and documentation |
| d82d51d | Generate record IDs on inventory creation |
| 573e29d | Exclude local H2 database files from Git |
| ec7da62 | Skip existing and repeated SKUs during CSV item import |
| dcb3ada | Consolidate item CSV exports |
| 1642f4b | Improve inventory audit messages |
| c59099a | Improve Recent Activity readability |
| 02f34a4 | Introduce toast notifications |
| 416e7ee | Fix View History navigation |

Latest inspected GitHub commit: e1f4a98.

## 10. Known issues and deferred work

- Concurrent first-administrator provisioning and last-administrator changes remain to be addressed during security hardening.
- Existing H2 schema changes require manual migration.
- Production database schema provisioning remains to be addressed.
- Frontend lint errors and warnings remain outstanding.
- Additional integration and regression tests are required.
- Remaining security and UX improvements are recorded in the roadmap.
- Root README and portfolio documentation are incomplete.

Optional or deferred:

- Frontend integration with server-side pagination.
- PostgreSQL migration.
- Public demo deployment.
- Advanced reporting.
- Additional ERP modules and roles.
- Major architectural restructuring.

Avoid expanding v1.0.0 scope without a compelling reason.

## 11. Status maintenance

Update this file after significant development work and at the completion of every major assignment.

Record:

- Completed work.
- Important implementation decisions.
- Actual build and test results.
- Manual verification results.
- Known remaining issues.
- Git references when available.
- Next recommended assignment.

Distinguish implemented, automatically tested, manually verified, committed and pushed work.

Do not mark unverified work as completed.

When completing a major assignment, notify the developer to start a fresh ChatGPT conversation within the SyncERPal project.