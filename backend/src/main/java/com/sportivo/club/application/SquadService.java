package com.sportivo.club.application;

import com.sportivo.club.application.ClubViews.SquadMember;
import com.sportivo.club.application.ClubViews.TeamView;
import com.sportivo.club.domain.ParentLink;
import com.sportivo.club.domain.ParentLinkStatus;
import com.sportivo.club.domain.Player;
import com.sportivo.club.domain.Team;
import com.sportivo.club.domain.TeamPlayer;
import com.sportivo.club.domain.TeamStaff;
import com.sportivo.club.persistence.ClubRepository;
import com.sportivo.club.persistence.ParentLinkRepository;
import com.sportivo.club.persistence.PlayerRepository;
import com.sportivo.club.persistence.SeasonRepository;
import com.sportivo.club.persistence.TeamPlayerRepository;
import com.sportivo.club.persistence.TeamRepository;
import com.sportivo.club.persistence.TeamStaffRepository;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Public read API of the club module for the other modules (calendar, availability,
 * callup, notification). Other modules never read the club tables directly (Section 4.1.3).
 * Authorisation is done by the caller.
 */
@Service
@Transactional(readOnly = true)
public class SquadService {

    private final TeamRepository teams;
    private final ClubRepository clubs;
    private final SeasonRepository seasons;
    private final TeamPlayerRepository teamPlayers;
    private final TeamStaffRepository staff;
    private final PlayerRepository players;
    private final ParentLinkRepository parentLinks;
    private final Clock clock;
    private final ZoneId zone;

    public SquadService(TeamRepository teams, ClubRepository clubs, SeasonRepository seasons,
                        TeamPlayerRepository teamPlayers, TeamStaffRepository staff, PlayerRepository players,
                        ParentLinkRepository parentLinks, Clock clock, ZoneId clubZone) {
        this.teams = teams;
        this.clubs = clubs;
        this.seasons = seasons;
        this.teamPlayers = teamPlayers;
        this.staff = staff;
        this.players = players;
        this.parentLinks = parentLinks;
        this.clock = clock;
        this.zone = clubZone;
    }

    public TeamView team(Long teamId) {
        Team team = teams.findById(teamId).orElseThrow(() -> new NotFoundException("Team", teamId));
        return toView(team);
    }

    TeamView toView(Team team) {
        var club = clubs.findById(team.getClubId()).orElseThrow();
        var season = seasons.findById(team.getSeasonId()).orElseThrow();
        return new TeamView(team.getId(), club.getId(), club.getName(), season.getId(), season.getLabel(),
                season.getStartDate(), season.getEndDate(), team.getName(), team.getCategory());
    }

    /** UC-02 rule: every team must have at least one coach before events can be created. */
    public void requireTeamHasCoach(Long teamId) {
        if (!staff.teamHasStaff(teamId)) {
            throw new BusinessRuleException("TEAM_WITHOUT_COACH", "The team needs a coach before creating events.");
        }
    }

    public List<SquadMember> squad(Long teamId) {
        List<TeamPlayer> members = teamPlayers.findByTeamId(teamId);
        if (members.isEmpty()) {
            return List.of();
        }
        Map<Long, Player> byId = players.findByIdIn(members.stream().map(TeamPlayer::getPlayerId).toList())
                .stream().collect(Collectors.toMap(Player::getId, Function.identity()));
        LocalDate today = LocalDate.now(clock.withZone(zone));
        return members.stream()
                .map(tp -> {
                    Player p = byId.get(tp.getPlayerId());
                    return new SquadMember(p.getId(), p.getFirstName(), p.getLastName(), tp.getShirtNumber(),
                            tp.getPreferredPosition(), p.getUserId() != null, p.isUnder14(today));
                })
                .sorted(Comparator.comparing(SquadMember::lastName).thenComparing(SquadMember::firstName))
                .toList();
    }

    public Set<Long> playerIdsOfTeam(Long teamId) {
        return teamPlayers.findByTeamId(teamId).stream().map(TeamPlayer::getPlayerId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public List<Long> teamIdsOfPlayer(Long playerId) {
        return teamPlayers.teamIdsOfPlayer(playerId);
    }

    public List<Long> teamIdsVisibleTo(Long userId) {
        return teams.findVisibleTo(userId).stream().map(Team::getId).toList();
    }

    /** Players the user can act for: his or her own profile and approved children (UC-08). */
    public Set<Long> playerIdsActableBy(Long userId) {
        Set<Long> ids = new LinkedHashSet<>();
        players.findByUserId(userId).ifPresent(p -> ids.add(p.getId()));
        parentLinks.findByParent(userId).stream().filter(ParentLink::isApproved)
                .forEach(l -> ids.add(l.getPlayerId()));
        return ids;
    }

    public Map<Long, String> playerNames(Collection<Long> playerIds) {
        if (playerIds.isEmpty()) {
            return Map.of();
        }
        return players.findByIdIn(playerIds).stream()
                .collect(Collectors.toMap(Player::getId, Player::fullName));
    }

    /**
     * Users who must be notified for each player: the player (if he or she has an account)
     * and the approved parents. Players under 14 are reached only through their parents.
     */
    public Map<Long, Set<Long>> notifiableUsersByPlayer(Collection<Long> playerIds) {
        Map<Long, Set<Long>> result = new HashMap<>();
        if (playerIds.isEmpty()) {
            return result;
        }
        for (Player p : players.findByIdIn(playerIds)) {
            Set<Long> users = result.computeIfAbsent(p.getId(), k -> new LinkedHashSet<>());
            if (p.getUserId() != null) {
                users.add(p.getUserId());
            }
        }
        for (ParentLink l : parentLinks.findByPlayersAndStatus(playerIds, ParentLinkStatus.APPROVED)) {
            result.computeIfAbsent(l.getPlayerId(), k -> new LinkedHashSet<>()).add(l.getParentUserId());
        }
        return result;
    }

    public List<Long> staffUserIds(Long teamId) {
        return staff.findByTeamId(teamId).stream().map(TeamStaff::getUserId).toList();
    }
}
