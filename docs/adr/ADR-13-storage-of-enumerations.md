# ADR-13: Storage of enumerations

- **Status:** Accepted
- **Context:** Many columns hold a value of a closed list (roles, event type, availability status, call-up status...).
- **Options considered:** (a) VARCHAR with a CHECK constraint; (b) native PostgreSQL ENUM types; (c) ordinal integers.
- **Outcome:** VARCHAR + CHECK, mapped with `@Enumerated(EnumType.STRING)`.
- **Impact:** The value is readable in the database, it works the same in PostgreSQL and in H2, and adding a value is a one-line migration. Ordinals were rejected because reordering the Java enum would silently corrupt the data.
- **Where in the code:** `V1__init.sql` (CHECK constraints), `FieldLimits.ENUM`.
