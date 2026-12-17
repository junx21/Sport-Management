<!--
Title in Conventional Commits format: feat: / fix: / test: / docs: / refactor: / chore: / ci:
Example: "feat(callup): publish the line-up (UC-11)". Section 6.3.2, rule 5.
-->

## What does this change?

## Use case / requirement / decision
<!-- Every pull request links what it implements, e.g. UC-10, NFR-S1, ADR-06, ST-07, #12 -->

## How was it tested?
<!-- Test ids (UT-xx, IT-xx, ST-xx) or the manual steps you followed -->

## Checklist
- [ ] Tests added or updated (authorisation rules have an integration test asserting 403)
- [ ] Schema changes only through a new Flyway migration named `VyyyyMMddHHmm__description.sql` (ADR-20)
- [ ] Shared files (SecurityConfig, application.yml, `shared` package) changed in a dedicated small PR (Section 6.3.2, rule 3)
- [ ] `docs/openapi.yaml` updated and `npm run generate:api` run if an endpoint changed
- [ ] New UI text in both `es.json` and `en.json` (NFR-U3)
- [ ] Decisions taken in a meeting written as an ADR or an issue (Section 6.3.2, rule 4)
- [ ] No secrets or personal data in the code or the logs
