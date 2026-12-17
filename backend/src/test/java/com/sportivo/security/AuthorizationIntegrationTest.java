package com.sportivo.security;

import com.sportivo.support.PostgresIntegrationTest;
import com.sportivo.support.TestData.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * NFR-S1 and KPI of G1: "0 cross-family data leaks". Every protected endpoint must
 * answer 403 to a user of another family or another team.
 */
class AuthorizationIntegrationTest extends PostgresIntegrationTest {

    private Team home;
    private Team other;
    private long otherParent;
    private long otherChild;
    private long match;

    @BeforeEach
    void setUp() {
        home = data.fullTeam(2);
        other = data.fullTeam(1);
        // a second family inside the same team
        otherParent = data.user("other-parent@test.com");
        otherChild = data.player(home.team(), "Other");
        data.parentLink(otherParent, otherChild, "APPROVED");
        match = data.match(home.team(), 5);
    }

    @Test
    void aParentCannotAnswerForAnotherFamilysChild() throws Exception {
        mvc.perform(putAs(home.parent(), Map.of("status", "AVAILABLE"),
                "/api/events/{e}/availability/{p}", match, otherChild)).andExpect(status().isForbidden());
        mvc.perform(putAs(home.parent(), Map.of("status", "AVAILABLE"),
                "/api/events/{e}/availability/{p}", match, home.child())).andExpect(status().isOk());
    }

    /** IT-04 (Figure 5.2): every forbidden role gets 403 and nothing is stored. */
    @ParameterizedTest(name = "{0} cannot answer for the child")
    @ValueSource(strings = {"parentOfAnotherFamily", "playerOfSameTeam", "coachOfAnotherTeam"})
    void forbiddenRolesGet403AndNothingIsStored(String role) throws Exception {
        long user = switch (role) {
            case "parentOfAnotherFamily" -> otherParent;
            case "playerOfSameTeam" -> {
                long adult = data.user("adult-" + System.nanoTime() + "@test.com");
                data.player(home.team(), "Adult", adult, java.time.LocalDate.of(2000, 1, 1));
                yield adult;
            }
            default -> other.coach();
        };
        mvc.perform(putAs(user, Map.of("status", "AVAILABLE"), "/api/events/{e}/availability/{p}",
                match, home.child())).andExpect(status().isForbidden());
        Integer rows = data.jdbc().queryForObject(
                "select count(*) from availability where event_id = ? and player_id = ?", Integer.class,
                match, home.child());
        org.assertj.core.api.Assertions.assertThat(rows).isZero();
    }

    /** IT-05: the medical reason of a child is not shown to another player of the team. */
    @Test
    void anotherPlayerDoesNotSeeTheMedicalReason() throws Exception {
        data.answer(match, home.child(), "NOT_AVAILABLE", "MEDICAL", home.parent());
        long adult = data.user("player9@test.com");
        long player9 = data.player(home.team(), "Nine", adult, java.time.LocalDate.of(2000, 1, 1));
        mvc.perform(getAs(adult, "/api/events/{e}/availability", match))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.players.length()").value(1))
                .andExpect(jsonPath("$.players[0].playerId").value(player9))
                .andExpect(jsonPath("$.players[0].reasonCategory").doesNotExist());
    }

    @Test
    void aParentCannotReadAnotherChildsAbsencesOrDeleteItsData() throws Exception {
        mvc.perform(getAs(home.parent(), "/api/players/{p}/absences", otherChild)).andExpect(status().isForbidden());
        mvc.perform(postAs(home.parent(), Map.of("startDate", "2026-12-01", "endDate", "2026-12-03",
                "category", "INJURY"), "/api/players/{p}/absences", otherChild)).andExpect(status().isForbidden());
        mvc.perform(deleteAs(home.parent(), "/api/players/{p}/personal-data", otherChild))
                .andExpect(status().isForbidden());
    }

    @Test
    void aPendingParentLinkGivesNoAccess() throws Exception {
        long pending = data.user("pending@test.com");
        data.parentLink(pending, home.child(), "PENDING");
        mvc.perform(putAs(pending, Map.of("status", "AVAILABLE"), "/api/events/{e}/availability/{p}",
                match, home.child())).andExpect(status().isForbidden());
        mvc.perform(getAs(pending, "/api/events/{e}", match)).andExpect(status().isForbidden());
    }

