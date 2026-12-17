package com.sportivo.notification.application;

import com.sportivo.club.application.SquadService;
import com.sportivo.notification.domain.Recipient;
import com.sportivo.security.application.UserDirectory;
import com.sportivo.security.application.UserView;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Who must be told about a player: the player, or the parents if he or she is under 14. */
@Component
public class RecipientResolver {

    private final SquadService squad;
    private final UserDirectory users;

    public RecipientResolver(SquadService squad, UserDirectory users) {
        this.squad = squad;
        this.users = users;
    }

    public List<Recipient> forPlayers(Collection<Long> playerIds) {
        Set<Long> userIds = new LinkedHashSet<>();
        squad.notifiableUsersByPlayer(playerIds).values().forEach(userIds::addAll);
        return forUsers(userIds);
    }

    public List<Recipient> forUsers(Collection<Long> userIds) {
        return users.findAll(userIds).stream().map(RecipientResolver::toRecipient).toList();
    }

    public static Recipient toRecipient(UserView u) {
        return new Recipient(u.id(), u.email(), Locale.forLanguageTag(u.locale()), u.emailReminders());
    }
}
