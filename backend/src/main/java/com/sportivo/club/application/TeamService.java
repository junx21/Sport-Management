package com.sportivo.club.application;

import com.sportivo.club.application.ClubViews.InvitationView;
import com.sportivo.club.application.ClubViews.SquadMember;
import com.sportivo.club.application.ClubViews.StaffView;
import com.sportivo.club.application.ClubViews.TeamView;
import com.sportivo.club.domain.InvitationRole;
import com.sportivo.club.domain.Position;
import com.sportivo.club.domain.StaffRole;
import com.sportivo.club.domain.Team;
import com.sportivo.club.domain.TeamPlayer;
import com.sportivo.club.domain.TeamStaff;
import com.sportivo.club.persistence.TeamPlayerRepository;
import com.sportivo.club.persistence.TeamRepository;
import com.sportivo.club.persistence.TeamStaffRepository;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.security.application.UserDirectory;
import com.sportivo.security.application.UserView;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Teams, staff and squad (UC-02, UC-03). */
@Service
public class TeamService {

    /** A team must keep at least one coach (UC-02). */
    private static final int MIN_COACHES = 1;

    private final TeamRepository teams;
    private final TeamStaffRepository staffRepository;
    private final TeamPlayerRepository teamPlayers;
    private final SquadService squadService;
    private final InvitationService invitations;
    private final UserDirectory users;
    private final AuthorizationService authz;
    private final CurrentUser currentUser;

    public TeamService(TeamRepository teams, TeamStaffRepository staff, TeamPlayerRepository teamPlayers,
                       SquadService squad, InvitationService invitations, UserDirectory users,
                       AuthorizationService authz, CurrentUser currentUser) {
        this.teams = teams;
        this.staffRepository = staff;
        this.teamPlayers = teamPlayers;
        this.squadService = squad;
        this.invitations = invitations;
        this.users = users;
        this.authz = authz;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<TeamView> myTeams() {
        return teams.findVisibleTo(currentUser.id()).stream().map(squadService::toView).toList();
    }

    @Transactional(readOnly = true)
    public TeamView get(Long teamId) {
        authz.requireMemberOfTeam(teamId);
        return squadService.team(teamId);
    }

    @Transactional(readOnly = true)
    public List<SquadMember> squad(Long teamId) {
        authz.requireMemberOfTeam(teamId);
        return squadService.squad(teamId);
    }

    @Transactional(readOnly = true)
    public List<StaffView> staff(Long teamId) {
        authz.requireMemberOfTeam(teamId);
        List<TeamStaff> members = staffRepository.findByTeamId(teamId);
        Map<Long, UserView> byId = users.findAll(members.stream().map(TeamStaff::getUserId).toList()).stream()
                .collect(Collectors.toMap(UserView::id, Function.identity()));
        return members.stream().map(s -> {
            UserView u = byId.get(s.getUserId());
            return new StaffView(s.getUserId(), u.fullName(), u.email(), s.getRole());
        }).toList();
    }

    /**
     * UC-02 step 3: the manager assigns a coach. If the person has no account yet, a
     * COACH invitation is sent instead.
     */
    @Transactional
    public Optional<InvitationView> assignCoach(Long teamId, String email, StaffRole role) {
        authz.requireStaffOrManagerOfTeam(teamId);
        requireTeam(teamId);
        Optional<UserView> user = users.findByEmail(email.trim());
        if (user.isPresent()) {
            staffRepository.save(new TeamStaff(teamId, user.get().id(), role));
            return Optional.empty();
        }
        return Optional.of(invitations.createUnchecked(teamId, email, InvitationRole.COACH));
    }

    @Transactional
    public void removeStaff(Long teamId, Long userId) {
        authz.requireStaffOrManagerOfTeam(teamId);
        if (staffRepository.findByTeamId(teamId).size() <= MIN_COACHES) {
            throw new BusinessRuleException("LAST_COACH", "A team must keep at least one coach.");
        }
        staffRepository.deleteById(new TeamStaff.Id(teamId, userId));
    }

    @Transactional
    public void updateSquadMember(Long teamId, Long playerId, Short shirtNumber, Position position) {
        authz.requireStaffOfTeam(teamId);
        TeamPlayer tp = teamPlayers.findById(new TeamPlayer.Id(teamId, playerId))
                .orElseThrow(() -> new NotFoundException("Squad member", playerId));
        tp.update(shirtNumber, position);
    }

    @Transactional
    public void removeFromSquad(Long teamId, Long playerId) {
        authz.requireStaffOfTeam(teamId);
        teamPlayers.deleteById(new TeamPlayer.Id(teamId, playerId));
    }

    /** UC-03 rule: a player can belong to at most one team per season and category. */
    @Transactional
    public void addPlayerToTeam(Long teamId, Long playerId) {
        Team team = requireTeam(teamId);
        if (teamPlayers.existsById(new TeamPlayer.Id(teamId, playerId))) {
            return;
        }
        if (teams.playerInOtherTeamOfSameSeasonAndCategory(playerId, team.getSeasonId(), team.getCategory(), teamId)) {
            throw new BusinessRuleException("PLAYER_ALREADY_IN_CATEGORY",
                    "The player already belongs to another team of this season and category.");
        }
        teamPlayers.save(new TeamPlayer(teamId, playerId));
    }

    private Team requireTeam(Long teamId) {
        return teams.findById(teamId).orElseThrow(() -> new NotFoundException("Team", teamId));
    }
}
