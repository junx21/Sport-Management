# ADR-11: Package organisation

- **Status:** Accepted
- **Context:** Five people work in parallel on different use cases. With one package per layer, every feature touches the same packages and every pull request conflicts with the others.
- **Options considered:** (a) Feature first, layer second (`callup/web`, `callup/application`...); (b) one package per layer (`controller`, `service`, `repository`).
- **Outcome:** Feature first. Each module (security, club, calendar, availability, callup, notification) has its own web, application, domain and persistence packages, plus `shared` for common types.
- **Impact:** Fewer merge conflicts and modules that could be extracted as services later (ADR-05). ArchUnit checks the layers and the absence of cycles between modules. It was adopted late: the first skeleton was layer first (Section 6.3.2).
- **Where in the code:** `backend/src/main/java/com/sportivo/*`, `ArchitectureTest`.
