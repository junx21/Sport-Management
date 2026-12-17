package com.sportivo.club.application;

import com.sportivo.club.domain.PlayerErased;
import com.sportivo.club.persistence.PlayerRepository;
import com.sportivo.security.domain.UserErased;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** NFR-L1: when a user erases the account, the player profile is anonymised in the same transaction. */
@Component
public class UserErasedListener {

    private final PlayerRepository players;
    private final ApplicationEventPublisher events;

    public UserErasedListener(PlayerRepository players, ApplicationEventPublisher events) {
        this.players = players;
        this.events = events;
    }

    @EventListener
    public void on(UserErased event) {
        players.findByUserId(event.userId()).ifPresent(player -> {
            player.anonymise();
            events.publishEvent(new PlayerErased(player.getId(), event.occurredAt()));
        });
    }
}
