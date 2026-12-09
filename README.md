# Sportivo

Management tool for amateur football clubs: a shared calendar, structured availability,
date-range absences, call-ups and line-ups, and notifications. It replaces the organisational
part of the club's WhatsApp group, with a strict parent–child permission model.

Software Engineering project · Jun Xu Cheng, Jaime Cañas Manso, Luis Crespo García,
Roberto Cárdenas Hernández, Carlos Lejo González.

## Quick start (NFR-PO1)

```bash
cp .env.example .env          # optional: set JWT_SECRET (openssl rand -base64 48)
docker compose up --build
```

| Service | URL |
|---|---|
| Front end (React) | http://localhost:5173 |
| API (Spring Boot) | http://localhost:8080 · Swagger UI: http://localhost:8080/swagger-ui.html |
| E-mails sent by the API (Mailpit) | http://localhost:8025 |
| PostgreSQL 16 | localhost:5432 (sportivo / sportivo) |

Demo users (only in the `dev` profile), password **`Sportivo2026`**:

| E-mail | Role |
|---|---|
| manager@sportivo.com | Club manager |
| coach@sportivo.com | Coach of "Infantil A" |
| player@sportivo.com | Adult player |
| parent@sportivo.com | Parent of Lucas Martín (under 14) |

## Repository layout (Section 4.1.1)

```
backend/     Spring Boot 3 API (Java 21, Maven Wrapper)
frontend/    React + TypeScript + Vite
docs/        ADRs, UML (PlantUML), ERD, openapi.yaml, runbooks
perf/        k6 load test (NFR-P1)
scripts/     database backup and restore (NFR-R2)
.github/     CI, security scans, backups, Dependabot
```

The back end is a modular monolith organised by feature (`club`, `calendar`, `availability`,
`callup`, `notification`) plus `security` and `shared`; each module has `web`, `application`,
`domain` and `persistence` layers. The rules are checked by `ArchitectureTest` (ArchUnit).

## Development

```bash
# back end (needs Docker for the Testcontainers integration tests)
cd backend && ./mvnw verify            # tests + ArchUnit + JaCoCo (>= 70 %) + PMD + Checkstyle
./mvnw pmd:check checkstyle:check     # static analysis only (rules in backend/config/)
./mvnw spring-boot:run                 # needs PostgreSQL: docker compose up -d db mail

# front end
cd frontend && npm ci
npm run dev                            # proxy /api -> http://localhost:8080
npm run lint && npm run coverage       # ESLint (+ i18n rule) and Vitest (>= 60 %)
npm run generate:api                   # TypeScript types from docs/openapi.yaml
npm run e2e                            # Playwright smoke tests against docker compose
```

## Traceability

| Requirement | Where |
|---|---|
| UC-01 … UC-14 | `backend/src/main/java/com/sportivo/<module>` and `frontend/src/features/<module>` |
| NFR-S1 central authorisation | `security/application/AuthorizationService`, `AuthorizationIntegrationTest` |
| NFR-S2 BCrypt 10, JWT 60 min | `SecurityConfig`, `JwtService`, `AuthIntegrationTest` |
| NFR-S3 OWASP | `.github/workflows/security.yml` (Dependency-Check, ZAP, npm audit) |
| NFR-S4 HTTPS, CORS | `SecurityConfig`, `application-prod.yml`, `frontend/vercel.json` |
| NFR-R2 backups | `.github/workflows/backup.yml`, `docs/runbooks/backup-restore.md` |
| NFR-R3 mail failures | `EmailChannel` (@Retryable), `NotificationIntegrationTest` |
| NFR-M1 coverage | JaCoCo in `pom.xml`, Vitest thresholds in `vite.config.ts` |
| NFR-M2 layers | `ArchitectureTest` |
| NFR-M3 reviewed PRs | `.github/workflows/ci.yml`, `CODEOWNERS`, branch protection |
| NFR-M4 Flyway | `db/migration`, applied to an empty database in every CI run |
| NFR-P1 / P2 / P3 | `perf/load-test.js`, Lighthouse job, `CalendarIntegrationTest.fiftyRowImportIsFast` |
| NFR-U1 / U2 / U3 | one-tap answers, mobile-first CSS from 360 px, `es.json` / `en.json` + i18n lint |
| NFR-L1 / L2 | `docs/runbooks/privacy-checklist.md` |
| ADR-01 … ADR-09 | `docs/adr/` |

## Deployment (ADR-08)

- **API + PostgreSQL:** Render blueprint `render.yaml` (auto-deploy from `main`).
- **Front end:** Vercel with root directory `frontend/` (`vercel.json`), env `VITE_API_BASE_URL=https://<api>.onrender.com`.
