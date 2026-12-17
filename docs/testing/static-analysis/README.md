# Static analysis: real results (Section 5.3)

The captures in this folder show the real output of PMD 7.8.0 and Checkstyle 10.20.1 with the
project rulesets (`backend/config/`), run on the code **before** the refactoring (commit `e3513cb`)
and **after** it. The `.txt` files contain the same output as text.

| | Before (e3513cb) | After |
|---|---|---|
| PMD violations | 47 | 0 |
| Checkstyle warnings | 146 | 0 |

PMD before, by rule: MissingStaticMethodInNonInstantiatableClass 7, AvoidLiteralsInIfCondition 7,
CyclomaticComplexity 6, MissingSerialVersionUID 4, AvoidFieldNameMatchingMethodName 4,
GuardLogStatement 3, UseLocaleWithCaseConversions 2, PreserveStackTrace 2, NonExhaustiveSwitch 2,
LiteralsFirstInComparisons 2, and 1 each of UnusedPrivateMethod, OneDeclarationPerLine, NPathComplexity,
InvalidLogMessageFormat, CognitiveComplexity, AvoidReassigningLoopVariables, AvoidCatchingGenericException,
AbstractClassWithoutAbstractMethod.

Checkstyle before, by check: MagicNumber 77, NeedBraces 57, LineLength 10, MethodLength 1, IllegalCatch 1.

## The five major warnings (W1 to W5)

| | Warning (real output) | Fix in the code |
|---|---|---|
| W1 | `CsvFixtureParser.parse` CC 11, `parseRow` CC 10 and NPath 288, `parseHomeAway` CC 11; `FixtureImportService.validate` cognitive 16, CC 14 and 41 lines (MethodLength) | `parseRow` delegates to `parseDate`, `parseTime`, `requireText`, `parseHomeAway` (lookup table); `validate` split into `parse` and `check` |
| W2 | `AvailabilityService.forEvent` CC 11; `Absence` constructor CC 10 | counts with an `EnumMap`; static `Absence.checkRange` and `normaliseNote`; parent rule moved to `AuthorizationService.requireCanAnswerFor` |
| W3 | `NotificationService.safeDeliver` catches `RuntimeException` (AvoidCatchingGenericException + IllegalCatch) and only logs the message | channels throw `DeliveryException`; e-mail retried 3 times; failure stored in `delivery_failure` and counted with Micrometer |
| W4 | 77 magic numbers (`CallUp`, `Absence`, DTOs, entities...) | `FieldLimits` and named constants (`CallUp.MIN_SQUAD_SIZE`...) shared by entities, DTOs and tests |
| W5 | `PreserveStackTrace` in `FixtureImportService` and `ClubService`: the original exception was lost | `BusinessRuleException(code, message, cause)` keeps the cause |

## How to reproduce

```bash
cd backend
./mvnw pmd:check checkstyle:check          # with Maven (same rules as CI)
# or with the command-line tools, as in the captures:
pmd check -d src/main/java -R config/pmd-ruleset.xml -f text
java -jar checkstyle-10.20.1-all.jar -c config/checkstyle.xml src/main/java
```

To see the "before" state: `git worktree add ../before e3513cb`, copy `backend/config/` into it and run
the same commands there.
