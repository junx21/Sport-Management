# ADR-17: Notification channels

- **Status:** Accepted
- **Context:** Notifications are sent in-app and by e-mail, each user can disable e-mail for some templates, and new channels (push) are expected.
- **Options considered:** (a) One method with conditions for every channel; (b) Strategy pattern (`NotificationChannel`).
- **Outcome:** Strategy: `NotificationChannel` with `supports()` and `deliver()`, implemented by `InAppChannel` and `EmailChannel`. `NotificationService` loops over the channels.
- **Impact:** A new channel is a new class. A failing channel throws `DeliveryException`, which is recorded in `delivery_failure` without stopping the other channels (NFR-R3).
- **Where in the code:** `notification/application/NotificationChannel`, `notification/channel/*`, Section 4.2.2.
