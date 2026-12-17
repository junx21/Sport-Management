# ADR-19: Static analysis gate

- **Status:** Accepted
- **Context:** Code review alone did not catch complex methods, magic numbers or swallowed exceptions (Section 5.3).
- **Options considered:** (a) No gate, only reports; (b) PMD and Checkstyle with project rulesets that fail the build; (c) SonarCloud.
- **Outcome:** Option (b): PMD 7.8 and Checkstyle 10.20 run in `mvn verify` with the rulesets in `backend/config/`, and the build fails with any violation.
- **Impact:** The same rules run in the IDE and in CI and no external account is needed. Before the refactoring the code had 47 PMD violations and 146 Checkstyle warnings; now it has 0. SonarCloud stays as an option after the course.
- **Where in the code:** `backend/config/pmd-ruleset.xml`, `backend/config/checkstyle.xml`, `backend/pom.xml`.
