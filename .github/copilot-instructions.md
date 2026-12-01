# Project Engineering Rules

## Tech Stack & Dependencies
- Backend: Java 21, Spring Boot 4, MongoDB, Maven
- Frontend: React 18, Vite, React Router, Axios
- Do NOT install or add npm or Maven dependencies without explicit approval.
- Preserve the existing stack and patterns unless the task explicitly asks to change them.

## Architecture & Boundaries
- Read existing files and conventions before making changes.
- Backend: Keep Controllers focused on routing and request validation. Put business logic in Services and database access in Repositories.
- Frontend: Keep API calls in the existing services layer, not presentational components. Reuse existing components and styles.
- Scope control: Modify only files directly related to the task. Avoid unrelated refactors.

## Security & Data Integrity
- Never trust client-sent user IDs for authorization. Resolve the current user from the server-side authentication context and scope journal access to that user.
- Validate inputs on the backend, including request bodies and path parameters.
- Return consistent JSON errors with appropriate HTTP status codes (400, 401, 403, 404).
- Do not expose passwords, JWT secrets, or other sensitive configuration in responses or source control.
- Preserve existing authentication and authorization behavior when changing journal endpoints.


## Verification & Stack Specifics
- Use `jakarta.*` imports and Spring Security lambda DSL (no deprecated `WebSecurityConfigurerAdapter`).
- Store dates as UTC `Instant` / `LocalDate` in MongoDB documents and scope all repository queries by `userId`.
- Before finishing any task, run `mvn test` (backend) and `npm run build` (frontend) to verify there are no compile or test failures.