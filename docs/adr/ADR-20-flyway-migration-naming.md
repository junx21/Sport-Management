# ADR-20: Flyway migration naming

- **Status:** Accepted
- **Context:** Two members created a migration with the same version number in parallel branches and Flyway refused to start on the other machines (Section 6.3.2).
- **Options considered:** (a) Sequential numbers V1, V2...; (b) timestamp versions `VyyyyMMddHHmm__description.sql`.
- **Outcome:** Timestamps for every migration after `V1__init.sql`, for example `V202612011030__delivery_failure.sql`. The demo data of the `dev` profile lives apart in `db/seed`.
- **Impact:** Two branches can no longer create the same version. `MigrationNamingTest` fails the build if a new migration does not follow the rule.
- **Where in the code:** `backend/src/main/resources/db/migration`, `MigrationNamingTest`.
