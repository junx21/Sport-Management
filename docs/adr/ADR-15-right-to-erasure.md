# ADR-15: Right to erasure (GDPR)

- **Status:** Accepted
- **Context:** Users can ask to delete their account (GDPR art. 17), but call-ups, line-ups and availability history refer to them and must stay consistent for the rest of the team.
- **Options considered:** (a) Delete the user row and cascade; (b) anonymise the personal columns.
- **Outcome:** Anonymise: the e-mail, name and password of the user are replaced and the person can no longer be identified; the rows of history keep working.
- **Impact:** The history of the team stays consistent and no foreign key breaks. The erased user publishes `UserErased`, so the club module anonymises the player data too.
- **Where in the code:** `AccountService.eraseMyAccount`, `UserErasedListener`, `docs/runbooks/privacy-checklist.md`.
