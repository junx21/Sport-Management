package com.sportivo.notification.listener;

import com.sportivo.club.application.SquadService;
import com.sportivo.club.domain.InvitationCreated;
import com.sportivo.club.domain.ParentLinkRequested;
import com.sportivo.notification.application.NotificationService;
import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.Recipient;
import com.sportivo.security.application.UserDirectory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Invitation e-mails (UC-03) and parent-link requests for the coaches (UC-04). */
@Component
public class ClubEventsListener {

    private final NotificationService notifications;
    private final SquadService squad;
    private final UserDirectory users;

    public ClubEventsListener(NotificationService notifications, SquadService squad, UserDirectory users) {
        this.notifications = notifications;
        this.squad = squad;
        this.users = users;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(InvitationCreated event) {
        Locale locale = users.findByEmail(event.email()).map(u -> Locale.forLanguageTag(u.locale()))
                .orElse(Locale.forLanguageTag("es"));
        Recipient recipient = new Recipient(null, event.email(), locale, true);
        notifications.send(List.of(recipient), NotificationTemplate.INVITATION,
                Map.of("team", event.teamName(), "role", event.role().name().toLowerCase(Locale.ROOT)),
                "/invite/" + event.rawToken());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ParentLinkRequested event) {
        String parent = users.findById(event.parentUserId()).map(u -> u.fullName()).orElse("");
        String player = squad.playerNames(List.of(event.playerId())).get(event.playerId());
        notifications.notifyUsers(squad.staffUserIds(event.teamId()), NotificationTemplate.PARENT_LINK_REQUESTED,
                Map.of("parent", parent, "player", player == null ? "" : player,
                        "team", squad.team(event.teamId()).name()),
                "/teams/" + event.teamId() + "/members");
    }
}
