package com.sportivo.notification.application;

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
    /** Maximum number of notifications returned by the inbox. */
    private static final int MAX_PAGE = 100;

    public record NotificationView(Long id, String type, String title, String body, String link, Instant createdAt,
                                   boolean read) {
    }

    private final List<NotificationChannel> channels; // injected by Spring, ordered by @Order
    private final RecipientResolver recipients;
    private final TemplateRenderer renderer;
    private final NotificationRepository repository;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final DeliveryFailureLog failures;

    public NotificationService(List<NotificationChannel> channels, RecipientResolver recipients,
                               TemplateRenderer renderer, NotificationRepository repository, CurrentUser currentUser,
                               Clock clock, DeliveryFailureLog failures) {
        this.channels = channels;
        this.recipients = recipients;
        this.renderer = renderer;
        this.repository = repository;
        this.currentUser = currentUser;
        this.clock = clock;
        this.failures = failures;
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

    /**
     * NFR-R3 and W3 (Section 5.3.5): a failing channel never cancels the others or the main
     * operation. Only DeliveryException is caught: programming errors are not hidden. The
     * log contains the channel and the user id, never the e-mail address or the content.
     */
    private void safeDeliver(NotificationChannel channel, Recipient r, RenderedMessage message) {
        try {
            channel.deliver(r, message);
            failures.delivered(channel.name());
        } catch (DeliveryException e) {
            // retries are already exhausted (@Retryable); the other channels must still run (NFR-R3)
            String name = channel.name();
            Long userId = r.userId();
            String reason = e.getMessage();
            log.warn("Channel {} failed for user {}: {}", name, userId, reason);
            failures.record(name, userId, message.template(), e);
        }
    }

    // ------------------------------------------------------------ inbox of the current user

    @Transactional(readOnly = true)
    public List<NotificationView> mine(int limit) {
        PageRequest page = PageRequest.of(0, Math.min(limit, MAX_PAGE));
        return repository.findByUserIdOrderByCreatedAtDesc(currentUser.id(), page)
                .stream().map(NotificationService::toView).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return repository.countByUserIdAndReadAtIsNull(currentUser.id());
    }

    @Transactional
    public void markRead(Long id) {
        Notification n = repository.findById(id).orElseThrow(() -> new NotFoundException("Notification", id));
        if (!n.getUserId().equals(currentUser.id())) {
            throw new AccessDeniedException("Not your notification");
        }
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
