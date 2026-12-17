package com.sportivo.availability;

import com.sportivo.availability.application.AnswerCommand;
import com.sportivo.availability.application.AvailabilityService;
import com.sportivo.availability.persistence.AvailabilityRepository;
import com.sportivo.calendar.application.EventService;
import com.sportivo.calendar.application.EventView;
import com.sportivo.calendar.domain.EventStatus;
import com.sportivo.calendar.domain.EventType;
import com.sportivo.calendar.domain.HomeAway;
import com.sportivo.club.application.SquadService;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** UT-13: rules of UC-08 with Mockito and a fixed clock (no Spring, no database). */
class AvailabilityServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-14T09:00:00Z"), ZoneOffset.UTC);
    private static final long TEAM = 10L;
    private static final long PLAYER = 7L;

    private final AvailabilityRepository availabilities = mock(AvailabilityRepository.class);
    private final EventService events = mock(EventService.class);
    private final SquadService squad = mock(SquadService.class);
    private final AuthorizationService authorization = mock(AuthorizationService.class);
    private final CurrentUser currentUser = mock(CurrentUser.class);
    private AvailabilityService service;

    @BeforeEach
    void setUp() {
        service = new AvailabilityService(availabilities, events, squad, authorization, currentUser, CLOCK,
                mock(ApplicationEventPublisher.class));
        when(currentUser.id()).thenReturn(21L);
        when(availabilities.findById(any())).thenReturn(Optional.empty());
    }

    private static EventView match(String deadline, EventStatus status) {
        Instant start = Instant.parse("2026-11-15T10:00:00Z");
        return new EventView(42L, TEAM, "U14", EventType.MATCH, start, start.plusSeconds(7200), "Campo",
                Instant.parse(deadline), status, "Rival", HomeAway.HOME, null, null);
    }

    @Test
    void playerCannotAnswerAfterTheDeadline() {
        when(events.summary(42L)).thenReturn(match("2026-11-14T08:00:00Z", EventStatus.SCHEDULED));
        when(authorization.requireCanAnswerFor(TEAM, PLAYER)).thenReturn(false);

        assertThatThrownBy(() -> service.answer(42L, PLAYER, AnswerCommand.available()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("deadline");
        verify(availabilities, never()).save(any());
    }

    @Test
    void theCoachCanChangeAnAnswerAfterTheDeadline() {
        when(events.summary(42L)).thenReturn(match("2026-11-14T08:00:00Z", EventStatus.SCHEDULED));
        when(authorization.requireCanAnswerFor(TEAM, PLAYER)).thenReturn(true);

        var answer = service.answer(42L, PLAYER, AnswerCommand.available());

        assertThat(answer.status().name()).isEqualTo("AVAILABLE");
        verify(availabilities).save(any());
    }

    @Test
    void nobodyCanAnswerForACancelledEvent() {
        when(events.summary(42L)).thenReturn(match("2026-11-14T12:00:00Z", EventStatus.CANCELLED));
        when(authorization.requireCanAnswerFor(TEAM, PLAYER)).thenReturn(true);

        assertThatThrownBy(() -> service.answer(42L, PLAYER, AnswerCommand.available()))
                .isInstanceOf(ConflictException.class);
        verify(availabilities, never()).save(any());
    }

    @Test
    void theOwnershipRuleIsDelegatedToTheAuthorizationService() {
        when(events.summary(42L)).thenReturn(match("2026-11-14T12:00:00Z", EventStatus.SCHEDULED));
        when(authorization.requireCanAnswerFor(TEAM, PLAYER))
                .thenThrow(new org.springframework.security.access.AccessDeniedException("Forbidden"));

        assertThatThrownBy(() -> service.answer(42L, PLAYER, AnswerCommand.available()))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(availabilities, never()).save(any());
    }
}
