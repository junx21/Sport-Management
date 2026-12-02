# ADR-01: Back-end framework

- **Status:** Accepted
- **Context:** The API needs REST endpoints, ORM, role-based security and testability; the team knows Java and has 16 weeks.
- **Options considered:** (a) Java 21 + Spring Boot 3; (b) Node.js + NestJS; (c) Python + Django REST Framework.
- **Outcome:** Spring Boot 3. It integrates Web, Data JPA and Security out of the box and the team already knows Java.
- **Impact:** Faster start and mature testing support; cost is higher memory use and slower cold starts on Render's free tier.
- **Where in the code:** `backend/pom.xml` (parent `spring-boot-starter-parent` 3.5.x, Java 21).
