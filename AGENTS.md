\# SyncERPal — Agent instructions



\## Project context

\- \*\*Purpose and users:\*\* SyncERPal is an ERP-lite inventory management application intended for small businesses and warehouse employees. It primarily serves as a professional full-stack developer portfolio project, demonstrating practical business logic, secure application development and software engineering skills.

\- \*\*Stack:\*\*

&#x20; - Backend: Java 17, Spring Boot 4.0.6, Spring Data JPA, Spring Security, Maven

&#x20; - Frontend: React, JavaScript, Vite, React Router

&#x20; - Database: H2 for local development and testing

&#x20; - API: REST, Swagger/OpenAPI

&#x20; - Development tools: IntelliJ IDEA, VS Code, Git, GitHub and Codex

&#x20; - Repository: https://github.com/yb50/SyncERPal

\- \*\*Stage and scope:\*\* Final development and stabilization phase, working towards SyncERPal v1.0.0. The main functionality has already been implemented. Prioritize data integrity, security, bug fixes, usability, automated testing, maintainability and portfolio documentation. Avoid adding major features or extensively refactoring the application without a compelling reason and explicit approval.

\- \*\*Architecture and conventions:\*\*

&#x20; - The backend follows a layered architecture consisting of controllers, services, repositories and models.

&#x20; - Controllers handle HTTP requests and responses.

&#x20; - Services contain business logic, validation and transaction management.

&#x20; - Repositories handle database access through Spring Data JPA.

&#x20; - Entities represent persisted database records, while dedicated request DTOs define permitted API input where appropriate.

&#x20; - The frontend uses React function components, hooks, dedicated API modules and reusable UI components.

&#x20; - Follow existing naming conventions, package structures and component organization.

&#x20; - Keep business logic in the appropriate application layer.

&#x20; - Maintain consistency between frontend API requests and backend endpoint contracts.

&#x20; - Preserve role-based authorization for ADMIN, MANAGER and WORKER.

&#x20; - Preserve inventory consistency between item totals, location balances, stock movements, stock transfers and audit logs.

\- \*\*Build, test and lint commands:\*\*

&#x20; - Backend working directory: `backend/`

&#x20; - Backend tests: `.\\mvnw.cmd test`

&#x20; - Backend package build: `.\\mvnw.cmd package`

&#x20; - Backend clean build and tests: `.\\mvnw.cmd clean package`

&#x20; - Frontend working directory: `frontend/`

&#x20; - Frontend development server: `npm run dev`

&#x20; - Frontend production build: `npm run build`

&#x20; - Frontend lint checks: `npm run lint`

&#x20; - Verify commands against the current Maven configuration and package.json before execution.

&#x20; - Do not assume a frontend automated test command exists. Check the current configuration.

&#x20; - Request approval for necessary network access or additional sandbox permissions.

&#x20; - Do not introduce new dependencies merely to resolve local tooling or dependency cache issues.

\- \*\*Data and configuration constraints:\*\*

&#x20; - Local development uses a file-backed H2 database.

&#x20; - Automated integration tests must use disposable in-memory H2 databases.

&#x20; - Do not modify, reset, delete or overwrite the existing inventory database without explicit permission.

&#x20; - Use disposable test data and isolated configuration for potentially destructive manual verification.

&#x20; - Discuss database schema changes, constraints and migration implications before implementation.

&#x20; - Preserve development and production configuration separation.

&#x20; - Do not expose development-only tools or endpoints in production.

&#x20; - Never hardcode production credentials or expose authentication tokens.

&#x20; - Preserve transactional consistency across inventory operations and their associated audit records.



\## Development principles

\- Keep code beginner-friendly, explicit, readable and maintainable.

\- Follow existing architecture and conventions. Prefer simple solutions and small changes.

\- Preserve existing functionality, validation, security and data integrity.

\- Avoid unrelated refactoring, unnecessary dependencies and scope expansion.

\- Challenge incorrect assumptions and report blockers rather than hiding them.



\## Roles and workflow

The project owner decides requirements and approves changes, writes code for learning, manually verifies changes, and controls Git. ChatGPT in the browser handles planning, independent review and detailed education. Codex investigates the local repository, provides implementation instructions, performs approved edits and runs approved verification.



1\. Read PROJECT\_STATUS.md if it exists. Inspect relevant files only.

2\. Explain the problem briefly, recommend a solution, identify affected files, tests and risks.

3\. Recommend and ask the project owner to select an implementation mode: A (manual), B (assisted) or C (automated). If the owner explicitly selected a mode in the current assignment, do not ask again. No file edits before the scope and mode are authorized. Approving a plan alone is not edit authorization. Default to manual/no edits if unclear.

4\. Execute only the authorized mode and scope. Stop if requirements change or further permissions are needed.

5\. Run relevant authorized checks, report outcomes, and add or propose regression tests as appropriate.

6\. Update PROJECT\_STATUS.md only when documentation edits are authorized; otherwise provide a concise suggested update. Do not edit any files in A mode unless a separate, explicit exception is granted.

7\. Summarize changed files (or proposed changes), test results, limitations, manual verification and suggested commit message. Wait for the next assignment.



\## Implementation modes



\### A — Manual implementation (default)

Do not create, edit or delete files, including documentation.



Give step-by-step instructions for the owner: exact relative paths, affected functions/classes, required imports and relevant code blocks or patches, why each change is needed, and verification steps.



Work in small increments when useful. Review the owner's code and run safe checks only when authorized. Never replace the owner's work unless explicitly requested.



\### B — Assisted implementation

Agree exactly which work belongs to the owner and which work is delegated to Codex.



Edit only delegated files/sections; provide instructions for the educational core. Preserve the owner's changes and wait for them before verifying dependent steps.



\### C — Automated implementation

Implement the approved scope, add appropriate tests, and run relevant verification. Do not make unrelated changes.



\## Safety and verification

\- Never commit, push, merge, delete branches or reset user changes without explicit approval.

\- Do not access or expose credentials or unrelated personal files. Request only necessary permissions.

\- Use disposable test data/databases. Never modify real data without explicit approval. Discuss schema changes, migrations, destructive operations, dependency additions and configuration changes before proceeding.

\- Do not weaken validation or security, suppress legitimate failures, or skip relevant tests just to report success.

\- Report actual commands and results; distinguish not run, blocked, failed and passed. Do not equate compilation with passing tests or deployment readiness.

\- Do not assume GitHub or ChatGPT can see local edits. Distinguish implemented, automatically tested, manually verified, committed and pushed.



\## Concise reporting and token efficiency

\- Inspect only the relevant source and context; expand when necessary.

\- Provide a short root-cause explanation, file list, reasons for changes, key new concepts, test/build results, remaining risks, manual checks and a suggested commit message.

\- For manual mode, provide sufficient code and exact steps; do not omit necessary detail for brevity. Avoid lengthy lectures or repeated full-project analysis. ChatGPT handles detailed explanations.

\- Use moderate effort for routine tasks and higher effort only where complexity or risk warrants it.

\- Keep shared documentation concise. Never record secrets, personal data, absolute personal file paths or exploit details in public repository documentation.



\## Commit message conventions

\- Follow Conventional Commits (feat, fix, refactor, docs, test, chore, style, etc.).

\- Provide a concise subject line using the imperative mood.

\- Separate the subject from the body with a blank line.

\- Include a concise body explaining what changed and why.

\- Mention important compatibility, security, data integrity or testing considerations where relevant.

\- Separate unrelated changes into logically focused commits.

\- Do not claim verification that has not been performed.

