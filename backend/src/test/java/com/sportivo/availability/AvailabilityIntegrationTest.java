package com.sportivo.availability;

import com.sportivo.support.PostgresIntegrationTest;
import com.sportivo.support.TestData.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** UC-08 and UC-09. */
class AvailabilityIntegrationTest extends PostgresIntegrationTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    private Team team;
    private long match;

    @BeforeEach
    void setUp() {
        team = data.fullTeam(3);
        match = data.match(team.team(), 5);
    }

    @Test
    void parentAnswersAndTheCoachSeesTheLiveCount() throws Exception {
        mvc.perform(putAs(team.parent(), Map.of("status", "DOUBTFUL"), "/api/events/{e}/availability/{p}",
                match, team.child())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DOUBTFUL"));
        mvc.perform(getAs(team.coach(), "/api/events/{e}/availability", match))
                .andExpect(jsonPath("$.fullList").value(true))
                .andExpect(jsonPath("$.open").value(true))
                .andExpect(jsonPath("$.counts.doubtful").value(1))
                .andExpect(jsonPath("$.counts.noResponse").value(3))
                .andExpect(jsonPath("$.players.length()").value(4));
        String answeredBy = data.jdbc().queryForObject(
                "select answered_by::text from availability where event_id = ? and player_id = ?",
                String.class, match, team.child());
        assertThat(Long.valueOf(answeredBy)).isEqualTo(team.parent());
    }

    @Test
    void notAvailableNeedsAReason() throws Exception {
        mvc.perform(putAs(team.parent(), Map.of("status", "NOT_AVAILABLE"), "/api/events/{e}/availability/{p}",
                match, team.child())).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        mvc.perform(putAs(team.parent(), Map.of("status", "NOT_AVAILABLE", "reasonCategory", "STUDIES",
                "reasonNote", "Exam"), "/api/events/{e}/availability/{p}", match, team.child()))
                .andExpect(status().isOk());
    }

    @Test
    void afterTheDeadlineOnlyTheCoachCanChangeTheStatus() throws Exception {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        long late = data.event(team.team(), "TRAINING", start, Instant.now().minus(1, ChronoUnit.HOURS), null);
        mvc.perform(putAs(team.parent(), Map.of("status", "AVAILABLE"), "/api/events/{e}/availability/{p}",
                late, team.child())).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DEADLINE_PASSED"));
        mvc.perform(putAs(team.coach(), Map.of("status", "AVAILABLE"), "/api/events/{e}/availability/{p}",
                late, team.child())).andExpect(status().isOk());
    }

    @Test
    void playersOutsideTheTeamCannotBeAnswered() throws Exception {
        var other = data.fullTeam(0);
        mvc.perform(putAs(team.coach(), Map.of("status", "AVAILABLE"), "/api/events/{e}/availability/{p}",
                match, other.child())).andExpect(status().isNotFound());
    }

    @Test
    void aDateRangeAbsenceMarksEveryEventAndCancellingItRestoresThem() throws Exception {
        long second = data.match(team.team(), 9);
        long outside = data.match(team.team(), 30);
        mvc.perform(putAs(team.parent(), Map.of("status", "AVAILABLE"), "/api/events/{e}/availability/{p}",
                match, team.child())).andExpect(status().isOk());

        LocalDate from = LocalDate.now(MADRID).plusDays(4);
        LocalDate to = LocalDate.now(MADRID).plusDays(12);
        String absence = mvc.perform(postAs(team.parent(), Map.of("startDate", from.toString(),
                        "endDate", to.toString(), "category", "INJURY", "note", "Ankle"),
                "/api/players/{p}/absences", team.child()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long absenceId = json.readTree(absence).get("id").asLong();

        // overrides the earlier "available" answer and marks the second match; the third is outside
        assertThat(statusOf(match)).isEqualTo("NOT_AVAILABLE");
        assertThat(statusOf(second)).isEqualTo("NOT_AVAILABLE");
        assertThat(statusOf(outside)).isNull();
        assertThat(data.jdbc().queryForObject("select reason_category from availability where event_id = ? and player_id = ?",
                String.class, match, team.child())).isEqualTo("MEDICAL");

        // events created later inside the range are marked automatically
        Instant later = from.plusDays(2).atTime(18, 0).atZone(MADRID).toInstant();
        String created = mvc.perform(postAs(team.coach(), Map.of("type", "TRAINING", "startsAt", later.toString(),
                        "endsAt", later.plus(Duration.ofHours(1)).toString(), "venue", "Pista"),
                "/api/teams/{t}/events", team.team())).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long training = json.readTree(created).get(0).get("id").asLong();
        assertThat(statusOf(training)).isEqualTo("NOT_AVAILABLE");

        // the coach sees it, another family cannot read the medical note
        mvc.perform(getAs(team.coach(), "/api/teams/{t}/absences", team.team()))
                .andExpect(jsonPath("$[0].note").value("Ankle"));

        mvc.perform(deleteAs(team.parent(), "/api/absences/{a}", absenceId)).andExpect(status().isNoContent());
        assertThat(statusOf(match)).isNull();     // back to "no response"
        assertThat(statusOf(training)).isNull();
    }

    @Test
    void correctingAnAbsenceMovesTheMarkedEvents() throws Exception {
        long far = data.match(team.team(), 20);
        LocalDate today = LocalDate.now(MADRID);
        String absence = mvc.perform(postAs(team.parent(), Map.of("startDate", today.plusDays(4).toString(),
                        "endDate", today.plusDays(8).toString(), "category", "ILLNESS"),
                "/api/players/{p}/absences", team.child()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long absenceId = json.readTree(absence).get("id").asLong();
        assertThat(statusOf(match)).isEqualTo("NOT_AVAILABLE");
        assertThat(statusOf(far)).isNull();

        // the dates were wrong: the absence is three weeks later
        mvc.perform(putAs(team.parent(), Map.of("startDate", today.plusDays(18).toString(),
                        "endDate", today.plusDays(22).toString(), "category", "HOLIDAY", "note", "Viaje"),
                "/api/absences/{a}", absenceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(absenceId))
                .andExpect(jsonPath("$.category").value("HOLIDAY"))
                .andExpect(jsonPath("$.note").value("Viaje"));
        assertThat(statusOf(match)).isNull();
        assertThat(statusOf(far)).isEqualTo("NOT_AVAILABLE");

        // the same rules as a new absence, and only the family or the staff
        mvc.perform(putAs(team.parent(), Map.of("startDate", today.plusDays(9).toString(),
                        "endDate", today.plusDays(3).toString(), "category", "HOLIDAY"),
                "/api/absences/{a}", absenceId)).andExpect(status().isUnprocessableEntity());
        var other = data.fullTeam(0);
        mvc.perform(putAs(other.parent(), Map.of("startDate", today.toString(), "endDate", today.toString(),
                "category", "HOLIDAY"), "/api/absences/{a}", absenceId)).andExpect(status().isForbidden());
        assertThat(statusOf(far)).isEqualTo("NOT_AVAILABLE");
    }

    @Test
    void absencesLongerThan180DaysAreRejected() throws Exception {
        LocalDate from = LocalDate.now();
        mvc.perform(postAs(team.parent(), Map.of("startDate", from.toString(), "endDate",
                        from.plusDays(181).toString(), "category", "HOLIDAY"),
                "/api/players/{p}/absences", team.child()))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("RANGE_TOO_LONG"));
    }

    @Test
    void myAnswersCoverTheEventsOfMyChildren() throws Exception {
        data.answer(match, team.child(), "AVAILABLE", null, team.parent());
        mvc.perform(getAs(team.parent(), "/api/availability/mine?from={f}&to={t}",
                        Instant.now().toString(), Instant.now().plus(20, ChronoUnit.DAYS).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value(match))
                .andExpect(jsonPath("$[0].status").value("AVAILABLE"));
        mvc.perform(getAs(team.parent(), "/api/players/{p}/absences", team.child())).andExpect(status().isOk());
    }

    private String statusOf(long eventId) {
        return data.jdbc().queryForList("select status from availability where event_id = ? and player_id = ?",
                String.class, eventId, team.child()).stream().findFirst().orElse(null);
    }
}
