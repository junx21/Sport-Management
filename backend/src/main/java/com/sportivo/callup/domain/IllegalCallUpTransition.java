package com.sportivo.callup.domain;

import com.sportivo.shared.domain.ConflictException;

/** Converted into 409 Conflict by GlobalExceptionHandler (Section 4.2.3). */
public class IllegalCallUpTransition extends ConflictException {

    private static final long serialVersionUID = 1L;

    public IllegalCallUpTransition(String action, CallUpStatus status) {
        super("ILLEGAL_CALL_UP_TRANSITION", "Cannot " + action + " a call-up in state " + status);
    }
}
