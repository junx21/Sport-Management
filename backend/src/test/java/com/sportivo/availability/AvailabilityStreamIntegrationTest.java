package com.sportivo.availability;

import com.sportivo.support.PostgresIntegrationTest;
import com.sportivo.support.TestData.Team;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ADR-07 (amended), G3: the coach's screen is told about a new answer through Server-Sent Events. */
class AvailabilityStreamIntegrationTest extends PostgresIntegrationTest {

    @Test
    void anAnswerIsPushedToTheOpenScreensOfTheEvent() throws Exception {
        Team team = data.fullTeam(11);
        long match = data.match(team.team(), 5);

        MvcResult coachScreen = mvc.perform(getAs(team.coach(), "/api/events/{e}/availability/stream", match))
                .andExpect(request().asyncStarted())
                .andReturn();
        assertThat(coachScreen.getResponse().getContentType()).startsWith("text/event-stream");
        assertThat(coachScreen.getResponse().getContentAsString()).contains("event:ready");

        long t0 = System.nanoTime();
        mvc.perform(putAs(team.parent(), Map.of("status", "AVAILABLE"),
                "/api/events/{e}/availability/{p}", match, team.child())).andExpect(status().isOk());

        await().atMost(Duration.ofSeconds(2)).until(() ->
                coachScreen.getResponse().getContentAsString().contains("event:availability"));
        System.out.printf("[measure] ST-07 / G3: answer pushed to the coach in %d ms (SSE)%n",
                Duration.ofNanos(System.nanoTime() - t0).toMillis());
        assertThat(coachScreen.getResponse().getContentAsString())
                .contains("\"eventId\":" + match)
                .doesNotContain("MEDICAL");
    }

    @Test
    void onlyMembersOfTheTeamCanFollowTheCounts() throws Exception {
        Team team = data.fullTeam(11);
        Team other = data.fullTeam(11);
        long match = data.match(team.team(), 5);

        mvc.perform(getAs(other.coach(), "/api/events/{e}/availability/stream", match))
                .andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/events/{e}/availability/stream", match))
                .andExpect(status().isUnauthorized());
    }
}
