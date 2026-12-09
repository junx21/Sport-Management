package com.sportivo.notification.listener;

import com.sportivo.club.application.SquadService;
import com.sportivo.notification.application.AnnouncementService;
import com.sportivo.notification.application.NotificationService;
import com.sportivo.notification.domain.Announcement;
import com.sportivo.notification.domain.AnnouncementPosted;
import com.sportivo.notification.domain.NotificationTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

/** UC-13: in-app and e-mail notification of a new announcement. */
@Component
public class AnnouncementPostedListener {

    private final NotificationService notifications;
    private final AnnouncementService announcements;
    private final SquadService squad;

    public AnnouncementPostedListener(NotificationService notifications, AnnouncementService announcements,
                                      SquadService squad) {
        this.notifications = notifications;
        this.announcements = announcements;
        this.squad = squad;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(AnnouncementPosted event) {
        Announcement a = announcements.load(event.announcementId());
        String team = squad.team(event.teamId()).name();
        notifications.notifyPlayersAndGuardians(squad.playerIdsOfTeam(event.teamId()),
                NotificationTemplate.ANNOUNCEMENT,
                Map.of("team", team, "title", a.getTitle(), "body", a.getBody()),
                "/teams/" + event.teamId() + "/announcements");
    }
}
