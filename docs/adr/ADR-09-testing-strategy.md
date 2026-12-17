# ADR-09: Testing strategy

- **Status:** Accepted
- **Context:** Authorisation errors are a data-protection problem, so they must be caught automatically.
- **Options considered:** (a) unit tests only; (b) unit + integration tests with Spring Boot Test, Testcontainers and ArchUnit; (c) full end-to-end tests with Playwright for every flow.
- **Outcome:** Option (b), plus a small Playwright smoke suite for login, answering availability and publishing a call-up.
- **Impact:** High confidence in permissions at reasonable cost; CI stays under about 10 minutes.
- **Where in the code:** `backend/src/test`, `frontend/src/**/*.test.tsx`, `frontend/e2e/smoke.spec.ts`.
