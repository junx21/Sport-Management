# ADR-08: Deployment and CI

- **Status:** Accepted
- **Context:** Zero budget, identical environments for every member, every PR tested.
- **Options considered:** (a) Docker Compose + Render (API) + Vercel (front) + GitHub Actions; (b) a single VPS; (c) Heroku.
- **Outcome:** Option (a).
- **Impact:** Free hosting, automatic deploys from main, reproducible local setup (NFR-PO1). Trade-off: free-tier cold starts of 30–60 s, excluded from NFR-R1.
- **Where in the code:** `docker-compose.yml`, `render.yaml`, `frontend/vercel.json`, `.github/workflows/`.
