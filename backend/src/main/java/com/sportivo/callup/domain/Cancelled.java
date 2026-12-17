package com.sportivo.callup.domain;

/** Final state: shown as cancelled, nothing can be changed. */
final class Cancelled implements CallUpState {

    @Override
    public CallUpState cancel(CallUp callUp) {
        throw new IllegalCallUpTransition("cancel", status());
    }

    @Override
    public CallUpStatus status() {
        return CallUpStatus.CANCELLED;
    }
}
