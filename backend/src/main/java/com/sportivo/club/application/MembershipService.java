package com.sportivo.club.application;

import com.sportivo.club.domain.Invitation;
import com.sportivo.club.domain.Player;
import com.sportivo.club.domain.StaffRole;
import com.sportivo.club.domain.TeamStaff;
import com.sportivo.club.persistence.PlayerRepository;
import com.sportivo.club.persistence.TeamStaffRepository;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.shared.domain.BusinessRuleException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/** UC-03 step 3 and UC-04 step 1: the invitee accepts and joins the team. */
@Service
public class MembershipService {

    private final InvitationService invitations;
    private final TeamService teamService;
    private final ParentLinkService parentLinks;
    private final PlayerRepository players;
    private final TeamStaffRepository staff;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final ZoneId zone;

    public MembershipService(InvitationService invitations, TeamService teamService, ParentLinkService parentLinks,
                             PlayerRepository players, TeamStaffRepository staff, CurrentUser currentUser,
                             Clock clock, ZoneId clubZone) {
        this.invitations = invitations;
        this.teamService = teamService;
        this.parentLinks = parentLinks;
        this.players = players;
        this.staff = staff;
        this.currentUser = currentUser;
        this.clock = clock;
        this.zone = clubZone;
    }

    /** Data the invitee must give depending on the role of the invitation. */
    public record AcceptCommand(String firstName, String lastName, LocalDate birthDate,
                                Long existingPlayerId, boolean guardianConsent) {
    }

    /** Returns the team the user has joined. */
    @Transactional
    public Long accept(String rawToken, AcceptCommand cmd) {
        Invitation invitation = invitations.consume(rawToken);
        Long userId = currentUser.id();
        Long teamId = invitation.getTeamId();
        switch (invitation.getRole()) {
            case COACH -> joinAsCoach(teamId, userId);
            case PLAYER -> joinAsPlayer(teamId, userId, cmd);
            case PARENT -> joinAsParent(teamId, userId, cmd);
            default -> throw new IllegalStateException("Unknown invitation role " + invitation.getRole());
        }
        return teamId;
    }

    private void joinAsCoach(Long teamId, Long userId) {
        if (!staff.existsById(new TeamStaff.Id(teamId, userId))) {
            staff.save(new TeamStaff(teamId, userId, StaffRole.COACH));
        }
    }

    private void joinAsPlayer(Long teamId, Long userId, AcceptCommand cmd) {
        Player player = players.findByUserId(userId).orElseGet(() -> createAdultPlayer(userId, cmd));
        teamService.addPlayerToTeam(teamId, player.getId());
    }

    private void joinAsParent(Long teamId, Long userId, AcceptCommand cmd) {
        if (cmd.existingPlayerId() != null) {
            parentLinks.requestLinkToExistingPlayer(teamId, userId, cmd.existingPlayerId(), cmd.guardianConsent());
            return;
        }
        requireChildData(cmd);
        parentLinks.requestLinkToNewChild(teamId, userId, cmd.firstName(), cmd.lastName(), cmd.birthDate(),
                cmd.guardianConsent());
    }

    /** UC-04 rule: players under 14 cannot have their own login. */
    private Player createAdultPlayer(Long userId, AcceptCommand cmd) {
        requireChildData(cmd);
        LocalDate today = LocalDate.now(clock.withZone(zone));
        if (Player.ageOn(cmd.birthDate(), today) < Player.MIN_AGE_OWN_LOGIN) {
            throw new BusinessRuleException("UNDER_14",
                    "Players under 14 cannot have their own account. A parent must register them.");
        }
        return players.save(new Player(userId, cmd.firstName(), cmd.lastName(), cmd.birthDate()));
    }

    private static void requireChildData(AcceptCommand cmd) {
        if (cmd.firstName() == null || cmd.firstName().isBlank() || cmd.lastName() == null
                || cmd.lastName().isBlank() || cmd.birthDate() == null) {
            throw new BusinessRuleException("PLAYER_DATA_REQUIRED",
                    "First name, last name and birth date are required.");
        }
    }
}
