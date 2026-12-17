package com.sportivo.notification.application;

import com.sportivo.calendar.application.EventView;

import java.util.HashMap;
import java.util.Map;

/** Placeholders of the templates that talk about an event. */
public final class EventData {

    private EventData() {
    }

    public static Map<String, Object> of(EventView e) {
        Map<String, Object> data = new HashMap<>();
        data.put("team", e.teamName());
        data.put("title", e.isMatch() ? e.teamName() + " - " + e.opponent() : e.teamName());
        data.put("opponent", e.opponent() == null ? "" : e.opponent());
        data.put("date", e.startsAt());
        data.put("venue", e.venue());
        data.put("deadline", e.availabilityDeadline());
        return data;
    }

    public static String path(Long eventId) {
        return "/events/" + eventId;
    }
}
