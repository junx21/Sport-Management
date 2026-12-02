package com.sportivo.notification.application;

import com.sportivo.notification.channel.NotificationChannel;
import com.sportivo.notification.domain.Notification;
import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.Recipient;
import com.sportivo.notification.domain.RenderedMessage;
import com.sportivo.notification.persistence.NotificationRepository;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.shared.domain.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Sends notifications through every channel that supports the recipient (Strategy, Section 4.2.2). */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public record NotificationView(Long id, String type, String title, String body, String link, Instant createdAt,
                                   boolean read) {
    }

    private final List<NotificationChannel> channels; // injected by Spring, ordered by @Order
    private final RecipientResolver recipients;
    private final TemplateRenderer renderer;
    private final NotificationRepository repository;
    private final CurrentUser currentUser;
    private final Clock clock;

    public NotificationService(List<NotificationChannel> channels, RecipientResolver recipients,
                               TemplateRenderer renderer, NotificationRepository repository, CurrentUser currentUser,
                               Clock clock) {
        this.channels = channels;
        this.recipients = recipients;
        this.renderer = renderer;
        this.repository = repository;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Transactional
    public void notifyPlayersAndGuardians(Collection<Long> playerIds, NotificationTemplate template,
                                          Map<String, Object> data, String path) {
        send(recipients.forPlayers(playerIds), template, data, path);
    }

    @Transactional
    public void notifyUsers(Collection<Long> userIds, NotificationTemplate template, Map<String, Object> data,
                            String path) {
        send(recipients.forUsers(userIds), template, data, path);
    }

    @Transactional
    public void send(List<Recipient> list, NotificationTemplate template, Map<String, Object> data, String path) {
        for (Recipient r : list) {
            RenderedMessage message = renderer.render(template, r.locale(), data, path);
            for (NotificationChannel channel : channels) {
                if (channel.supports(r, template)) {
                    safeDeliver(channel, r, message); // if one channel fails, the rest continue
                }
            }
        }
    }

    /** NFR-R3: a failing channel is logged and never cancels the others or the main operation. */
    private void safeDeliver(NotificationChannel channel, Recipient r, RenderedMessage message) {
        try {
            channel.deliver(r, message);
        } catch (RuntimeException e) {
            log.error("Channel {} failed for user {} ({}): {}", channel.getClass().getSimpleName(), r.userId(),
                    message.template(), e.getMessage());
        }
    }

    // ------------------------------------------------------------ inbox of the current user

    @Transactional(readOnly = true)
    public List<NotificationView> mine(int limit) {
        return repository.findByUserIdOrderByCreatedAtDesc(currentUser.id(), PageRequest.of(0, Math.min(limit, 100)))
                .stream().map(NotificationService::toView).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return repository.countByUserIdAndReadAtIsNull(currentUser.id());
    }

    @Transactional
    public void markRead(Long id) {
        Notification n = repository.findById(id).orElseThrow(() -> new NotFoundException("Notification", id));
        if (!n.getUserId().equals(currentUser.id())) throw new AccessDeniedException("Not your notification");
        n.markRead(clock.instant());
    }

    @Transactional
    public void markAllRead() {
        repository.markAllRead(currentUser.id(), clock.instant());
    }

    private static NotificationView toView(Notification n) {
        return new NotificationView(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getLink(), n.getCreatedAt(),
                n.getReadAt() != null);
    }
}
