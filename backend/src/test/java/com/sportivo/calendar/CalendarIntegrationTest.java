package com.sportivo.calendar;

import com.sportivo.support.PostgresIntegrationTest;
import com.sportivo.support.TestData.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** UC-05, UC-06 and UC-07. */
class CalendarIntegrationTest extends PostgresIntegrationTest {

    private Team team;
    private Instant start;

    @BeforeEach
    void setUp() {
        team = data.fullTeam(2);
        start = Instant.now().plus(10, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
    }

    private Map<String, Object> match(Instant startsAt, String opponent) {
        Map<String, Object> body = new HashMap<>();
        body.put("type", "MATCH");
        body.put("startsAt", startsAt.toString());
        body.put("endsAt", startsAt.plus(Duration.ofHours(2)).toString());
        body.put("venue", "Campo Norte");
        body.put("opponent", opponent);
        body.put("homeAway", "HOME");
        return body;
    }

    @Test
    void theCoachRecordsTheResultOfAPlayedMatch() throws Exception {
        long played = data.match(team.team(), -3);
        long next = data.match(team.team(), 5);
        Map<String, Object> score = Map.of("goalsFor", 3, "goalsAgainst", 1);

        mvc.perform(putAs(team.parent(), score, "/api/events/{e}/result", played)).andExpect(status().isForbidden());
        mvc.perform(putAs(team.coach(), score, "/api/events/{e}/result", next))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(putAs(team.coach(), Map.of("goalsFor", -1, "goalsAgainst", 0), "/api/events/{e}/result", played))
                .andExpect(status().isBadRequest());

        mvc.perform(putAs(team.coach(), score, "/api/events/{e}/result", played))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalsFor").value(3))
                .andExpect(jsonPath("$.goalsAgainst").value(1));
        // the families see the score in the calendar
        mvc.perform(getAs(team.parent(), "/api/events/{e}", played))
                .andExpect(jsonPath("$.goalsFor").value(3))
                .andExpect(jsonPath("$.goalsAgainst").value(1));
        mvc.perform(getAs(team.parent(), "/api/events/{e}", next)).andExpect(jsonPath("$.goalsFor").doesNotExist());
    }

    @Test
    void coachCreatesAMatchWithTheDefaultDeadline() throws Exception {
        mvc.perform(postAs(team.coach(), match(start, "CF Rival"), "/api/teams/{t}/events", team.team()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].opponent").value("CF Rival"))
                .andExpect(jsonPath("$[0].availabilityDeadline").value(start.minus(Duration.ofHours(48)).toString()));
    }

    @Test
    void matchesOfTheSameTeamCannotOverlap() throws Exception {
        mvc.perform(postAs(team.coach(), match(start, "A"), "/api/teams/{t}/events", team.team()))
                .andExpect(status().isCreated());
        mvc.perform(postAs(team.coach(), match(start.plus(Duration.ofHours(1)), "B"), "/api/teams/{t}/events",
                team.team())).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MATCH_OVERLAP"));
    }

    @Test
    void eventsMustBeInsideTheSeasonAndDeadlineBeforeStart() throws Exception {
        mvc.perform(postAs(team.coach(), match(Instant.now().plus(400, ChronoUnit.DAYS), "A"),
                "/api/teams/{t}/events", team.team()))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("OUTSIDE_SEASON"));
        Map<String, Object> body = match(start, "A");
        body.put("availabilityDeadline", start.plus(Duration.ofHours(1)).toString());
        mvc.perform(postAs(team.coach(), body, "/api/teams/{t}/events", team.team()))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_DEADLINE"));
    }

    @Test
    void weeklyTrainingsAreCreatedUntilTheEndOfTheSeason() throws Exception {
        Map<String, Object> body = Map.of("type", "TRAINING", "startsAt", start.toString(),
                "endsAt", start.plus(Duration.ofMinutes(90)).toString(), "venue", "Pista", "repeatWeeks", 4);
        mvc.perform(postAs(team.coach(), body, "/api/teams/{t}/events", team.team()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    void membersSeeTheCalendarOfTheirTeamsIncludingCancelledEvents() throws Exception {
        long match = data.match(team.team(), 3);
        data.match(team.team(), 6);
        mvc.perform(postAs(team.coach(), null, "/api/events/{e}/cancel", match))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        String from = Instant.now().toString();
        String to = Instant.now().plus(30, ChronoUnit.DAYS).toString();
        mvc.perform(getAs(team.parent(), "/api/events?from={f}&to={t}", from, to))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"));
    }

    @Test
    void editingAnEventNotifiesTheSquad() throws Exception {
        long match = data.match(team.team(), 5);
        Map<String, Object> body = match(start, "Rival 5");
        body.put("venue", "Otro campo");
        long t0 = System.nanoTime();
        mvc.perform(putAs(team.coach(), body, "/api/events/{e}", match))
                .andExpect(status().isOk()).andExpect(jsonPath("$.venue").value("Otro campo"));
        org.awaitility.Awaitility.await().atMost(Duration.ofSeconds(5)).until(() -> data.jdbc().queryForObject(
                "select count(*) from notification where user_id = ? and type = 'EVENT_CHANGED'", Integer.class,
                team.parent()) == 1);
        System.out.printf("[measure] ST-03 / G5: in-app notification stored %d ms after the edit%n",
                Duration.ofNanos(System.nanoTime() - t0).toMillis());
    }

    @Test
    void csvImportShowsAPreviewAndIsAtomic() throws Exception {
        LocalDate day = LocalDate.now().plusDays(20);
        String csv = "date,time,opponent,venue,home_away\n"
                + day + ",10:00,Rival A,Campo,HOME\n"
                + day.plusDays(7) + ",11:00,Rival B,Campo,AWAY\n"
                + "bad-date,11:00,Rival C,Campo,AWAY\n";
        MockMultipartFile file = new MockMultipartFile("file", "fixtures.csv", "text/csv",
                csv.getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart("/api/teams/{t}/fixtures/preview", team.team()).file(file)
                        .header("Authorization", data.token(team.coach())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validRows").value(2))
                .andExpect(jsonPath("$.invalidRows").value(1))
                .andExpect(jsonPath("$.rows[2].line").value(4));

        // with invalid rows and onlyValid=false nothing is imported
        mvc.perform(multipart("/api/teams/{t}/fixtures/import", team.team()).file(file)
                        .header("Authorization", data.token(team.coach())))
                .andExpect(status().isUnprocessableEntity());
        assertThat(countEvents()).isZero();

        mvc.perform(multipart("/api/teams/{t}/fixtures/import", team.team()).file(file).param("onlyValid", "true")
                        .header("Authorization", data.token(team.coach())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.imported").value(2));
        assertThat(countEvents()).isEqualTo(2);

        // importing the same file again: duplicates are rejected
        mvc.perform(multipart("/api/teams/{t}/fixtures/preview", team.team()).file(file)
                        .header("Authorization", data.token(team.coach())))
                .andExpect(jsonPath("$.validRows").value(0));
    }

    /** NFR-P3: a 50-row CSV import completes in under 5 s. */
    @Test
    void fiftyRowImportIsFast() throws Exception {
        StringBuilder csv = new StringBuilder("date,time,opponent,venue,home_away\n");
        LocalDate day = LocalDate.now().plusDays(1);
        for (int i = 0; i < 50; i++) {
            csv.append(day.plusDays(i * 5L)).append(",10:00,Rival ").append(i).append(",Campo,HOME\n");
        }
        MockMultipartFile file = new MockMultipartFile("file", "f.csv", "text/csv",
                csv.toString().getBytes(StandardCharsets.UTF_8));
        long t0 = System.nanoTime();
        mvc.perform(multipart("/api/teams/{t}/fixtures/import", team.team()).file(file)
                        .header("Authorization", data.token(team.coach())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.imported").value(50));
        Duration took = Duration.ofNanos(System.nanoTime() - t0);
        System.out.printf("[measure] IT-06 / NFR-P3: 50-row CSV import in %d ms%n", took.toMillis());
        assertThat(took).isLessThan(Duration.ofSeconds(5));
    }

    private int countEvents() {
        return data.jdbc().queryForObject("select count(*) from event where team_id = ?", Integer.class, team.team());
    }
}
