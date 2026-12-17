# ADR-18: Domain event payload

- **Status:** Accepted
- **Context:** Listeners run after the commit, in another thread (ADR-06). In the first version the event carried the JPA entity and the listener failed with `LazyInitializationException` when it read a collection that had not been loaded (Section 6.3.1).
- **Options considered:** (a) The event carries the JPA entity; (b) the event carries only ids and values.
- **Outcome:** Option (b): events are records with ids and values (for example `CallUpPublished(callUpId, eventId, affectedPlayerIds, occurredAt)`). The affected players are calculated inside the transaction, and the listener loads what it needs in its own transaction.
- **Impact:** Listeners never touch a closed persistence context. Uncaught errors in asynchronous listeners are logged with the thread and the event by `AsyncErrorLogger` (`AsyncConfig`).
- **Where in the code:** `callup/domain/CallUpPublished`, `notification/listener/*`, `shared/config/AsyncConfig`.
