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

### Backend infrastructure

- Swagger/OpenAPI documentation.
- Health endpoint.
- Global exception handling.
- Development and production profiles.
- Server-side pagination endpoints.
- Initial automated integration and regression tests.

Runtime verification limitations remain documented below.

## 5. Run and verify

### Backend

Working directory: backend/

Development:

    .\mvnw.cmd spring-boot:run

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

## 7. Current major assignment

- Phase: Phase 1 — Data integrity
- Assignment: Protect concurrent stock modifications
- Priority: Critical
- Status: In progress
- Recommended reasoning effort: GPT-6.2 Sol High

### Objective

Prevent concurrent inventory operations from causing lost updates, inconsistent quantities, duplicate balances or invalid references to deleted records.

Protect stored quantities against integer overflow.

### Implementation progress

- [x] Increment 1: Add pessimistic locking queries
- [x] Increment 2: Expose locking queries through repository wrappers
- [x] Increment 3: Protect stock movement transactions
- [x] Increment 4: Protect stock transfers using consistent lock ordering
- [x] Increment 5: Protect item and location edits and deletions
- [ ] Increment 6: Confirm integer overflow protection
- [ ] Increment 7: Implement concurrent inventory integration tests
- [ ] Increment 8: Final verification and commit

The checked increments are based on previously reported local implementation and source reviews. They have not been independently verified against pushed code.

### Important implementation decisions

- Use pessimistic write locking.
- Acquire the item lock before affected location locks.
- Acquire multiple location locks in ascending ID order.
- Hold locks throughout the relevant transaction.
- Protect catalog operations with the corresponding locks.
- Perform quantity arithmetic using long before validating the Integer range.
- Defer database uniqueness constraints to a separate assignment.

### Acceptance criteria

- Concurrent stock receipts preserve both quantity changes.
- First-time balance creation does not produce duplicate balances.
- Item totals equal the sum of location balances.
- Concurrent withdrawals cannot produce negative stock.
- Concurrent transfers preserve inventory consistency.
- Item and location edits do not overwrite concurrent stock changes.
- Deletion cannot leave orphaned history or balances.
- Failed transactions roll back stock and audit changes.
- Out-of-range quantities are rejected.
- Relevant automated tests pass using disposable H2.
- Existing functionality remains intact.

### Verification status

- Automated tests: Pending.
- Backend build: Pending for this assignment.
- Manual verification: Pending.
- Git commit: Not confirmed.
- Push: Not confirmed.

### Next implementation step

Confirm increment 6 and begin increment 7: concurrent inventory integration tests.

## 8. Latest available verification results

| Check | Result |
|---|---|
| Backend automated tests | 4 passed, 0 failed on 2026-12-07 |
| Backend Maven package | Passed on 2026-12-07 |
| Frontend build | Passed at baseline |
| Frontend lint | 4 errors and 5 warnings at baseline |
| Frontend automated tests | Not configured at baseline |
| Record ID manual verification | Previously reported; detailed results not recorded |
| Concurrency verification | Pending |

Historical test and build results are reported results, not newly executed checks.

## 9. Recent completed work

| Commit | Outcome |
|---|---|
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

Latest inspected GitHub commit: 1cb62ed.

## 10. Known issues and deferred work

- Concurrency protection requires automated verification.
- Database uniqueness constraints remain outstanding.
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