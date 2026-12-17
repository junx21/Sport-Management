package com.sportivo.club.application;

import com.sportivo.club.application.ClubViews.ActablePlayer;
import com.sportivo.club.application.ClubViews.ChildView;
import com.sportivo.club.application.ClubViews.ParentLinkView;
import com.sportivo.club.domain.ParentLink;
import com.sportivo.club.domain.ParentLinkRequested;
import com.sportivo.club.domain.ParentLinkStatus;
import com.sportivo.club.domain.Player;
import com.sportivo.club.domain.PlayerErased;
import com.sportivo.club.domain.TeamPlayer;
import com.sportivo.club.persistence.ParentLinkRepository;
import com.sportivo.club.persistence.PlayerRepository;
import com.sportivo.club.persistence.TeamPlayerRepository;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.security.application.UserDirectory;
import com.sportivo.security.application.UserView;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** UC-04 Link parent to child. */
@Service
public class ParentLinkService {

    /** UC-04: a player can have at most two linked parents. */
    public static final int MAX_PARENTS = 2;

    private final ParentLinkRepository links;
    private final PlayerRepository players;
    private final TeamPlayerRepository teamPlayers;
    private final TeamService teamService;
    private final UserDirectory users;
    private final AuthorizationService authz;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final ZoneId zone;

    public ParentLinkService(ParentLinkRepository links, PlayerRepository players, TeamPlayerRepository teamPlayers,
                             TeamService teamService, UserDirectory users, AuthorizationService authz,
                             CurrentUser currentUser, ApplicationEventPublisher events, Clock clock, ZoneId clubZone) {
        this.links = links;
        this.players = players;
        this.teamPlayers = teamPlayers;
        this.teamService = teamService;
        this.users = users;
        this.authz = authz;
        this.currentUser = currentUser;
        this.events = events;
        this.clock = clock;
        this.zone = clubZone;
    }

    /** The parent selects an existing player of the team. */
    @Transactional
    public void requestLinkToExistingPlayer(Long teamId, Long parentUserId, Long playerId, boolean consent) {
        requireConsent(consent);
        if (!teamPlayers.existsById(new TeamPlayer.Id(teamId, playerId))) {
            throw new NotFoundException("Player of the team", playerId);
        }
        createPendingLink(teamId, parentUserId, playerId);
    }

    /** The parent creates the profile of the child, who joins the team (players under 14 have no login). */
    @Transactional
    public Long requestLinkToNewChild(Long teamId, Long parentUserId, String firstName, String lastName,
                                      LocalDate birthDate, boolean consent) {
        requireConsent(consent);
        if (birthDate.isAfter(today())) {
            throw new BusinessRuleException("INVALID_BIRTH_DATE", "The birth date cannot be in the future.");
        }
        Player child = players.save(new Player(null, firstName, lastName, birthDate));
        teamService.addPlayerToTeam(teamId, child.getId());
        createPendingLink(teamId, parentUserId, child.getId());
        return child.getId();
    }

    /** "Add my child" for a parent who already belongs to the team through another child. */
    @Transactional
    public Long addChild(Long teamId, Long existingPlayerId, String firstName, String lastName, LocalDate birthDate,
                         boolean consent) {
        Long parent = currentUser.id();
        boolean alreadyParentInTeam = links.findByParent(parent).stream()
                .anyMatch(l -> teamPlayers.existsById(new TeamPlayer.Id(teamId, l.getPlayerId())));
        if (!alreadyParentInTeam) {
            throw new AccessDeniedException("You need an invitation to this team");
        }
        if (existingPlayerId != null) {
            requestLinkToExistingPlayer(teamId, parent, existingPlayerId, consent);
            return existingPlayerId;
        }
        return requestLinkToNewChild(teamId, parent, firstName, lastName, birthDate, consent);
    }

    private void createPendingLink(Long teamId, Long parentUserId, Long playerId) {
        players.findByIdForUpdate(playerId).orElseThrow(() -> new NotFoundException("Player", playerId));
        if (links.existsById(new ParentLink.Id(parentUserId, playerId))) {
            throw new BusinessRuleException("LINK_EXISTS", "You are already linked to this player.");
        }
        if (links.countActiveForPlayer(playerId, ParentLinkStatus.REJECTED) >= MAX_PARENTS) {
            throw new BusinessRuleException("TOO_MANY_PARENTS", "A player can have at most two linked parents.");
        }
        links.save(new ParentLink(parentUserId, playerId, clock.instant()));
        events.publishEvent(new ParentLinkRequested(teamId, parentUserId, playerId, clock.instant()));
    }