    @Test
    void membersOfAnotherTeamCannotSeeThisTeam() throws Exception {
        for (long user : List.of(other.coach(), other.parent(), other.manager())) {
            mvc.perform(getAs(user, "/api/teams/{t}", home.team())).andExpect(status().isForbidden());
            mvc.perform(getAs(user, "/api/teams/{t}/squad", home.team())).andExpect(status().isForbidden());
            mvc.perform(getAs(user, "/api/events/{e}", match)).andExpect(status().isForbidden());
            mvc.perform(getAs(user, "/api/events/{e}/availability", match)).andExpect(status().isForbidden());
            mvc.perform(getAs(user, "/api/events/{e}/callup/mine", match)).andExpect(status().isForbidden());
            mvc.perform(getAs(user, "/api/teams/{t}/announcements", home.team())).andExpect(status().isForbidden());
            mvc.perform(getAs(user, "/api/events?from=2026-06-01T00:00:00Z&to=2027-06-01T00:00:00Z&teamId={t}",
                    home.team())).andExpect(status().isForbidden());
        }
    }

    @Test
    void onlyCoachesOfTheTeamCanManageIt() throws Exception {
        for (long user : List.of(home.parent(), other.coach())) {
            mvc.perform(postAs(user, Map.of("type", "TRAINING", "startsAt", "2026-12-20T18:00:00Z",
                    "endsAt", "2026-12-20T19:00:00Z", "venue", "X"), "/api/teams/{t}/events", home.team()))
                    .andExpect(status().isForbidden());
            mvc.perform(postAs(user, null, "/api/events/{e}/cancel", match)).andExpect(status().isForbidden());
            mvc.perform(getAs(user, "/api/events/{e}/callup", match)).andExpect(status().isForbidden());
            mvc.perform(postAs(user, Map.of("players", List.of()), "/api/events/{e}/callup/publish", match))
                    .andExpect(status().isForbidden());
            mvc.perform(postAs(user, Map.of("emails", List.of("x@test.com"), "role", "PLAYER"),
                    "/api/teams/{t}/invitations", home.team())).andExpect(status().isForbidden());
            mvc.perform(postAs(user, Map.of("title", "t", "body", "b"), "/api/teams/{t}/announcements",
                    home.team())).andExpect(status().isForbidden());
            mvc.perform(getAs(user, "/api/teams/{t}/parent-links", home.team())).andExpect(status().isForbidden());
            mvc.perform(getAs(user, "/api/teams/{t}/absences", home.team())).andExpect(status().isForbidden());
        }
    }

    @Test
    void onlyTheManagerCanCreateTeamsInTheClub() throws Exception {
        long season = data.season();
        mvc.perform(postAs(home.coach(), Map.of("seasonId", season, "name", "B", "category", "U12"),
                "/api/clubs/{c}/teams", home.club())).andExpect(status().isForbidden());
        mvc.perform(postAs(other.manager(), Map.of("seasonId", season, "name", "B", "category", "U12"),
                "/api/clubs/{c}/teams", home.club())).andExpect(status().isForbidden());
        mvc.perform(postAs(home.manager(), Map.of("seasonId", season, "name", "B", "category", "U12"),
                "/api/clubs/{c}/teams", home.club())).andExpect(status().isCreated());
    }

    @Test
    void medicalReasonsAreVisibleOnlyToTheCoachAndTheFamily() throws Exception {
        data.answer(match, home.child(), "NOT_AVAILABLE", "MEDICAL", home.parent());
        // coach: sees the reason
        mvc.perform(getAs(home.coach(), "/api/events/{e}/availability", match))
                .andExpect(jsonPath("$.players[?(@.playerId == %d)].reasonCategory".formatted(home.child()))
                        .value("MEDICAL"));
        // family: sees it
        mvc.perform(getAs(home.parent(), "/api/events/{e}/availability", match))
                .andExpect(jsonPath("$.fullList").value(false))
                .andExpect(jsonPath("$.players.length()").value(1))
                .andExpect(jsonPath("$.players[0].reasonCategory").value("MEDICAL"));
        // another family of the team: only counts, never the other child's row
        mvc.perform(getAs(otherParent, "/api/events/{e}/availability", match))
                .andExpect(jsonPath("$.counts.notAvailable").value(1))
                .andExpect(jsonPath("$.players.length()").value(1))
                .andExpect(jsonPath("$.players[0].playerId").value(otherChild));
    }

    @Test
    void notificationsBelongToTheirOwner() throws Exception {
        long id = data.jdbc().queryForObject("""
                insert into notification (user_id, type, title, body) values (?, 'ANNOUNCEMENT', 't', 'b')
                returning id""", Long.class, home.parent());
        mvc.perform(postAs(otherParent, null, "/api/notifications/{id}/read", id)).andExpect(status().isForbidden());
        mvc.perform(postAs(home.parent(), null, "/api/notifications/{id}/read", id)).andExpect(status().isNoContent());
    }
}
