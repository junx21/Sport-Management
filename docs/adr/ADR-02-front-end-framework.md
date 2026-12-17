# ADR-02: Front-end framework

- **Status:** Accepted
- **Context:** A responsive, mobile-first SPA with role-dependent screens, built by several people in parallel.
- **Options considered:** (a) React + TypeScript + Vite; (b) Angular; (c) server-rendered Thymeleaf pages.
- **Outcome:** React + TypeScript + Vite.
- **Impact:** Clear client–server separation; DTO types are kept in sync by generating them from the OpenAPI spec.
- **Where in the code:** `frontend/`, `docs/openapi.yaml`, `npm run generate:api`, `OpenApiContractTest`.
