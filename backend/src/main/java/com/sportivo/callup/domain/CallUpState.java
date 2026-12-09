package com.sportivo.callup.domain;

/**
 * State pattern (Section 4.2.3, Table 4.3). Each state implements the operations it
 * allows; the default implementation rejects them. Sealed: these four classes are the
 * only possible states.
 */
public sealed interface CallUpState permits Draft, Published, LinedUp, Cancelled {

    default CallUpState saveDraft(CallUp callUp) {
        throw new IllegalCallUpTransition("save as draft", status());
    }

    default CallUpState publish(CallUp callUp) {
        throw new IllegalCallUpTransition("publish", status());
    }

    default CallUpState publishLineUp(CallUp callUp) {
        throw new IllegalCallUpTransition("publish a line-up for", status());
    }

    default CallUpState cancel(CallUp callUp) {
        return new Cancelled();
    }

    /** Can the coach change the called-up players in this state? */
    default boolean canChangePlayers() {
        return false;
    }

    default boolean visibleToPlayers() {
        return true;
    }

    CallUpStatus status();
}
