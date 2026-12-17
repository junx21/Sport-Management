# ADR-12: Primary keys

- **Status:** Accepted
- **Context:** Every table needs a surrogate key that is compact, fast to index and easy to use in URLs.
- **Options considered:** (a) `BIGINT GENERATED ALWAYS AS IDENTITY`; (b) UUID.
- **Outcome:** BIGINT identity columns, mapped to `Long` in the entities.
- **Impact:** 8 bytes per key and compact indexes. Ids are predictable, which is acceptable because every request goes through `AuthorizationService` (ADR-04): knowing an id does not give access to the data.
- **Where in the code:** `V1__init.sql`, `BaseEntity`.
