package com.sportivo.calendar.web.dto;

import com.sportivo.calendar.application.EventService;
import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.calendar.application.EventCommand;
import com.sportivo.calendar.domain.EventType;
import com.sportivo.calendar.domain.HomeAway;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Body of UC-05. Times are ISO-8601 instants (UTC); the UI converts from Europe/Madrid. */
public record EventRequest(@NotNull EventType type, @NotNull Instant startsAt, @NotNull Instant endsAt,
                           @NotBlank @Size(max = FieldLimits.VENUE) String venue, Instant availabilityDeadline,
                           @Size(max = FieldLimits.NAME) String opponent, HomeAway homeAway,
                           @Min(1) @Max(EventService.MAX_REPEAT_WEEKS) Integer repeatWeeks) {

    public EventCommand toCommand() {
        return new EventCommand(type, startsAt, endsAt, venue, availabilityDeadline, opponent, homeAway, repeatWeeks);
    }
}
