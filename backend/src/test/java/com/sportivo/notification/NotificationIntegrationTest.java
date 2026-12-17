package com.sportivo.notification;

import com.sportivo.notification.application.ReminderService;
import com.sportivo.support.PostgresIntegrationTest;
import com.sportivo.support.TestData.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** UC-13, UC-14, NFR-R3 (Observer + Strategy). */
class NotificationIntegrationTest extends PostgresIntegrationTest {

    @Autowired
    private ReminderService reminders;

    private Team team;
    private long adultPlayerUser;

    @BeforeEach
    void setUp() {
        team = data.fullTeam(2);
        adultPlayerUser = data.user("adult-player@test.com");
        data.player(team.team(), "Adult", adultPlayerUser, java.time.LocalDate.of(2000, 1, 1));
    }

    private int notifications(long userId, String type) {
        return data.jdbc().queryForObject("select count(*) from notification where user_id = ? and type = ?",
                Integer.class, userId, type);
    }

    @Test
    void announcementsAreDeliveredInAppAndByEmail() throws Exception {
        mvc.perform(postAs(team.coach(), Map.of("title", "Kit", "body", "Bring the blue kit", "pinned", true),
                "/api/teams/{t}/announcements", team.team())).andExpect(status().isCreated());
        await().atMost(Duration.ofSeconds(5)).until(() -> notifications(team.parent(), "ANNOUNCEMENT") == 1
                && notifications(adultPlayerUser, "ANNOUNCEMENT") == 1);
        await().atMost(Duration.ofSeconds(5)).until(() -> mail.sentTo("adult-player@test.com").size() == 1);
        mvc.perform(getAs(team.parent(), "/api/teams/{t}/announcements", team.team()))
                .andExpect(jsonPath("$[0].pinned").value(true));
    }

