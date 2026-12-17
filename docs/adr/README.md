# Architecture Decision Records

Format: Context → Options considered → Outcome and impact. ADR-01 to ADR-09 come from the architectural design (Section 3.3); ADR-10 to ADR-20 were taken during implementation and testing (Sections 4 to 6). Section 6.1 of the report summarises all of them.

A decision is never deleted: when it changes it is marked **Amended** or **Superseded** and the reason is written below it.

## Architectural decisions (Section 3)

- [ADR-01: Back-end framework](ADR-01-back-end-framework.md)
- [ADR-02: Front-end framework](ADR-02-front-end-framework.md)
- [ADR-03: Database](ADR-03-database.md) — Amended (Sprint 4)
- [ADR-04: Authentication and authorisation](ADR-04-authentication-authorisation.md)
- [ADR-05: Architectural style](ADR-05-architectural-style.md)
- [ADR-06: Asynchronous notifications](ADR-06-asynchronous-notifications.md)
- [ADR-07: Real-time availability updates](ADR-07-real-time-availability-updates.md) — Amended (Sprint 6, then SSE)
- [ADR-08: Deployment and CI](ADR-08-deployment-ci.md)
- [ADR-09: Testing strategy](ADR-09-testing-strategy.md)

## Implementation and process decisions (Sections 4 to 6)

- [ADR-10: Build tool](ADR-10-build-tool.md)
- [ADR-11: Package organisation](ADR-11-package-organisation.md)
- [ADR-12: Primary keys](ADR-12-primary-keys.md)
- [ADR-13: Storage of enumerations](ADR-13-storage-of-enumerations.md)
- [ADR-14: Where business rules are enforced](ADR-14-where-business-rules-are-enforced.md)
- [ADR-15: Right to erasure (GDPR)](ADR-15-right-to-erasure.md)
- [ADR-16: Life cycle of a call-up](ADR-16-life-cycle-of-a-call-up.md)
- [ADR-17: Notification channels](ADR-17-notification-channels.md)
- [ADR-18: Domain event payload](ADR-18-domain-event-payload.md)
- [ADR-19: Static analysis gate](ADR-19-static-analysis-gate.md)
- [ADR-20: Flyway migration naming](ADR-20-flyway-migration-naming.md)
