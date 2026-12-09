\# SyncERPal — Project status



\## Overview

\- \*\*Purpose:\*\* Develop a reliable, secure and user-friendly ERP-lite inventory management application for small businesses and warehouse employees. The application serves primarily as a professional full-stack developer portfolio project.

\- \*\*Repository:\*\* https://github.com/yb50/SyncERPal

\- \*\*Target release / current stage:\*\* SyncERPal v1.0.0 — final development and stabilization. Main functionality has been implemented. Remaining development focuses on data integrity, security, bug fixes, usability, testing and documentation.

\- \*\*Stack:\*\*

&#x20; - Backend: Java 17, Spring Boot 4.0.6, Spring Data JPA, Spring Security, Maven

&#x20; - Frontend: React, JavaScript, Vite, React Router

&#x20; - Database: H2

&#x20; - API: REST, Swagger/OpenAPI

&#x20; - Development tools: IntelliJ IDEA, VS Code, Git, GitHub and Codex

\- \*\*Current architecture:\*\*

&#x20; - Backend layered architecture: controllers, services, repositories and models.

&#x20; - Business logic, validation and transaction management in the service layer.

&#x20; - Spring Data JPA for database persistence.

&#x20; - Request DTOs for controlled API input where appropriate.

&#x20; - React function components, custom hooks, dedicated API modules and reusable UI components.

&#x20; - Token-based authentication integrated with Spring Security.

&#x20; - Role-based authorization using ADMIN, MANAGER and WORKER.

&#x20; - Inventory tracking through item totals, location balances, stock movements and stock transfers.



\## Learning goals

\- Strengthen practical Java, Spring Boot, React and JavaScript skills.

\- Understand REST API design, DTOs, validation and error handling.

\- Develop a strong understanding of relational databases, JPA and database constraints.

\- Understand transactions, concurrency, race conditions and database locking.

\- Improve authentication, authorization and application security knowledge.

\- Develop automated testing, integration testing and debugging skills.

\- Understand frontend state management and component interactions.

\- Improve application architecture, maintainability and Git workflows.

\- Learn to independently write, understand, explain, maintain and troubleshoot code.

\- Use AI coding agents effectively without becoming dependent on them.

\- Prefer manual implementation for unfamiliar concepts and delegate repetitive work, tooling problems and persistent bugs when appropriate.



\## Run and verify



\### Backend

Working directory: `backend/`



\- Development startup: Run the Spring Boot application through IntelliJ IDEA or use `.\\mvnw.cmd spring-boot:run` with the appropriate development configuration.

\- Tests: `.\\mvnw.cmd test`

\- Package build: `.\\mvnw.cmd package`

\- Clean build and tests: `.\\mvnw.cmd clean package`



\### Frontend

Working directory: `frontend/`



\- Dependency installation when required: `npm ci`

\- Development server: `npm run dev`

\- Production build: `npm run build`

\- Lint: `npm run lint`

\- Automated frontend tests: Not configured at the last baseline check.



\### Safe test data and environment

\- Local development uses file-backed H2.

\- Automated integration tests must use disposable in-memory H2 databases.

\- Use isolated test environments for potentially destructive manual verification.

\- Never reset, delete or modify the existing inventory database without explicit permission.

\- Review database schema and migration implications before implementing schema changes.

\- Verify commands against the current project configuration before execution.



\### Latest reported verification results

\- Backend compilation: Passed.

\- Backend automated tests: 4 passed, 0 failed.

\- Backend Maven clean package build: Passed.

\- Frontend production build: Passed at baseline.

\- Frontend ESLint: 4 errors and 5 warnings at baseline; not yet resolved.

\- Frontend automated tests: Not configured at baseline.

\- Manual inventory workflow: Performed by the project owner after the record ID implementation; detailed results should be confirmed before marking the assignment fully verified.



These results originate from previous Codex reports and owner feedback. They must be updated after subsequent changes and do not constitute independent verification by ChatGPT.



\## Implemented functionality



The following functionality was identified in the source code during the initial project review:



\### Authentication and user management

\- First-administrator setup.

\- Login, logout and session restoration.

\- Token-based authentication.

\- Role-based authorization.

\- User creation, role modification and deletion.

\- Protection against self-deletion and removal of the final administrator.



\### Item and location management

\- Item creation, retrieval, modification and deletion.

\- SKU validation and duplicate detection.

\- Inventory location management.

\- Low-stock thresholds and indicators.

\- Search, filtering, sorting and pagination.

\- Item-specific movement history navigation.



\### Inventory management

\- IN stock movements.

