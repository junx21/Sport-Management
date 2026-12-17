package com.sportivo.callup;

import com.sportivo.callup.domain.CallUpPublished;
import com.sportivo.support.PostgresIntegrationTest;
import com.sportivo.support.TestData.Team;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Section 4.2.1 (Observer): publishing a call-up only publishes a domain event with ids and
 * values (ADR-18); who is notified and how is the job of the notification module.
 */
@RecordApplicationEvents
class CallUpEventsTest extends PostgresIntegrationTest {

    private static final int SELECTED = 14;

    @Autowired
    private ApplicationEvents events;

    @Test
    void publishingACallUpPublishesOneEventWithTheSelectedPlayers() throws Exception {
        Team team = data.fullTeam(15);
        long match = data.match(team.team(), 5);
        Instant kickOff = data.jdbc().queryForObject("select starts_at from event where id = ?", Timestamp.class, match)
                .toInstant();
        for (long p : team.players()) data.answer(match, p, "AVAILABLE", null, team.coach());
        List<Long> players = Arrays.stream(team.players()).limit(SELECTED).boxed().toList();

        List<Map<String, Object>> selection = new ArrayList<>();
        players.forEach(p -> selection.add(Map.of("playerId", p, "override", false)));
        Map<String, Object> body = new HashMap<>();
        body.put("players", selection);
        body.put("meetingPoint", "Puerta 2");
        body.put("meetingTime", kickOff.minus(Duration.ofHours(1)).toString());

        mvc.perform(postAs(team.coach(), body, "/api/events/{e}/callup/publish", match)).andExpect(status().isOk());

        List<CallUpPublished> published = events.stream(CallUpPublished.class).toList();
        assertThat(published).hasSize(1);
        assertThat(published.get(0).eventId()).isEqualTo(match);
        assertThat(published.get(0).affectedPlayerIds()).containsExactlyInAnyOrderElementsOf(players);
    }
}
