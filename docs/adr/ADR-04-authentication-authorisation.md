# ADR-04: Authentication and authorisation

- **Status:** Accepted
- **Context:** Three roles plus ownership rules (parent → own children only); front end and API on different domains; highest technical risk of the project.
- **Options considered:** (a) stateless JWT with Spring Security; (b) server-side sessions with cookies; (c) external identity provider (Auth0 / Keycloak).
- **Outcome:** JWT (60-min access token + rotating refresh token) with a central AuthorizationService.
- **Impact:** Stateless API that scales horizontally; revocation is harder, mitigated by short expiry and refresh-token rotation with reuse detection.
- **Where in the code:** `security` module: `JwtService`, `AuthService`, `AuthorizationService`, `AuthorizationIntegrationTest`.
