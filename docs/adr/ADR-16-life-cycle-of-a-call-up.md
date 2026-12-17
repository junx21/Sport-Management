# ADR-16: Life cycle of a call-up

- **Status:** Accepted
- **Context:** A call-up goes through DRAFT, PUBLISHED, LINED_UP and CANCELLED, and each state allows different operations. With flags and if blocks, illegal transitions are easy to miss.
- **Options considered:** (a) Status flags and if blocks in the service; (b) State pattern with a sealed interface; (c) Spring Statemachine.
- **Outcome:** State pattern: `CallUpState` is a sealed interface implemented by `Draft`, `Published`, `LinedUp` and `Cancelled`; every operation not allowed in a state throws `IllegalCallUpTransition`.
- **Impact:** Illegal transitions cannot happen and every state is tested in milliseconds without Spring (UT-01 to UT-05). Spring Statemachine was rejected as too heavy for four states.
- **Where in the code:** `callup/domain`, `CallUpStateTest`, Section 4.2.3.
