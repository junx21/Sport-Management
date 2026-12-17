# GDPR / LOPDGDD checklist (NFR-L1, NFR-L2)

| Requirement | How it is met | Verified by |
|---|---|---|
| Guardian consent for minors under 14 | `parent_link.consent_at`; the API rejects a child without `guardianConsent` | `ClubFlowIntegrationTest.parentRegistersAChildAndTheCoachApproves` |
| Players under 14 have no login | `UNDER_14` rule when accepting a PLAYER invitation | `ClubFlowIntegrationTest.playersUnder14CannotHaveTheirOwnAccount` |
| Right of erasure (user) | `DELETE /api/me` anonymises the user and the linked player | `AuthIntegrationTest.rightToErasureAnonymisesTheAccount` |
| Right of erasure (child) | `DELETE /api/players/{id}/personal-data` by the family or coach | `ClubFlowIntegrationTest.familyCanEraseTheChildsData` |
| Medical reasons only for coach and family | `AuthorizationService.canSeeMedicalReason` filters the DTOs | `AuthorizationIntegrationTest.medicalReasonsAreVisibleOnlyToTheCoachAndTheFamily` |
| No cross-family data access | central `AuthorizationService`, 403 tests per endpoint | `AuthorizationIntegrationTest` |
| Data minimisation | only the data of Table 4.4; no phone numbers | schema review |
| No data sent to third parties from the browser | no external fonts, analytics or CDNs | `frontend/index.html`, `index.css` |
| Tokens and invitations | only SHA-256 hashes stored | `V1__init.sql` |
| Privacy notice and record of processing | **to be written by the team** (not code) | — |
