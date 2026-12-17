# ADR-10: Build tool

- **Status:** Accepted
- **Context:** The back end needs a reproducible build that every member can run the same way, on any machine and in CI, without installing a build tool by hand.
- **Options considered:** (a) Maven with the Maven Wrapper; (b) Gradle.
- **Outcome:** Maven with the Wrapper (`./mvnw`). It is declarative, the five members already know it and it is the default of Spring Initializr. Every dependency version comes from the Spring Boot BOM, so the versions of Spring, Hibernate and Jackson always match.
- **Impact:** One command builds, tests and analyses the project (`./mvnw verify`). Builds are slower than Gradle's incremental builds, which is not a problem for a project of this size.
- **Where in the code:** `backend/pom.xml`, `backend/mvnw`, `.github/workflows/ci.yml`.
