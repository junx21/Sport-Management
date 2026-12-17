package com.sportivo.club;

import com.fasterxml.jackson.databind.JsonNode;
import com.sportivo.support.PostgresIntegrationTest;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** UC-02, UC-03 and UC-04 end to end. */
class ClubFlowIntegrationTest extends PostgresIntegrationTest {

    private static final Pattern INVITE_LINK = Pattern.compile("/invite/([A-Za-z0-9_-]+)");

    /** The raw token only travels in the invitation e-mail, so the test reads it from there. */
    private String tokenSentTo(String email, int expectedEmails) {
        await().atMost(Duration.ofSeconds(5)).until(() -> mail.sentTo(email).size() >= expectedEmails);
        var sent = mail.sentTo(email);
        Matcher m = INVITE_LINK.matcher(sent.get(sent.size() - 1).html());
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private JsonNode read(org.springframework.test.web.servlet.ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    @Test
    void managerCreatesClubSeasonTeamAndCoach() throws Exception {
        long manager = data.user("boss@test.com");
        long coach = data.user("coach@test.com");
        JsonNode club = read(mvc.perform(postAs(manager, Map.of("name", "CD Test", "city", "Getafe"), "/api/clubs"))
                .andExpect(status().isCreated()));
        mvc.perform(postAs(manager, Map.of("name", "cd test", "city", "GETAFE"), "/api/clubs"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("CLUB_EXISTS"));

        JsonNode season = read(mvc.perform(postAs(manager, Map.of("label", "2030/31", "startDate", "2030-08-01",
                "endDate", "2031-06-30"), "/api/seasons")).andExpect(status().isCreated()));
        mvc.perform(postAs(coach, Map.of("label", "2031/32", "startDate", "2031-08-01", "endDate", "2032-06-30"),
                "/api/seasons")).andExpect(status().isForbidden());

        JsonNode team = read(mvc.perform(postAs(manager, Map.of("seasonId", season.get("id").asLong(),
                "name", "Alevín A", "category", "U12"), "/api/clubs/{c}/teams", club.get("id").asLong()))
                .andExpect(status().isCreated()));
        long teamId = team.get("id").asLong();

        mvc.perform(postAs(manager, Map.of("email", "coach@test.com"), "/api/teams/{t}/staff", teamId))
                .andExpect(status().isNoContent());
        mvc.perform(getAs(coach, "/api/teams/mine")).andExpect(jsonPath("$[0].id").value(teamId));
        // a coach without account receives an invitation
        mvc.perform(postAs(manager, Map.of("email", "newcoach@test.com"), "/api/teams/{t}/staff", teamId))
                .andExpect(status().isAccepted()).andExpect(jsonPath("$.role").value("COACH"));
    }

    @Test
    void adultPlayerAcceptsAnInvitation() throws Exception {
        var team = data.fullTeam(0);
        mvc.perform(postAs(team.coach(), Map.of("emails", List.of("adult@test.com"), "role", "PLAYER"),
                "/api/teams/{t}/invitations", team.team())).andExpect(status().isCreated());
        String token = tokenSentTo("adult@test.com", 1);

        mvc.perform(get("/api/public/invitations/{t}", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usable").value(true));

        long adult = data.user("adult@test.com");
        mvc.perform(postAs(adult, Map.of("firstName", "Iván", "lastName", "Ruiz", "birthDate", "2000-02-02"),
                "/api/invitations/{t}/accept", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.teamId").value(team.team()));
        mvc.perform(getAs(team.coach(), "/api/teams/{t}/squad", team.team()))
                .andExpect(jsonPath("$[?(@.firstName == 'Iván')].hasAccount").value(true));
        // single use
        mvc.perform(postAs(adult, Map.of(), "/api/invitations/{t}/accept", token))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVITATION_USED"));
    }

    @Test
    void playersUnder14CannotHaveTheirOwnAccount() throws Exception {
        var team = data.fullTeam(0);
        mvc.perform(postAs(team.coach(), Map.of("emails", List.of("kid@test.com"), "role", "PLAYER"),
                "/api/teams/{t}/invitations", team.team())).andExpect(status().isCreated());
        long kid = data.user("kid@test.com");
        mvc.perform(postAs(kid, Map.of("firstName", "Kid", "lastName", "X",
                        "birthDate", LocalDate.now().minusYears(12).toString()),
                "/api/invitations/{t}/accept", tokenSentTo("kid@test.com", 1)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNDER_14"));
    }

    @Test
    void parentRegistersAChildAndTheCoachApproves() throws Exception {
        var team = data.fullTeam(0);
        mvc.perform(postAs(team.coach(), Map.of("emails", List.of("mum@test.com"), "role", "PARENT"),
                "/api/teams/{t}/invitations", team.team())).andExpect(status().isCreated());
        long mum = data.user("mum@test.com");
        // consent is mandatory (NFR-L1)
        mvc.perform(postAs(mum, Map.of("firstName", "Leo", "lastName", "Gil", "birthDate", "2015-04-04"),
                "/api/invitations/{t}/accept", tokenSentTo("mum@test.com", 1)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("CONSENT_REQUIRED"));

        mvc.perform(postAs(team.coach(), Map.of("emails", List.of("mum@test.com"), "role", "PARENT"),
                "/api/teams/{t}/invitations", team.team()));
        mvc.perform(postAs(mum, Map.of("firstName", "Leo", "lastName", "Gil", "birthDate", "2015-04-04",
                "guardianConsent", true), "/api/invitations/{t}/accept", tokenSentTo("mum@test.com", 2)))
                .andExpect(status().isOk());

        JsonNode pending = read(mvc.perform(getAs(team.coach(), "/api/teams/{t}/parent-links", team.team()))
                .andExpect(jsonPath("$[0].status").value("PENDING")));
        long playerId = pending.get(0).get("playerId").asLong();
        // still pending: no access to the child's events
        mvc.perform(getAs(mum, "/api/me/children")).andExpect(jsonPath("$[0].status").value("PENDING"));

        mvc.perform(postAs(team.coach(), null, "/api/parent-links/{u}/{p}/approve", mum, playerId))
                .andExpect(status().isNoContent());
        mvc.perform(getAs(mum, "/api/me/children")).andExpect(jsonPath("$[0].status").value("APPROVED"));
        mvc.perform(getAs(mum, "/api/teams/{t}", team.team())).andExpect(status().isOk());
    }

    @Test
    void aPlayerCanHaveAtMostTwoParents() throws Exception {
        var team = data.fullTeam(0);
        data.parentLink(data.user("dad@test.com"), team.child(), "PENDING"); // the full team already has one parent
        long third = data.user("third@test.com");
        mvc.perform(postAs(team.coach(), Map.of("emails", List.of("third@test.com"), "role", "PARENT"),
                "/api/teams/{t}/invitations", team.team()));
        mvc.perform(postAs(third, Map.of("existingPlayerId", team.child(), "guardianConsent", true),
                "/api/invitations/{t}/accept", tokenSentTo("third@test.com", 1)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("TOO_MANY_PARENTS"));
    }

    @Test
    void aPlayerOnlyBelongsToOneTeamPerSeasonAndCategory() throws Exception {
        var team = data.fullTeam(0);
        long season = data.jdbc().queryForObject("select season_id from team where id = ?", Long.class, team.team());
        long second = data.team(team.club(), season, "U14");
        data.coach(second, team.coach());
        mvc.perform(postAs(team.coach(), Map.of("emails", List.of("p@test.com"), "role", "PLAYER"),
                "/api/teams/{t}/invitations", second));
        long adult = data.user("p@test.com");
        data.jdbc().update("update player set user_id = ? where id = ?", adult, team.child());
        mvc.perform(postAs(adult, Map.of(), "/api/invitations/{t}/accept", tokenSentTo("p@test.com", 1)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PLAYER_ALREADY_IN_CATEGORY"));
    }

    @Test
    void coachManagesTheSquad() throws Exception {
        var team = data.fullTeam(1);
        mvc.perform(patchAs(team.coach(), Map.of("shirtNumber", 9, "preferredPosition", "FW"),
                "/api/teams/{t}/squad/{p}", team.team(), team.players()[0])).andExpect(status().isNoContent());
        mvc.perform(getAs(team.parent(), "/api/teams/{t}/squad", team.team()))
                .andExpect(jsonPath("$[?(@.playerId == %d)].shirtNumber".formatted(team.players()[0])).value(9));
        mvc.perform(getAs(team.coach(), "/api/teams/{t}/staff", team.team())).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(deleteAs(team.coach(), "/api/teams/{t}/staff/{u}", team.team(), team.coach()))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("LAST_COACH"));
        mvc.perform(getAs(team.coach(), "/api/teams/{t}/invitations", team.team())).andExpect(status().isOk());
        mvc.perform(deleteAs(team.coach(), "/api/teams/{t}/squad/{p}", team.team(), team.players()[0]))
                .andExpect(status().isNoContent());
    }

    @Test
    void familyCanEraseTheChildsData() throws Exception {
        var team = data.fullTeam(0);
        mvc.perform(deleteAs(team.parent(), "/api/players/{p}/personal-data", team.child()))
                .andExpect(status().isNoContent());
        assertThat(data.jdbc().queryForObject("select first_name from player where id = ?", String.class,
                team.child())).isEqualTo("Deleted");
    }

    @Test
    void usersListThePlayersTheyCanActFor() throws Exception {
        var team = data.fullTeam(0);
        mvc.perform(getAs(team.parent(), "/api/me/players"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].playerId").value(team.child()))
                .andExpect(jsonPath("$[0].self").value(false));
        mvc.perform(getAs(team.coach(), "/api/me/players")).andExpect(jsonPath("$.length()").value(0));
    }
}
