package com.sportivo.domain;

import com.sportivo.availability.domain.Absence;
import com.sportivo.availability.domain.AbsenceCategory;
import com.sportivo.availability.domain.Availability;
import com.sportivo.availability.domain.AvailabilityStatus;
import com.sportivo.availability.domain.ReasonCategory;
import com.sportivo.calendar.domain.Event;
import com.sportivo.calendar.domain.HomeAway;
import com.sportivo.club.domain.Invitation;
import com.sportivo.club.domain.InvitationRole;
import com.sportivo.club.domain.ParentLink;
import com.sportivo.club.domain.Player;
import com.sportivo.notification.domain.Announcement;
import com.sportivo.security.domain.AppUser;
import com.sportivo.security.domain.PasswordPolicy;
import com.sportivo.security.domain.TokenHasher;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.ConflictException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Unit tests of the rules that live in the entities. */
class DomainRulesTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Test
    void passwordNeedsEightCharactersWithLettersAndDigits() {
        assertThatCode(() -> PasswordPolicy.check("abcdefg1")).doesNotThrowAnyException();
        assertThatThrownBy(() -> PasswordPolicy.check("abc1")).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> PasswordPolicy.check("abcdefgh")).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> PasswordPolicy.check("12345678")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void accountIsLockedAfterFiveFailedAttempts() {
        AppUser user = new AppUser("A@Test.com", "hash", "Ana", "es", NOW);
        assertThat(user.getEmail()).isEqualTo("a@test.com");
        for (int i = 0; i < 4; i++) user.registerFailedAttempt(NOW, 5, Duration.ofMinutes(15));
        assertThat(user.isLocked(NOW)).isFalse();
        user.registerFailedAttempt(NOW, 5, Duration.ofMinutes(15));
        assertThat(user.isLocked(NOW.plusSeconds(60))).isTrue();
        assertThat(user.isLocked(NOW.plus(Duration.ofMinutes(16)))).isFalse();
        user.registerSuccessfulLogin();
        assertThat(user.getFailedAttempts()).isZero();
    }

    @Test
    void anonymisedUserKeepsNoPersonalData() {
        AppUser user = new AppUser("ana@test.com", "hash", "Ana", "es", NOW);
        user.anonymise("deleted-1@deleted.invalid", "other");
        assertThat(user.getFullName()).isEqualTo(AppUser.DELETED_NAME);
        assertThat(user.getEmail()).isEqualTo("deleted-1@deleted.invalid");
        assertThat(user.isEmailReminders()).isFalse();
    }

    @Test
    void tokensAreRandomAndHashedWithSha256() {
        String a = TokenHasher.newToken();
        assertThat(a).isNotEqualTo(TokenHasher.newToken());
        assertThat(TokenHasher.sha256(a)).hasSize(64).isEqualTo(TokenHasher.sha256(a));
    }

    @Test
    void notAvailableNeedsAReason() {
        Availability a = new Availability(1L, 2L);
        assertThatThrownBy(() -> a.answer(AvailabilityStatus.NOT_AVAILABLE, null, null, 3L, NOW))
                .isInstanceOf(BusinessRuleException.class);
        a.answer(AvailabilityStatus.NOT_AVAILABLE, ReasonCategory.WORK, " late shift ", 3L, NOW);
        assertThat(a.getReasonNote()).isEqualTo("late shift");
        a.answer(AvailabilityStatus.AVAILABLE, null, "", 3L, NOW);
        assertThat(a.getReasonNote()).isNull();
    }

    @Test
    void absenceRangeRules() {
        LocalDate start = LocalDate.of(2026, 3, 3);
        assertThatThrownBy(() -> new Absence(1L, start, start.minusDays(1), AbsenceCategory.INJURY, null, 1L))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> new Absence(1L, start, start.plusDays(181), AbsenceCategory.INJURY, null, 1L))
                .isInstanceOf(BusinessRuleException.class);
        Absence ok = new Absence(1L, start, start.plusDays(7), AbsenceCategory.SCHOOL_TRIP, null, 1L);
        assertThat(ok.covers(start.plusDays(7))).isTrue();
        assertThat(ok.covers(start.plusDays(8))).isFalse();
    }

    @Test
    void absenceCategoriesBecomeReasons() {
        assertThat(AbsenceCategory.INJURY.toReason()).isEqualTo(ReasonCategory.MEDICAL);
        assertThat(AbsenceCategory.ILLNESS.toReason()).isEqualTo(ReasonCategory.MEDICAL);
        assertThat(AbsenceCategory.SCHOOL_TRIP.toReason()).isEqualTo(ReasonCategory.STUDIES);
        assertThat(AbsenceCategory.HOLIDAY.toReason()).isEqualTo(ReasonCategory.HOLIDAY);
        assertThat(AbsenceCategory.OTHER.toReason()).isEqualTo(ReasonCategory.PERSONAL);
    }

    @Test
    void eventRules() {
        Instant start = NOW.plus(Duration.ofDays(5));
        Event match = Event.match(1L, start, start.plusSeconds(7200), "Campo", null, "Rival", HomeAway.HOME);
        assertThat(match.getAvailabilityDeadline()).isEqualTo(start.minus(Event.DEFAULT_DEADLINE));
        assertThat(match.acceptsAnswersAt(NOW)).isTrue();
        assertThat(match.acceptsAnswersAt(start)).isFalse();
        assertThat(match.overlaps(start.plusSeconds(3600), start.plusSeconds(9000))).isTrue();
        assertThat(match.overlaps(start.plusSeconds(7200), start.plusSeconds(9000))).isFalse();

        assertThatThrownBy(() -> Event.training(1L, start, start, "Campo", null))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Event.training(1L, start, start.plusSeconds(60), "Campo", start))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Event.match(1L, start, start.plusSeconds(60), "Campo", null, " ", HomeAway.HOME))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(match.reschedule(start, start.plusSeconds(7200), "Campo", null)).isFalse();
        assertThat(match.reschedule(start, start.plusSeconds(7200), "Otro campo", null)).isTrue();
        match.cancel();
        assertThat(match.isCancelled()).isTrue();
        assertThatThrownBy(match::cancel).isInstanceOf(ConflictException.class);
    }

    @Test
    void invitationIsSingleUseAndExpiresAfterSevenDays() {
        Invitation inv = new Invitation(1L, " New@Mail.com ", InvitationRole.PLAYER, "h", NOW);
        assertThat(inv.getEmail()).isEqualTo("new@mail.com");
        assertThatThrownBy(() -> inv.markUsed(NOW.plus(Duration.ofDays(8)))).isInstanceOf(BusinessRuleException.class);
        inv.markUsed(NOW.plus(Duration.ofDays(6)));
        assertThatThrownBy(() -> inv.markUsed(NOW.plus(Duration.ofDays(6)))).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void parentLinkCanOnlyBeDecidedOnce() {
        ParentLink link = new ParentLink(1L, 2L, NOW);
        link.approve(9L, NOW);
        assertThat(link.isApproved()).isTrue();
        assertThatThrownBy(() -> link.reject(9L, NOW)).isInstanceOf(ConflictException.class);
    }

    @Test
    void playersUnder14AndErasure() {
        Player child = new Player(null, "Lucas", "Martín", LocalDate.of(2013, 5, 20));
        assertThat(child.isUnder14(LocalDate.of(2026, 12, 1))).isTrue();
        assertThat(child.isUnder14(LocalDate.of(2027, 5, 20))).isFalse();
        child.anonymise();
        assertThat(child.fullName()).isEqualTo("Deleted player");
        assertThat(child.getBirthDate()).isEqualTo(LocalDate.of(2013, 1, 1));
    }

    @Test
    void announcementBodyHasAtMost2000Characters() {
        assertThatThrownBy(() -> new Announcement(1L, 1L, "t", "x".repeat(2001), false, NOW))
                .isInstanceOf(BusinessRuleException.class);
        assertThatCode(() -> new Announcement(1L, 1L, "t", "x".repeat(2000), false, NOW)).doesNotThrowAnyException();
    }

    @Test
    void theResultIsOnlyRecordedForAMatchThatHasStarted() {
        Instant kickOff = NOW.plus(Duration.ofDays(3));
        Event match = Event.match(1L, kickOff, kickOff.plusSeconds(7200), "Campo", null, "CD Norte", HomeAway.HOME);
        assertThat(match.getGoalsFor()).isNull();
        assertThatThrownBy(() -> match.recordResult(2, 1, NOW)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> match.recordResult(2, 100, kickOff)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> match.recordResult(-1, 0, kickOff)).isInstanceOf(BusinessRuleException.class);

        match.recordResult(2, 1, kickOff.plusSeconds(7200));
        assertThat(match.getGoalsFor()).isEqualTo(2);
        assertThat(match.getGoalsAgainst()).isEqualTo(1);

        Event training = Event.training(1L, kickOff, kickOff.plusSeconds(3600), "Campo", null);
        assertThat(training.getGoalsAgainst()).isNull();
        assertThatThrownBy(() -> training.recordResult(1, 0, kickOff)).isInstanceOf(BusinessRuleException.class);

        match.cancel();
        assertThatThrownBy(() -> match.recordResult(0, 0, kickOff)).isInstanceOf(ConflictException.class);
    }

    @Test
    void anAbsenceCanBeCorrectedWithTheSameRulesAsANewOne() {
        LocalDate start = LocalDate.of(2026, 12, 10);
        Absence absence = new Absence(7L, start, start.plusDays(2), AbsenceCategory.ILLNESS, "Gripe", 3L);
        absence.change(start.plusDays(1), start.plusDays(5), AbsenceCategory.HOLIDAY, "  ");
        assertThat(absence.getStartDate()).isEqualTo(start.plusDays(1));
        assertThat(absence.getEndDate()).isEqualTo(start.plusDays(5));
        assertThat(absence.getCategory()).isEqualTo(AbsenceCategory.HOLIDAY);
        assertThat(absence.getNote()).isNull();
        assertThatThrownBy(() -> absence.change(start, start.minusDays(1), AbsenceCategory.HOLIDAY, null))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> absence.change(start, start.plusDays(181), AbsenceCategory.HOLIDAY, null))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void thePlayerDataCanBeCorrected() {
        Player player = new Player(null, "Lucsa", "Martin", LocalDate.of(2013, 5, 2));
        player.correct(" Lucas ", "Martín", LocalDate.of(2013, 5, 20));
        assertThat(player.fullName()).isEqualTo("Lucas Martín");
        assertThat(player.getBirthDate()).isEqualTo(LocalDate.of(2013, 5, 20));
    }
}