    @Transactional(readOnly = true)
    public List<ParentLinkView> pendingForTeam(Long teamId) {
        authz.requireStaffOfTeam(teamId);
        var playerIds = teamPlayers.findByTeamId(teamId).stream()
                .map(TeamPlayer::getPlayerId).toList();
        if (playerIds.isEmpty()) {
            return List.of();
        }
        List<ParentLink> pending = links.findByPlayersAndStatus(playerIds, ParentLinkStatus.PENDING);
        return toViews(pending);
    }

    @Transactional
    public void approve(Long parentUserId, Long playerId) {
        ParentLink link = loadForStaff(parentUserId, playerId);
        link.approve(currentUser.id(), clock.instant());
    }

    @Transactional
    public void reject(Long parentUserId, Long playerId) {
        ParentLink link = loadForStaff(parentUserId, playerId);
        link.reject(currentUser.id(), clock.instant());
    }

    @Transactional(readOnly = true)
    public List<ChildView> myChildren() {
        List<ParentLink> mine = links.findByParent(currentUser.id());
        if (mine.isEmpty()) {
            return List.of();
        }
        Map<Long, Player> byId = players.findByIdIn(mine.stream().map(ParentLink::getPlayerId).toList()).stream()
                .collect(Collectors.toMap(Player::getId, Function.identity()));
        return mine.stream().map(l -> {
            Player p = byId.get(l.getPlayerId());
            return new ChildView(p.getId(), p.getFirstName(), p.getLastName(), p.getBirthDate(), l.getStatus(),
                    teamPlayers.teamIdsOfPlayer(p.getId()));
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<ActablePlayer> myPlayers() {
        Long userId = currentUser.id();
        var own = players.findByUserId(userId);
        List<ActablePlayer> result = new ArrayList<>();
        own.ifPresent(p -> result.add(new ActablePlayer(p.getId(), p.fullName(), true)));
        List<Long> children = links.findByParent(userId).stream().filter(ParentLink::isApproved)
                .map(ParentLink::getPlayerId).toList();
        if (!children.isEmpty()) {
            players.findByIdIn(children).forEach(p -> result.add(new ActablePlayer(p.getId(), p.fullName(), false)));
        }
        return result;
    }

    /** A parent (or the player) corrects the name or the birth date of the profile. */
    @Transactional
    public void correctPlayer(Long playerId, String firstName, String lastName, LocalDate birthDate) {
        authz.requireCanActForPlayer(playerId);
        if (birthDate.isAfter(today())) {
            throw new BusinessRuleException("INVALID_BIRTH_DATE", "The birth date cannot be in the future.");
        }
        Player player = players.findById(playerId).orElseThrow(() -> new NotFoundException("Player", playerId));
        player.correct(firstName, lastName, birthDate);
    }

    /** Right to erasure of a child's data, requested by the family or the coach (NFR-L1). */
    @Transactional
    public void erasePlayer(Long playerId) {
        authz.requireFamilyOrStaffOfPlayer(playerId);
        Player player = players.findById(playerId).orElseThrow(() -> new NotFoundException("Player", playerId));
        player.anonymise();
        events.publishEvent(new PlayerErased(playerId, clock.instant()));
    }

    private ParentLink loadForStaff(Long parentUserId, Long playerId) {
        if (!authz.isStaffOfPlayer(playerId)) {
            throw new AccessDeniedException("Only coaches of the player");
        }
        return links.findById(new ParentLink.Id(parentUserId, playerId))
                .orElseThrow(() -> new NotFoundException("Parent link", parentUserId + "/" + playerId));
    }

    private List<ParentLinkView> toViews(List<ParentLink> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, UserView> parents = users.findAll(list.stream().map(ParentLink::getParentUserId).toList()).stream()
                .collect(Collectors.toMap(UserView::id, Function.identity()));
        Map<Long, Player> kids = players.findByIdIn(list.stream().map(ParentLink::getPlayerId).toList()).stream()
                .collect(Collectors.toMap(Player::getId, Function.identity()));
        return list.stream().map(l -> {
            UserView u = parents.get(l.getParentUserId());
            Player p = kids.get(l.getPlayerId());
            return new ParentLinkView(l.getParentUserId(), u.fullName(), u.email(), p.getId(), p.fullName(),
                    l.getStatus(), l.getConsentAt());
        }).toList();
    }

    private static void requireConsent(boolean consent) {
        if (!consent) {
            throw new BusinessRuleException("CONSENT_REQUIRED",
                    "Guardian consent is required to process the data of a minor.");
        }
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(zone));
    }
}
