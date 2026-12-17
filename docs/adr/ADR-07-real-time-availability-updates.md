# ADR-07: Real-time availability updates

- **Status:** Amended (Sprint 6, after ST-07)
- **Context:** The coach should see the availability count update without reloading (G3: under 2 s).
- **Options considered:** (a) WebSockets / STOMP; (b) Server-Sent Events; (c) short polling every 10 s with TanStack Query.
- **Outcome:** Polling with TanStack Query on the event and call-up screens only, and only while the tab is visible (`refetchIntervalInBackground: false`). After ST-07 (Section 5.1.3) showed that 10 s on the call-up screen missed the G3 target of 2 s, the call-up screen polls every 1.5 s (`CALLUP_POLL_MS`); the event screen keeps 10 s (`POLL_MS`). SSE remains a future improvement.
- **Impact:** No persistent connections on the free tier. One coach with the call-up open sends about 40 light requests per minute, within NFR-P1 and the k6 profile of ST-03.
- **Where in the code:** `frontend/src/features/availability/api.ts` (`POLL_MS`, `CALLUP_POLL_MS`), `callup/api.ts`.
