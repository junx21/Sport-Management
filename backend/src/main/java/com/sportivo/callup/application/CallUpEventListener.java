package com.sportivo.callup.application;

import com.sportivo.calendar.domain.EventCancelled;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** When a match is cancelled, its call-up is cancelled in the same transaction. */
@Component
public class CallUpEventListener {

    private final CallUpService callUps;

    public CallUpEventListener(CallUpService callUps) {
        this.callUps = callUps;
    }

    @EventListener
    public void on(EventCancelled event) {
        callUps.cancelIfExists(event.eventId());
    }
}
