package com.sportivo.calendar;

import com.sportivo.calendar.domain.Event;
import com.sportivo.calendar.domain.HomeAway;
import com.sportivo.calendar.persistence.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fast repository test on H2 (ADR-03). Flyway is disabled because H2 does not support
 * the partial and functional indexes of V1; the PostgreSQL schema is tested with
 * Testcontainers in the integration tests.
 */
@DataJpaTest
@ActiveProfiles("test")
@TestPropertySource(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
class EventRepositoryH2Test {

    @Autowired
    private EventRepository events;

    @Test
    void calendarQueryReturnsTheEventsOfTheMonthInOrder() {
        Instant base = Instant.parse("2026-12-01T10:00:00Z");
        events.save(Event.match(1L, base.plus(Duration.ofDays(10)), base.plus(Duration.ofDays(10)).plusSeconds(7200),
                "Campo", null, "Rival", HomeAway.HOME));
        events.save(Event.training(1L, base.plus(Duration.ofDays(2)), base.plus(Duration.ofDays(2)).plusSeconds(3600),
                "Pista", null));
        events.save(Event.training(2L, base.plus(Duration.ofDays(3)), base.plus(Duration.ofDays(3)).plusSeconds(3600),
                "Pista", null));
        events.save(Event.training(1L, base.plus(Duration.ofDays(40)), base.plus(Duration.ofDays(40)).plusSeconds(3600),
                "Pista", null));

        List<Event> december = events.findCalendar(List.of(1L), base, base.plus(Duration.ofDays(31)));
        assertThat(december).hasSize(2);
        assertThat(december.get(0).getVenue()).isEqualTo("Pista");
        assertThat(december.get(1).getOpponent()).isEqualTo("Rival");
        assertThat(events.matchOverlaps(1L, base.plus(Duration.ofDays(10)).plusSeconds(3600),
                base.plus(Duration.ofDays(10)).plusSeconds(9000), -1L)).isTrue();
    }
}