\- OUT stock movements.

\- ADJUSTMENT stock movements.

\- Stock transfers between inventory locations.

\- Inventory balances per item and location.

\- Total inventory quantities per item.

\- Transactional stock operations.

\- Inventory movement and transfer history.



\### Reporting and auditing

\- Inventory dashboard.

\- Recent activity display.

\- Audit logging.

\- CSV item import with duplicate SKU handling.

\- CSV exports for items, low stock, movements, transfers, balances and audit logs.



\### Application infrastructure

\- REST API.

\- Swagger/OpenAPI documentation.

\- Health endpoint.

\- Global exception handling.

\- Development and production configuration profiles.

\- Server-side pagination endpoints.

\- Frontend loading states and toast notifications.

\- Automated backend startup and record creation regression tests.



Implementation in source does not guarantee that every workflow or edge case has been verified at runtime.



\## Roadmap



\### Phase 0 — Establish a baseline

\- \[x] Perform initial codebase analysis.

\- \[x] Identify bugs, security concerns and improvement opportunities.

\- \[x] Establish backend and frontend build and testing baseline.

\- \[x] Resolve Maven tooling and dependency cache issues.



\### Phase 1 — Data integrity

\- \[x] Implement controlled, server-generated record IDs.

\- \[ ] Confirm manual verification and Git status of record ID implementation.

\- \[ ] Protect against concurrent stock modifications.

\- \[ ] Add appropriate database uniqueness constraints.

\- \[ ] Ensure catalog and user modifications are atomic with their audit entries.

\- \[ ] Allow stock adjustments to zero.

\- \[ ] Add relevant regression and integration tests alongside each improvement.



\### Phase 2 — Security

\- \[ ] Harden development and production configuration separation.

\- \[ ] Improve first-administrator provisioning safety.

\- \[ ] Review endpoint authorization and role permissions.

\- \[ ] Improve session and logout handling.

\- \[ ] Strengthen password requirements.

\- \[ ] Assess login throttling requirements, particularly for public deployment.

\- \[ ] Review security-related regression tests.



\### Phase 3 — Bug fixes and usability

\- \[ ] Correct dashboard counts and role-dependent information.

\- \[ ] Improve API error responses and consistency.

\- \[ ] Prevent accidental duplicate form submissions.

\- \[ ] Improve request, refresh and export error handling.

\- \[ ] Correct pagination after record deletion.

\- \[ ] Improve CSV import feedback and audit refresh behavior.

\- \[ ] Improve CSV export completeness and spreadsheet safety.



\### Phase 4 — Quality assurance and polish

\- \[ ] Resolve existing ESLint errors and warnings.

\- \[ ] Add remaining backend integration tests.

\- \[ ] Evaluate focused frontend automated testing.

\- \[ ] Improve modal focus management and keyboard accessibility.

\- \[ ] Perform comprehensive manual functionality testing.

\- \[ ] Review dependency security.

\- \[ ] Perform final targeted code review.

\- \[ ] Verify clean build, test and lint results.



\### Phase 5 — Portfolio preparation

\- \[ ] Create or complete the root README.md.

\- \[ ] Document installation and configuration.

\- \[ ] Add representative application screenshots.

\- \[ ] Document application architecture and important business logic.

\- \[ ] Document testing instructions.

\- \[ ] Prepare a demonstration walkthrough.

\- \[ ] Verify release readiness.

\- \[ ] Release SyncERPal v1.0.0.



This roadmap is subject to revision when further investigation reveals new information. Avoid unnecessary scope expansion. Add regression tests during individual assignments rather than postponing all testing until Phase 4.



\## Current assignment

\- \*\*Task:\*\* Finalize the server-generated record ID implementation and prepare for the next data integrity assignment.

\- \*\*Acceptance criteria:\*\*

&#x20; - Item, inventory location and stock movement creation use dedicated request DTOs.

&#x20; - Clients cannot control the newly created record's own ID.

&#x20; - Existing records cannot be overwritten through creation requests containing an existing record ID.

&#x20; - Newly created items start with zero inventory quantity.

&#x20; - Stock movements update balances and history exactly once.

&#x20; - Existing validation, authorization, audit logging and frontend compatibility are preserved.

&#x20; - Relevant automated tests pass.

&#x20; - The project owner reviews and manually verifies the changes.

&#x20; - Approved changes are committed and pushed.

\- \*\*Implementation mode:\*\* C — Automated.

\- \*\*Implementation:\*\* Implemented.

\- \*\*Automated verification:\*\* Reported passed by Codex.

&#x20; - Backend tests: 4 passed, 0 failed.

