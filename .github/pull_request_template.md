## What does this change?

## Related use case / requirement
<!-- e.g. UC-10, NFR-S1, ADR-06 -->

## Checklist
- [ ] Tests added or updated (authorisation rules have an integration test asserting 403)
- [ ] Schema changes only through a new Flyway migration (NFR-M4)
- [ ] `docs/openapi.yaml` updated and `npm run generate:api` run if an endpoint changed
- [ ] New UI text in both `es.json` and `en.json` (NFR-U3)
- [ ] No secrets or personal data in the code or the logs
