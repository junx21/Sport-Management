package com.sportivo.notification;

import com.sportivo.support.PostgresIntegrationTest;
import com.sportivo.support.TestData.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** G5: delivered and failed notifications are counted in the database and shown to managers. */
class DeliveryStatsIntegrationTest extends PostgresIntegrationTest {

    private Team team;
    private long adult;

    @BeforeEach
    void setUp() {
        team = data.fullTeam(11);
        adult = data.user("adult-g5@test.com");
        data.player(team.team(), "Adult", adult, LocalDate.of(2000, 1, 1));
    }

    private int count(String channel, String column) {
        Integer n = data.jdbc().queryForObject(
                "select coalesce(sum(" + column + "), 0) from delivery_stats where channel = ?", Integer.class, channel);
        return n == null ? 0 : n;
    }

    @Test
    void deliveriesAndFailuresAreCountedAndOnlyManagersSeeTheRate() throws Exception {
        mvc.perform(postAs(team.coach(), Map.of("title", "Kit", "body", "Blue kit", "pinned", false),
                "/api/teams/{t}/announcements", team.team())).andExpect(status().isCreated());
        await().atMost(Duration.ofSeconds(5)).until(() -> count("email", "delivered") >= 1
                && count("in-app", "delivered") >= 2);

        mail.fail(true);
        mvc.perform(postAs(team.coach(), Map.of("title", "Kit 2", "body", "White kit", "pinned", false),
                "/api/teams/{t}/announcements", team.team())).andExpect(status().isCreated());
        await().atMost(Duration.ofSeconds(5)).until(() -> count("email", "failed") >= 1);

        mvc.perform(getAs(team.manager(), "/api/notifications/delivery-stats?days=7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.target").value(0.99))
                .andExpect(jsonPath("$.channels[?(@.channel == 'email')].failed").value(org.hamcrest.Matchers.hasItem(
                        org.hamcrest.Matchers.greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.channels[?(@.channel == 'email')].meetsTarget").value(
                        org.hamcrest.Matchers.hasItem(false)))
                .andExpect(jsonPath("$.days.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        mvc.perform(getAs(team.coach(), "/api/notifications/delivery-stats")).andExpect(status().isForbidden());
        mvc.perform(getAs(team.parent(), "/api/notifications/delivery-stats")).andExpect(status().isForbidden());
    }
}