&#x20; - `.\\mvnw.cmd clean package`: Passed.

&#x20; - Executable JAR produced.

&#x20; - Tests used disposable in-memory H2.

\- \*\*Manual verification:\*\* Performed by the project owner; detailed results pending explicit confirmation in the status record.

\- \*\*Git status:\*\* Local commit status unknown. The implementation was not visible on the latest inspected GitHub main branch.

\- \*\*Latest observed remote reference:\*\* `ec7da62` — feat: skip duplicate SKUs during CSV import.

\- \*\*Blockers:\*\* No reported implementation or build blockers. Final local Git status and missing-field validation coverage remain to be confirmed.

\- \*\*Next recommended task:\*\* Investigate and protect against concurrent stock modifications, including lost updates, duplicate inventory balance records and inconsistent item totals.

\- \*\*Recommended next implementation mode:\*\* A — Manual or B — Assisted. The project owner should learn and implement the educationally valuable concurrency logic.



\## Recent completed work



| Task | Outcome | Verification | Git reference if known |

|---|---|---|---|

| CSV duplicate SKU handling | Existing and repeated SKUs skipped during import | Present in pushed commit | ec7da62 |

| Initial project analysis | Architecture, implemented features and improvement areas identified | Read-only source review by Codex | Not applicable |

| Development baseline | Backend and frontend verification established | Backend startup test passed; frontend build passed; lint failed | Unknown |

| Maven tooling repair | Missing build plugin files retrieved without changing pom.xml | Standard Maven package build passed | Not applicable |

| Server-generated record IDs | Dedicated request DTOs introduced for three creation endpoints | 4 backend tests and clean package build reported passed | Local commit unknown; not visible on inspected main |

| Learning-first development workflow | Manual, assisted and automated implementation modes established | Agreed with project owner | Documentation pending commit |



\## Important decisions

\- SyncERPal v1.0.0 will prioritize completing and stabilizing existing functionality instead of adding major new features.

\- Maintain the existing layered backend architecture and React frontend organization.

\- Prefer straightforward, beginner-friendly implementations.

\- Use dedicated request DTOs where API input must be separated from persisted entities.

\- Preserve inventory consistency between item totals, location balances and stock history.

\- Protect data integrity using appropriate transaction management and database constraints.

\- Use disposable in-memory databases for automated integration tests.

\- Use manual implementation as the default for unfamiliar programming concepts.

\- Use assisted implementation when a task combines educationally valuable logic and repetitive work.

\- Use automated implementation primarily for persistent bugs, repetitive code and tooling problems.

\- Keep ChatGPT responsible for planning, technical education and independent code review.

\- Keep Codex responsible for local investigation, approved implementation and automated verification.

\- Use GitHub as the shared source of pushed code and project documentation.

\- Maintain AGENTS.md as the agent instructions and PROJECT\_STATUS.md as the evolving project record.

\- The project owner retains control over implementation authorization, manual verification, commits and pushes.



\## Known issues and deferred work



\### High-priority work

\- Strengthen inventory consistency under concurrent operations.

\- Strengthen database-level uniqueness guarantees.

\- Improve transactional consistency of catalog, user and audit operations.

\- Complete security hardening before considering public deployment.



\### Remaining functional and quality improvements

\- Stock adjustments to zero.

\- Dashboard accuracy.

\- Request failure handling.

\- Duplicate submission prevention.

\- Pagination consistency.

\- CSV import and export improvements.

\- API error response consistency.

\- Session-state consistency.

\- Keyboard accessibility.

\- Existing frontend lint findings.

\- Additional automated test coverage.

\- Final project documentation.



\### Deferred or optional

\- Full frontend migration to server-side pagination: defer until justified by dataset size.

\- PostgreSQL migration: optional for a future deployment.

\- Publicly hosted live demonstration: optional, subject to security and deployment readiness.

\- Advanced reporting and analytics: outside the current release scope.

\- Additional ERP modules: outside the current release scope.

\- Additional user roles: outside the current release scope.

\- Microservices or extensive architectural restructuring: not justified for the current project.



Detailed sensitive security findings should be maintained privately rather than published in this repository.



\## Status maintenance

\- Update this file concisely after authorized assignments.

\- Distinguish implemented, automatically tested, manually verified, committed and pushed work.

\- Record actual verification outcomes rather than assumptions.

\- Do not mark incomplete or unverified work as fully completed.

\- Record Git references when available.

\- Remove obsolete information when appropriate.

\- Keep credentials, personal information, absolute personal file paths and sensitive security details out of this document.

