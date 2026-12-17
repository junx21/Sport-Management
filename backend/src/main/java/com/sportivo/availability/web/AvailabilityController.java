package com.sportivo.availability.web;

import com.sportivo.availability.application.AnswerCommand;
import com.sportivo.availability.application.AvailabilityService;
import com.sportivo.availability.application.AvailabilityViews.EventAvailability;
import com.sportivo.availability.application.AvailabilityViews.PlayerAnswer;
import com.sportivo.availability.web.dto.AvailabilityDtos.AnswerRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.List;

/** UC-08 Answer availability for an event. */
@Tag(name = "Availability")
@RestController
public class AvailabilityController {

    private final AvailabilityService availability;
    private final AvailabilityStream liveCounts;

    public AvailabilityController(AvailabilityService availability, AvailabilityStream stream) {
        this.availability = availability;
        this.liveCounts = stream;
    }

    /** ADR-07: live updates of the counts of one event (Server-Sent Events). */
    @GetMapping(value = "/api/events/{eventId}/availability/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable Long eventId) {
        availability.requireCanWatch(eventId);
        return liveCounts.open(eventId);
    }

    @PutMapping("/api/events/{eventId}/availability/{playerId}")
    public PlayerAnswer answer(@PathVariable Long eventId, @PathVariable Long playerId,
                               @Valid @RequestBody AnswerRequest req) {
        return availability.answer(eventId, playerId,
                new AnswerCommand(req.status(), req.reasonCategory(), req.reasonNote()));
    }

    @GetMapping("/api/events/{eventId}/availability")
    public EventAvailability forEvent(@PathVariable Long eventId) {
        return availability.forEvent(eventId);
    }

    @GetMapping("/api/availability/mine")
    public List<PlayerAnswer> mine(@RequestParam Instant from, @RequestParam Instant to) {
        return availability.mine(from, to);
    }
}
