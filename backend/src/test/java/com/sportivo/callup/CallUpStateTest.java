package com.sportivo.callup;

import com.sportivo.callup.domain.CallUp;
import com.sportivo.callup.domain.CallUp.SlotCommand;
import com.sportivo.callup.domain.CallUpStatus;
import com.sportivo.callup.domain.IllegalCallUpTransition;
import com.sportivo.callup.domain.SlotRole;
import com.sportivo.club.domain.Position;
import com.sportivo.shared.domain.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Allowed and forbidden transitions of Table 4.3, without database or Spring (Section 4.2.3). */
class CallUpStateTest {

    private static final Instant KICK_OFF = Instant.parse("2026-12-12T10:00:00Z");
    private static final Instant MEETING = KICK_OFF.minusSeconds(3600);
    private static final Instant NOW = Instant.parse("2026-12-10T10:00:00Z");

    private static Map<Long, Boolean> players(int n) {
        Map<Long, Boolean> map = new LinkedHashMap<>();
        for (long i = 1; i <= n; i++) map.put(i, false);
        return map;
    }

    private static CallUp published(int n) {
        CallUp c = new CallUp(1L);
        c.publish(players(n), "Gate 2", MEETING, KICK_OFF, NOW);
        return c;
    }

    private static List<SlotCommand> lineUp(int starters, int goalkeepers) {
        List<SlotCommand> slots = new ArrayList<>();
        for (long i = 1; i <= starters; i++) {
            Position pos = i <= goalkeepers ? Position.GK : Position.MF;
            slots.add(new SlotCommand(i, SlotRole.STARTER, pos));
        }
        return slots;
    }

    @Test
    void newCallUpIsDraftAndHidden() {
        CallUp c = new CallUp(1L);
        assertThat(c.getStatus()).isEqualTo(CallUpStatus.DRAFT);
        assertThat(c.visibleToPlayers()).isFalse();
    }

    @Test
    void draftCanBeSavedWithAnySize() {
        CallUp c = new CallUp(1L);
        c.saveDraft(players(3), null, null);
        assertThat(c.playerIds()).hasSize(3);
        assertThat(c.getStatus()).isEqualTo(CallUpStatus.DRAFT);
    }

    @Test
    void draftPublishesWithElevenToEighteenPlayers() {
        assertThat(published(11).getStatus()).isEqualTo(CallUpStatus.PUBLISHED);
        assertThat(published(18).getStatus()).isEqualTo(CallUpStatus.PUBLISHED);
    }

    @Test
    void publishedIsVisible() {
        assertThat(published(11).visibleToPlayers()).isTrue();
    }

    @Test
    void cannotPublishWithTenPlayers() {
        assertThatThrownBy(() -> published(10)).isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("between 11 and 18");
    }

