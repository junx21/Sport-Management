package com.sportivo.callup.domain;

/** Name of the state stored in the status column; the state object is rebuilt on load. */
public enum CallUpStatus {
    DRAFT, PUBLISHED, LINED_UP, CANCELLED;

    public CallUpState toState() {
        return switch (this) {
            case DRAFT -> new Draft();
            case PUBLISHED -> new Published();
            case LINED_UP -> new LinedUp();
            case CANCELLED -> new Cancelled();
        };
    }
}
