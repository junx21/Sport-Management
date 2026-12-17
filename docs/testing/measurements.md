# Real measurements (Section 5.2.3, "Actual Result")

Only numbers that were really measured are written here, with where and when. CI times come from the
`[measure]` lines that the tests print (search for `[measure]` in the log of the job "Back end").

| Case | What | Result | Where / when |
|---|---|---|---|
| ST-05 | Lighthouse 12.8, mobile 360 px, simulated throttling, login page of the production build | Performance 98, Accessibility 100, Best practices 100, SEO 91; FCP 1.9 s, LCP 1.9 s, TBT 100 ms, CLS 0 | local `vite preview`, 17/12/2026. Thresholds of `lighthouserc.json` (perf ≥ 85, a11y ≥ 90) also pass in CI. **To do:** repeat on the Vercel URL |
| ST-06 | OWASP ZAP baseline against the API (`/v3/api-docs`) | 0 fail, 0 warnings, 66 rules passed, 2 ignored (10049 non-storable content, 10111 authentication request identified) | CI job "OWASP ZAP baseline", local API in the runner, 17/12/2026. **To do:** repeat on staging |
| IT-01 | Login answered (BCrypt cost 10 included) | 83–84 ms | CI, `[measure]` line of `AuthIntegrationTest`, 17/12/2026 |
| IT-06 / NFR-P3 | 50-row CSV import | 313–393 ms (limit 5 s) | CI, `CalendarIntegrationTest`, 17/12/2026 |
| ST-03 / G5 (back end) | Edit of a match → in-app notification stored | 119–122 ms (limit 5 s) | CI, `CalendarIntegrationTest`, 17/12/2026 |
| ST-07 / G3 (back end) | Answer → message pushed to the coach's open screen (SSE) | 121 ms (limit 2 s) | CI, `AvailabilityStreamIntegrationTest`, 17/12/2026 |
| NFR-M1 | Back-end line coverage (JaCoCo) | ≥ 70 % gate passes | CI |
| NFR-M1 | Front-end line coverage (Vitest v8) | 90.6 % lines (gate 60 %) | local, 17/12/2026 |
| NFR-M2/M3 | PMD / Checkstyle | 47 → 0 and 146 → 0 | see `static-analysis/` |
| ST-01, ST-09; ST-03 and ST-07 end to end in the browser | — | **pending** | team (Playwright `system.spec.ts`), see `docs/testing/test-cases.md` |
| G5 delivery rate (≥ 99 % e-mail) | — | **pending**: measured in production with the "Delivery rate" page (managers) | `delivery_stats`, two weeks after deploying |
| ST-04 (local) | k6, 30 s ramp-up, 5 min at 100 VUs, 15 s ramp-down | p95 3.71 ms, 0 % failed requests | local run on one laptop, no network latency, 17/12/2026 — `perf/results/ST-04-local-2026-12-17.md` |
| ST-04 (staging) | the same against Render | **pending** (needs staging) | workflow "Load test" |
| NFR-R2 | Backup and restore drill | see the drill log | `docs/runbooks/backup-restore.md`, 17/12/2026 |
| ST-08 | Usability with 3 coaches | **pending** (needs people) | — |

Note on ST-05: the report's target "LCP < 1.5 s" is not met under Lighthouse's simulated slow 4G (1.9 s);
the observed LCP without throttling was 0.27 s. Since 17/12/2026 the pages are lazy-loaded, which reduced
the first JavaScript bundle from 445 KB to 391 KB.