    @Test
    void cannotPublishWithNineteenPlayers() {
        assertThatThrownBy(() -> published(19)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void meetingMustBeBeforeKickOff() {
        CallUp c = new CallUp(1L);
        assertThatThrownBy(() -> c.publish(players(11), "Gate", KICK_OFF, KICK_OFF, NOW))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("before kick-off");
    }

    @Test
    void meetingMustBeAtLeastFifteenMinutesBeforeKickOff() {
        CallUp c = new CallUp(1L);
        assertThatThrownBy(() -> c.publish(players(11), "Gate", KICK_OFF.minusSeconds(10 * 60), KICK_OFF, NOW))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("15 minutes");
        c.publish(players(11), "Gate", KICK_OFF.minus(CallUp.MIN_MEETING_MARGIN), KICK_OFF, NOW);
        assertThat(c.getStatus()).isEqualTo(CallUpStatus.PUBLISHED);
    }

    @Test
    void meetingPointIsRequired() {
        CallUp c = new CallUp(1L);
        assertThatThrownBy(() -> c.publish(players(11), " ", MEETING, KICK_OFF, NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void firstPublicationNotifiesEverybody() {
        CallUp c = new CallUp(1L);
        Set<Long> affected = c.publish(players(12), "Gate", MEETING, KICK_OFF, NOW);
        assertThat(affected).hasSize(12);
    }

    @Test
    void republishNotifiesOnlyAddedAndRemovedPlayers() {
        CallUp c = published(12);
        Map<Long, Boolean> changed = players(11); // player 12 removed
        changed.put(13L, false);                  // player 13 added
        Set<Long> affected = c.publish(changed, "Gate 2", MEETING, KICK_OFF, NOW);
        assertThat(affected).containsExactlyInAnyOrder(12L, 13L);
        assertThat(c.getStatus()).isEqualTo(CallUpStatus.PUBLISHED);
    }

    @Test
    void republishWithNewMeetingTimeNotifiesEverybody() {
        CallUp c = published(12);
        Set<Long> affected = c.publish(players(12), "Gate 2", MEETING.minusSeconds(600), KICK_OFF, NOW);
        assertThat(affected).hasSize(12);
    }

    @Test
    void draftCannotBeSavedOncePublished() {
        CallUp c = published(11);
        assertThatThrownBy(() -> c.saveDraft(players(11), null, null)).isInstanceOf(IllegalCallUpTransition.class);
    }

    @Test
    void lineUpIsNotAllowedForADraft() {
        CallUp c = new CallUp(1L);
        c.saveDraft(players(11), null, null);
        assertThatThrownBy(() -> c.publishLineUp("4-4-2", lineUp(11, 1)))
                .isInstanceOf(IllegalCallUpTransition.class);
    }

    @Test
    void publishedAcceptsALineUpWithElevenStartersAndOneGoalkeeper() {
        CallUp c = published(14);
        c.publishLineUp("4-3-3", lineUp(11, 1));
        assertThat(c.getStatus()).isEqualTo(CallUpStatus.LINED_UP);
        assertThat(c.getFormation()).isEqualTo("4-3-3");
    }

    @Test
    void lineUpNeedsExactlyElevenStarters() {
        CallUp c = published(14);
        assertThatThrownBy(() -> c.publishLineUp("4-3-3", lineUp(10, 1)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("11 starters");
    }

    @Test
    void lineUpNeedsExactlyOneGoalkeeper() {
        CallUp c = published(14);
        assertThatThrownBy(() -> c.publishLineUp("4-3-3", lineUp(11, 2)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("goalkeeper");
        assertThatThrownBy(() -> c.publishLineUp("4-3-3", lineUp(11, 0)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void lineUpOnlyWithCalledUpPlayers() {
        CallUp c = published(11);
        List<SlotCommand> slots = new ArrayList<>(lineUp(10, 1));
        slots.add(new SlotCommand(99L, SlotRole.STARTER, Position.FW));
        assertThatThrownBy(() -> c.publishLineUp("4-3-3", slots))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("called-up");
    }

    @Test
    void playerCannotAppearTwiceInTheLineUp() {
        CallUp c = published(12);
        List<SlotCommand> slots = new ArrayList<>(lineUp(11, 1));
        slots.add(new SlotCommand(1L, SlotRole.SUB, null));
        assertThatThrownBy(() -> c.publishLineUp("4-3-3", slots)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void linedUpCanBeEditedAndRepublished() {
        CallUp c = published(14);
        c.publishLineUp("4-3-3", lineUp(11, 1));
        c.clearLineUp();
        c.publishLineUp("4-4-2", lineUp(11, 1));
        assertThat(c.getStatus()).isEqualTo(CallUpStatus.LINED_UP);
        assertThat(c.getFormation()).isEqualTo("4-4-2");
    }

    @Test
    void playersCannotChangeOnceLinedUp() {
        CallUp c = published(14);
        c.publishLineUp("4-3-3", lineUp(11, 1));
        assertThatThrownBy(() -> c.publish(players(12), "Gate", MEETING, KICK_OFF, NOW))
                .isInstanceOf(IllegalCallUpTransition.class);
    }

    @Test
    void everyStateExceptCancelledCanBeCancelled() {
        CallUp draft = new CallUp(1L);
        draft.cancel();
        assertThat(draft.getStatus()).isEqualTo(CallUpStatus.CANCELLED);

        CallUp linedUp = published(14);
        linedUp.publishLineUp("4-3-3", lineUp(11, 1));
        linedUp.cancel();
        assertThat(linedUp.getStatus()).isEqualTo(CallUpStatus.CANCELLED);
    }

    @Test
    void cancelledIsFinal() {
        CallUp c = published(11);
        c.cancel();
        assertThatThrownBy(c::cancel).isInstanceOf(IllegalCallUpTransition.class);
        assertThatThrownBy(() -> c.publish(players(11), "Gate", MEETING, KICK_OFF, NOW))
                .isInstanceOf(IllegalCallUpTransition.class);
        assertThatThrownBy(() -> c.publishLineUp("4-3-3", lineUp(11, 1)))
                .isInstanceOf(IllegalCallUpTransition.class);
        assertThat(c.visibleToPlayers()).isTrue(); // shown as cancelled
    }

    @Test
    void statusNamesRebuildTheRightState() {
        for (CallUpStatus status : CallUpStatus.values()) {
            assertThat(status.toState().status()).isEqualTo(status);
        }
    }
}
