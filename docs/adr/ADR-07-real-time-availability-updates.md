# ADR-07: Real-time availability updates

- **Status:** Accepted
- **Context:** The coach should see the availability count update without reloading (G3: under 2 s).
- **Options considered:** (a) WebSockets / STOMP; (b) Server-Sent Events; (c) short polling every 10 s with TanStack Query.
- **Outcome:** Polling every 10 s with TanStack Query on the event and call-up screens only; SSE as future improvement.
- **Impact:** No persistent connections on the free tier; slightly more requests, within NFR-P1.
- **Where in the code:** `frontend/src/features/availability/api.ts` (`POLL_MS`), `callup/api.ts`.
