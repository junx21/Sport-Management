package com.sportivo.notification.application;

import com.sportivo.notification.domain.Announcement;
import com.sportivo.notification.domain.AnnouncementPosted;
import com.sportivo.notification.persistence.AnnouncementRepository;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.security.application.UserDirectory;
import com.sportivo.security.application.UserView;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** UC-13 Post an announcement. */
@Service
public class AnnouncementService {

    public record AnnouncementView(Long id, Long teamId, String title, String body, boolean pinned,
                                   String authorName, Instant createdAt) {
    }

    private final AnnouncementRepository announcements;
    private final AuthorizationService authz;
    private final CurrentUser currentUser;
    private final UserDirectory users;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public AnnouncementService(AnnouncementRepository announcements, AuthorizationService authz,
                               CurrentUser currentUser, UserDirectory users, ApplicationEventPublisher events,
                               Clock clock) {
        this.announcements = announcements;
        this.authz = authz;
        this.currentUser = currentUser;
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public AnnouncementView post(Long teamId, String title, String body, boolean pinned) {
        authz.requireStaffOfTeam(teamId);
        if (pinned) {
            checkPinnedLimit(teamId);
        }
        Announcement a = announcements.save(new Announcement(teamId, currentUser.id(), title, body, pinned,
                clock.instant()));
        events.publishEvent(new AnnouncementPosted(a.getId(), teamId, clock.instant()));
        return toView(a, Map.of());
    }

    @Transactional(readOnly = true)
    public List<AnnouncementView> ofTeam(Long teamId) {
        authz.requireMemberOfTeam(teamId);
        List<Announcement> list = announcements.findTop50ByTeamIdOrderByPinnedDescCreatedAtDesc(teamId);
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, UserView> authors = users.findAll(list.stream().map(Announcement::getAuthorId).distinct().toList())
                .stream().collect(Collectors.toMap(UserView::id, Function.identity()));
        return list.stream().map(a -> toView(a, authors)).toList();
    }

    @Transactional
    public AnnouncementView setPinned(Long announcementId, boolean pinned) {
        Long teamId = authz.requireStaffOfAnnouncement(announcementId);
        Announcement a = load(announcementId);
        if (pinned && !a.isPinned()) {
            checkPinnedLimit(teamId);
        }
        a.setPinned(pinned);
        return toView(a, Map.of());
    }

    @Transactional
    public void delete(Long announcementId) {
        authz.requireStaffOfAnnouncement(announcementId);
        announcements.deleteById(announcementId);
    }

    /** Used by the listener to build the notification. */
    @Transactional(readOnly = true)
    public Announcement load(Long announcementId) {
        return announcements.findById(announcementId)
                .orElseThrow(() -> new NotFoundException("Announcement", announcementId));
    }

    /** UC-13: at most 3 pinned announcements per team (Table 4.6). */
    private void checkPinnedLimit(Long teamId) {
        if (announcements.countByTeamIdAndPinnedTrue(teamId) >= Announcement.MAX_PINNED) {
            throw new BusinessRuleException("TOO_MANY_PINNED", "A team can have at most 3 pinned announcements.");
        }
    }

    private AnnouncementView toView(Announcement a, Map<Long, UserView> authors) {
        UserView author = authors.get(a.getAuthorId());
        return new AnnouncementView(a.getId(), a.getTeamId(), a.getTitle(), a.getBody(), a.isPinned(),
                author == null ? null : author.fullName(), a.getCreatedAt());
    }
}
