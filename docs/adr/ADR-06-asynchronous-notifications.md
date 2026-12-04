# ADR-06: Asynchronous notifications

- **Status:** Accepted
- **Context:** E-mail sending is slow and can fail; publishing a call-up must stay fast (NFR-P1, NFR-R3).
- **Options considered:** (a) synchronous sending inside the request; (b) Spring application events + @Async + @TransactionalEventListener; (c) external message broker.
- **Outcome:** Spring events with @Async after commit.
- **Impact:** Request latency independent of the mail provider, no extra infrastructure. Trade-off: in-memory events are lost on restart; mitigated by storing in-app notifications in the database first.
- **Where in the code:** `notification.listener`, `notification.channel`, `NotificationIntegrationTest`.
