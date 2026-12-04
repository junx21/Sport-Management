# ADR-03: Database

- **Status:** Accepted
- **Context:** Strongly relational data (clubs, teams, events, availability, M:N links) with integrity rules and transactions.
- **Options considered:** (a) PostgreSQL 16; (b) MySQL 8; (c) MongoDB.
- **Outcome:** PostgreSQL, with Flyway migrations and H2 for fast repository tests.
- **Impact:** Foreign keys and constraints enforce business rules at database level. Risk: H2/PostgreSQL dialect differences, mitigated by running every integration test on PostgreSQL 16 with Testcontainers.
- **Where in the code:** `backend/src/main/resources/db/migration/V1__init.sql`, `TestcontainersConfiguration`, `EventRepositoryH2Test`.
