package com.sportivo.callup;

import com.sportivo.support.IntegrationTest;
import com.sportivo.support.TestData.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** UC-10, UC-11 and UC-12. */
class CallUpIntegrationTest extends IntegrationTest {

    private Team team;
    private long match;
    private Instant kickOff;

    @BeforeEach
    void setUp() {
        team = data.fullTeam(15); // 16 players with the child
        match = data.match(team.team(), 5);
        kickOff = data.jdbc().queryForObject("select starts_at from event where id = ?", java.sql.Timestamp.class, match)
                .toInstant();
        for (long p : team.players()) data.answer(match, p, "AVAILABLE", null, team.coach());
    }

    private Map<String, Object> callUp(List<Long> players, boolean override) {
        List<Map<String, Object>> selection = new ArrayList<>();
        players.forEach(p -> selection.add(Map.of("playerId", p, "override", override)));
        Map<String, Object> body = new HashMap<>();
        body.put("players", selection);
        body.put("meetingPoint", "Puerta 2");
        body.put("meetingTime", kickOff.minus(Duration.ofHours(1)).toString());
        return body;
    }

    private List<Long> available(int n) {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) ids.add(team.players()[i]);
        return ids;
    }

    @Test
    void theBoardGroupsPlayersByAvailability() throws Exception {
        mvc.perform(getAs(team.coach(), "/api/events/{e}/callup", match))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.players.length()").value(16))
                .andExpect(jsonPath("$.players[?(@.playerId == %d)].availability".formatted(team.child()))
                        .value("NO_RESPONSE"));
    }

    @Test
    void notAvailablePlayersNeedAnExplicitOverride() throws Exception {
        List<Long> players = available(11);
        players.add(team.child()); // no response
        mvc.perform(postAs(team.coach(), callUp(players, false), "/api/events/{e}/callup/publish", match))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OVERRIDE_REQUIRED"));
        mvc.perform(postAs(team.coach(), callUp(players, true), "/api/events/{e}/callup/publish", match))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.players[?(@.playerId == %d)].overrideConfirmed".formatted(team.child()))
                        .value(true));
    }

    @Test
    void draftIsHiddenAndPublishedCallUpIsVisibleToTheFamily() throws Exception {
        List<Long> players = new ArrayList<>(available(11));
        players.add(team.child());
        data.answer(match, team.child(), "DOUBTFUL", null, team.parent());

        mvc.perform(putAs(team.coach(), callUp(players, false), "/api/events/{e}/callup", match))
                .andExpect(jsonPath("$.status").value("DRAFT"));
        mvc.perform(getAs(team.parent(), "/api/events/{e}/callup/mine", match))
                .andExpect(jsonPath("$.published").value(false));

        mvc.perform(postAs(team.coach(), callUp(players, false), "/api/events/{e}/callup/publish", match))
                .andExpect(status().isOk());
        mvc.perform(getAs(team.parent(), "/api/events/{e}/callup/mine", match))
                .andExpect(jsonPath("$.published").value(true))
                .andExpect(jsonPath("$.meetingPoint").value("Puerta 2"))
                .andExpect(jsonPath("$.players.length()").value(1))
                .andExpect(jsonPath("$.players[0].calledUp").value(true));

        // the family is notified asynchronously (in-app; children have no account of their own)
        await().atMost(Duration.ofSeconds(5)).until(() -> data.jdbc().queryForObject(
                "select count(*) from notification where user_id = ? and type = 'CALL_UP_PUBLISHED'",
                Integer.class, team.parent()) == 1);
    }

    @Test
    void sizeAndMeetingRulesAreEnforced() throws Exception {
        mvc.perform(postAs(team.coach(), callUp(available(10), false), "/api/events/{e}/callup/publish", match))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("CALL_UP_SIZE"));
        Map<String, Object> late = callUp(available(11), false);
        late.put("meetingTime", kickOff.plus(Duration.ofMinutes(5)).toString());
        mvc.perform(postAs(team.coach(), late, "/api/events/{e}/callup/publish", match))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MEETING_AFTER_KICK_OFF"));
    }

    @Test
    void lineUpIsPublishedAfterTheCallUpAndCanBeEdited() throws Exception {
        List<Long> players = available(14);
        // line-up before the call-up: 404 (there is no call-up yet)
        mvc.perform(putAs(team.coach(), lineUp(players, 0), "/api/events/{e}/lineup", match))
                .andExpect(status().isNotFound());

        mvc.perform(postAs(team.coach(), callUp(players, false), "/api/events/{e}/callup/publish", match))
                .andExpect(status().isOk());
        mvc.perform(putAs(team.coach(), lineUp(players, 0), "/api/events/{e}/lineup", match))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("LINED_UP"));
        // swap the goalkeeper and republish (old slots are removed first)
        mvc.perform(putAs(team.coach(), lineUp(players, 1), "/api/events/{e}/lineup", match))
                .andExpect(status().isOk()).andExpect(jsonPath("$.formation").value("4-3-3"));

        // players can no longer change through the call-up
        mvc.perform(postAs(team.coach(), callUp(available(12), false), "/api/events/{e}/callup/publish", match))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ILLEGAL_CALL_UP_TRANSITION"));
    }

    @Test
    void lineUpRulesAreChecked() throws Exception {
        List<Long> players = available(14);
        mvc.perform(postAs(team.coach(), callUp(players, false), "/api/events/{e}/callup/publish", match));
        Map<String, Object> body = lineUp(players, 0);
        body.put("formation", "magic");
        mvc.perform(putAs(team.coach(), body, "/api/events/{e}/lineup", match))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_FORMATION"));
        List<Long> withOutsider = new ArrayList<>(players.subList(0, 10));
        withOutsider.add(team.players()[14]); // not called up
        mvc.perform(putAs(team.coach(), lineUp(withOutsider, 0), "/api/events/{e}/lineup", match))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void cancellingTheMatchCancelsTheCallUp() throws Exception {
        mvc.perform(postAs(team.coach(), callUp(available(11), false), "/api/events/{e}/callup/publish", match));
        mvc.perform(postAs(team.coach(), null, "/api/events/{e}/cancel", match)).andExpect(status().isOk());
        mvc.perform(getAs(team.coach(), "/api/events/{e}/callup", match))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(postAs(team.coach(), null, "/api/events/{e}/callup/cancel", match))
                .andExpect(status().isConflict());
    }

    @Test
    void callUpsAreOnlyForMatches() throws Exception {
        long training = data.event(team.team(), "TRAINING", kickOff.plus(Duration.ofDays(1)), kickOff, null);
        mvc.perform(getAs(team.coach(), "/api/events/{e}/callup", training))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("NOT_A_MATCH"));
    }

    /** 11 starters (one goalkeeper at index {@code gk}) and the rest substitutes. */
    private Map<String, Object> lineUp(List<Long> players, int gk) {
        List<Map<String, Object>> slots = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            Map<String, Object> slot = new HashMap<>();
            slot.put("playerId", players.get(i));
            slot.put("role", i < 11 ? "STARTER" : "SUB");
            if (i < 11) slot.put("position", i == gk ? "GK" : "MF");
            slots.add(slot);
        }
        Map<String, Object> body = new HashMap<>();
        body.put("formation", "4-3-3");
        body.put("slots", slots);
        return body;
    }
}
