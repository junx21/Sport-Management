# ADR-05: Architectural style

- **Status:** Accepted
- **Context:** Five developers, one club, 16 weeks, free-tier hosting.
- **Options considered:** (a) layered modular monolith; (b) microservices.
- **Outcome:** Layered modular monolith, organised by feature first and by layer second.
- **Impact:** One deployable and one pipeline, simple transactions; module boundaries (checked by ArchUnit) keep later extraction possible.
- **Where in the code:** `ArchitectureTest`.
