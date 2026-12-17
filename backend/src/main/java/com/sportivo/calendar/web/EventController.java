package com.sportivo.calendar.web;

import com.sportivo.calendar.application.EventService;
import com.sportivo.calendar.application.EventView;
import com.sportivo.calendar.web.dto.EventRequest;
import com.sportivo.calendar.web.dto.ResultRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/** UC-05 and UC-07. */
@Tag(name = "Calendar")
@RestController
public class EventController {

    private final EventService events;

    public EventController(EventService events) {
        this.events = events;
    }

    @GetMapping("/api/events")
    public List<EventView> calendar(@RequestParam Instant from, @RequestParam Instant to,
                                    @RequestParam(required = false) Long teamId) {
        return events.calendar(from, to, teamId);
    }

    @GetMapping("/api/events/{eventId}")
    public EventView get(@PathVariable Long eventId) {
        return events.get(eventId);
    }

    @PostMapping("/api/teams/{teamId}/events")
    @ResponseStatus(HttpStatus.CREATED)
    public List<EventView> create(@PathVariable Long teamId, @Valid @RequestBody EventRequest req) {
        return events.create(teamId, req.toCommand());
    }

    @PutMapping("/api/events/{eventId}")
    public EventView update(@PathVariable Long eventId, @Valid @RequestBody EventRequest req) {
        return events.update(eventId, req.toCommand());
    }

    @PutMapping("/api/events/{eventId}/result")
    public EventView recordResult(@PathVariable Long eventId, @Valid @RequestBody ResultRequest req) {
        return events.recordResult(eventId, req.goalsFor(), req.goalsAgainst());
    }

    @PostMapping("/api/events/{eventId}/cancel")
    public EventView cancel(@PathVariable Long eventId) {
        return events.cancel(eventId);
    }
}
