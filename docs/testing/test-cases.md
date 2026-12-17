# Test cases of Section 5.2 and where they are automated

Each row links a case of the report (Tables 5.4, 5.5 and 5.6) to the test that runs it in CI.
Paths are relative to `backend/src/test/java/com/sportivo/` unless they start with `frontend/` or `.github/`.

## Unit tests (Table 5.4)

| ID | Case | Automated in |
|---|---|---|
| UT-01 | Publish a draft with a valid squad size | `callup/CallUpStateTest.draftPublishesWithElevenToEighteenPlayers`, `firstPublicationNotifiesEverybody` |
| UT-02 | Reject a call-up below the minimum size | `callup/CallUpStateTest.cannotPublishWithTenPlayers` |
| UT-03 | No line-up for a draft call-up (State pattern) | `callup/CallUpStateTest.lineUpIsNotAllowedForADraft` |
| UT-04 | Exactly one goalkeeper | `callup/CallUpStateTest.lineUpNeedsExactlyOneGoalkeeper` |
| UT-05 | A cancelled call-up cannot be cancelled again | `callup/CallUpStateTest.cancelledIsFinal` |
| UT-06 | "Not available" needs a reason | `domain/DomainRulesTest.notAvailableNeedsAReason` |
| UT-07 | Absence covers both limits of its range | `domain/DomainRulesTest.absenceRangeRules` |
| UT-08 | Absence longer than 180 days is rejected | `domain/DomainRulesTest.absenceRangeRules` |
| UT-09 | Parse a valid CSV row | `calendar/CsvFixtureParserTest` (UT-09) |
| UT-10 | Report every error of an invalid row | `calendar/CsvFixtureParserTest` (UT-10) |
| UT-11 | E-mail channel respects preferences | `notification/NotificationChannelsTest` (UT-11) |
| UT-12 | In-app channel cannot be disabled | `notification/NotificationChannelsTest` (UT-12) |
| UT-13 | Player cannot answer after the deadline | `availability/AvailabilityServiceTest` |
| UT-14 | Access token expires after 60 minutes | `security/JwtServiceTest` |
| UT-15 | Availability buttons send the answer (MSW) | `frontend/src/features/availability/AvailabilityButtons.test.tsx` |

## Integration tests (Table 5.5), Testcontainers PostgreSQL 16

| ID | Case | Automated in |
|---|---|---|
| IT-01 | Login with valid credentials | `security/AuthIntegrationTest.registerLoginAndUseTheToken` |
| IT-02 | Account locked after 5 failed logins | `security/AuthIntegrationTest.wrongPasswordGivesAGenericErrorAndFiveFailuresLockTheAccount` |
| IT-03 | Parent answers for own child | `availability/AvailabilityIntegrationTest.parentAnswersAndTheCoachSeesTheLiveCount` |
| IT-04 | Other family / player / coach cannot answer | `security/AuthorizationIntegrationTest.forbiddenRolesGet403AndNothingIsStored` |
| IT-05 | Medical reason hidden from other players | `security/AuthorizationIntegrationTest.anotherPlayerDoesNotSeeTheMedicalReason` |
| IT-06 | Import of 50 rows in < 5 s | `calendar/CalendarIntegrationTest.fiftyRowImportIsFast` |
| IT-07 | Import is atomic | `calendar/CalendarIntegrationTest.csvImportShowsAPreviewAndIsAtomic` |
| IT-08 | Only called-up players in the line-up (composite FK) | `callup/CallUpIntegrationTest` (IT-08) |
| IT-09 | Mail failure does not block a call-up | `callup/CallUpIntegrationTest` (IT-09) |
| IT-10 | Concurrent edits, optimistic locking | `callup/CallUpIntegrationTest` (IT-10) |
| IT-11 | Only one reminder per player and event | `notification/NotificationIntegrationTest` (IT-11) |
| IT-12 | Date-range absence marks every event | `availability/AvailabilityIntegrationTest.aDateRangeAbsenceMarksEveryEventAndCancellingItRestoresThem` |
| IT-13 | Flyway on an empty database | `architecture/SchemaIntegrationTest` (21 tables: the 20 of the report + `delivery_failure`) |
| IT-14 | Layered architecture rules | `architecture/ArchitectureTest` |

## System tests (Table 5.6)

| ID | Case | Where |
|---|---|---|
| ST-01 | Parent answers in ≤ 2 taps | `frontend/e2e/smoke.spec.ts` (UC-08), manual check from the notification |
| ST-02 | Coach publishes, family sees it (Figure 5.3) | `frontend/e2e/smoke.spec.ts` (UC-10 then UC-12) |
| ST-03 | Editing a match notifies the squad | `calendar/CalendarIntegrationTest.editingAnEventNotifiesTheSquad` + manual timing on staging |
| ST-04 | API latency under load | `perf/load-test.js`, `.github/workflows/load-test.yml` (needs staging) |
| ST-05 | Lighthouse performance and accessibility | `lighthouse` job of `.github/workflows/ci.yml` |
| ST-06 | OWASP ZAP baseline | `.github/workflows/security.yml` (needs staging URL) |
| ST-07 | Count updates in < 2 s | manual, two devices; fix in ADR-07 (`CALLUP_POLL_MS`) |
| ST-08 | Call-up and line-up in < 5 min | manual usability session with 3 coaches |

## Running them

```bash
cd backend && ./mvnw verify        # UT + IT (Docker needed), JaCoCo, PMD, Checkstyle
cd frontend && npm run coverage    # UT-15 and the other component tests
cd frontend && npm run e2e         # ST-01 / ST-02 against docker compose
```
