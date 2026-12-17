# ADR-14: Where business rules are enforced

- **Status:** Accepted
- **Context:** Some rules must never be broken even if the code has a bug or two requests arrive at the same time (for example, only called-up players can be in the line-up).
- **Options considered:** (a) Only in Java; (b) database constraints where possible plus checks in the services.
- **Outcome:** Option (b). The database enforces what it can express: CHECK constraints, unique indexes and the composite foreign key of `line_up_slot` to `call_up_player`. Rules that need to count rows or know the current user stay in the services and entities.
- **Impact:** A bug in a service cannot store invalid data (IT-08). Error messages for the user still come from the Java checks, which run first.
- **Where in the code:** `V1__init.sql`, `CallUp`, `CallUpIntegrationTest` (IT-08).