    @Test
    void atMostThreePinnedAnnouncementsPerTeam() throws Exception {
        for (int i = 0; i < 3; i++) {
            mvc.perform(postAs(team.coach(), Map.of("title", "T" + i, "body", "B", "pinned", true),
                    "/api/teams/{t}/announcements", team.team())).andExpect(status().isCreated());
        }
        mvc.perform(postAs(team.coach(), Map.of("title", "T4", "body", "B", "pinned", true),
                        "/api/teams/{t}/announcements", team.team()))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("TOO_MANY_PINNED"));
    }

    /** NFR-R3: a failing e-mail provider never blocks the main operation; 3 attempts. */
    @Test
    void aFailingMailServerDoesNotBlockPublicationAndIsRetried() throws Exception {
        mail.fail(true);
        mvc.perform(postAs(team.coach(), Map.of("title", "Kit", "body", "Text"),
                "/api/teams/{t}/announcements", team.team())).andExpect(status().isCreated());
        // the in-app notification is still delivered
        await().atMost(Duration.ofSeconds(5)).until(() -> notifications(adultPlayerUser, "ANNOUNCEMENT") == 1);
        // one recipient with e-mail enabled for each of the two users (parent and adult player): 3 attempts each
        await().atMost(Duration.ofSeconds(5)).until(() -> mail.attempts() == 6);
        assertThat(mail.sent()).isEmpty();
        // W3: both failures are stored, so the delivery rate of G5 can be measured
        await().atMost(Duration.ofSeconds(5)).until(() -> data.jdbc().queryForObject(
                "select count(*) from delivery_failure", Integer.class) == 2);
    }

    @Test
    void emailCanBeDisabledButInAppCannot() throws Exception {
        mvc.perform(patchAs(adultPlayerUser, Map.of("emailReminders", false), "/api/me")).andExpect(status().isOk());
        mvc.perform(postAs(team.coach(), Map.of("title", "Kit", "body", "Text"),
                "/api/teams/{t}/announcements", team.team())).andExpect(status().isCreated());
        await().atMost(Duration.ofSeconds(5)).until(() -> notifications(adultPlayerUser, "ANNOUNCEMENT") == 1
                && mail.sentTo(data.jdbc().queryForObject("select email from app_user where id = ?", String.class,
                team.parent())).size() == 1);
        assertThat(mail.sentTo("adult-player@test.com")).isEmpty();
    }

    /** UC-14: exactly one reminder per pending player, only for events with deadline in the next 24 h. */
    @Test
    void remindersAreSentOncePerPendingPlayer() throws Exception {
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);
        long soon = data.event(team.team(), "TRAINING", start, Instant.now().plus(10, ChronoUnit.HOURS), null);
        data.event(team.team(), "TRAINING", start.plus(5, ChronoUnit.DAYS),
                Instant.now().plus(4, ChronoUnit.DAYS), null); // deadline too far
        long cancelled = data.event(team.team(), "TRAINING", start.plus(1, ChronoUnit.HOURS),
                Instant.now().plus(5, ChronoUnit.HOURS), null);
        data.jdbc().update("update event set status = 'CANCELLED' where id = ?", cancelled);
        data.answer(soon, team.players()[0], "AVAILABLE", null, team.coach());

        int sent = reminders.sendDueReminders();
        assertThat(sent).isEqualTo(3); // child, second player and the adult player; the first answered
        assertThat(reminders.sendDueReminders()).isZero();

        await().atMost(Duration.ofSeconds(5)).until(() -> notifications(team.parent(), "AVAILABILITY_REMINDER") == 1
                && notifications(adultPlayerUser, "AVAILABILITY_REMINDER") == 1);
        assertThat(data.jdbc().queryForObject("select count(*) from reminder_log where event_id = ?", Integer.class,
                soon)).isEqualTo(3);
        // IT-11: one e-mail per recipient with an account (the parent and the adult player), never twice
        await().atMost(Duration.ofSeconds(5)).until(() -> mail.sent().size() == 2);
        assertThat(mail.sentTo("adult-player@test.com")).hasSize(1);
    }

    @Test
    void inboxCanBeReadAndMarkedAsRead() throws Exception {
        mvc.perform(postAs(team.coach(), Map.of("title", "Kit", "body", "Text"),
                "/api/teams/{t}/announcements", team.team()));
        await().atMost(Duration.ofSeconds(5)).until(() -> notifications(team.parent(), "ANNOUNCEMENT") == 1);
        mvc.perform(getAs(team.parent(), "/api/notifications/unread-count")).andExpect(jsonPath("$.count").value(1));
        mvc.perform(getAs(team.parent(), "/api/notifications"))
                .andExpect(jsonPath("$[0].title").value(org.hamcrest.Matchers.containsString("Kit")))
                .andExpect(jsonPath("$[0].read").value(false));
        mvc.perform(postAs(team.parent(), null, "/api/notifications/read-all")).andExpect(status().isNoContent());
        mvc.perform(getAs(team.parent(), "/api/notifications/unread-count")).andExpect(jsonPath("$.count").value(0));
    }

    @Test
    void coachesManageAnnouncements() throws Exception {
        String body = mvc.perform(postAs(team.coach(), Map.of("title", "A", "body", "B"),
                "/api/teams/{t}/announcements", team.team())).andReturn().getResponse().getContentAsString();
        long id = json.readTree(body).get("id").asLong();
        mvc.perform(patchAs(team.coach(), Map.of("pinned", true), "/api/announcements/{id}", id))
                .andExpect(jsonPath("$.pinned").value(true));
        mvc.perform(patchAs(team.parent(), Map.of("pinned", false), "/api/announcements/{id}", id))
                .andExpect(status().isForbidden());
        mvc.perform(deleteAs(team.coach(), "/api/announcements/{id}", id)).andExpect(status().isNoContent());
    }

    @Test
    void parentLinkRequestsNotifyTheCoaches() throws Exception {
        long mum = data.user("mum2@test.com");
        long other = data.player(team.team(), "Second");
        data.parentLink(mum, team.child(), "APPROVED");
        mvc.perform(postAs(mum, Map.of("existingPlayerId", other, "guardianConsent", true),
                "/api/teams/{t}/children", team.team())).andExpect(status().isCreated());
        await().atMost(Duration.ofSeconds(5)).until(() -> notifications(team.coach(), "PARENT_LINK_REQUESTED") == 1);
    }
}
