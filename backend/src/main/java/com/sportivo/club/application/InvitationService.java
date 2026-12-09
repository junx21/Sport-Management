package com.sportivo.club.application;

import com.sportivo.club.application.ClubViews.InvitationPreview;
import com.sportivo.club.application.ClubViews.InvitationView;
import com.sportivo.club.domain.Invitation;
import com.sportivo.club.domain.InvitationCreated;
import com.sportivo.club.domain.InvitationRole;
import com.sportivo.club.domain.Team;
import com.sportivo.club.persistence.ClubRepository;
import com.sportivo.club.persistence.InvitationRepository;
import com.sportivo.club.persistence.TeamRepository;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.domain.TokenHasher;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Collection;
import java.util.List;

/** UC-03 Invite members to a team. */
@Service
public class InvitationService {

    /** Maximum number of e-mails in one invitation request. */
    public static final int MAX_EMAILS_PER_REQUEST = 50;

    private final InvitationRepository invitations;
    private final TeamRepository teams;
    private final ClubRepository clubs;
    private final AuthorizationService authz;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public InvitationService(InvitationRepository invitations, TeamRepository teams, ClubRepository clubs,
                             AuthorizationService authz, ApplicationEventPublisher events, Clock clock) {
        this.invitations = invitations;
        this.teams = teams;
        this.clubs = clubs;
        this.authz = authz;
        this.events = events;
        this.clock = clock;
    }

    /** Only coaches of the team can invite players and parents; managers can also invite coaches. */
    @Transactional
    public List<InvitationView> invite(Long teamId, Collection<String> emails, InvitationRole role) {
        if (role == InvitationRole.COACH) {
            authz.requireStaffOrManagerOfTeam(teamId);
        } else {
            authz.requireStaffOfTeam(teamId);
        }
        return emails.stream().map(String::trim).filter(e -> !e.isEmpty()).distinct()
                .map(email -> createUnchecked(teamId, email, role)).toList();
    }

    /** Called after the caller has checked the permissions. */
    @Transactional
    InvitationView createUnchecked(Long teamId, String email, InvitationRole role) {
        Team team = teams.findById(teamId).orElseThrow(() -> new NotFoundException("Team", teamId));
        String rawToken = TokenHasher.newToken();
        Invitation invitation = invitations.save(
                new Invitation(teamId, email, role, TokenHasher.sha256(rawToken), clock.instant()));
        events.publishEvent(new InvitationCreated(invitation.getId(), teamId, team.getName(), invitation.getEmail(),
                role, rawToken, clock.instant()));
        return toView(invitation);
    }

    @Transactional(readOnly = true)
    public List<InvitationView> pending(Long teamId) {
        authz.requireStaffOrManagerOfTeam(teamId);
        return invitations.findByTeamIdAndUsedAtIsNullOrderByExpiresAtDesc(teamId).stream()
                .filter(i -> i.getExpiresAt().isAfter(clock.instant()))
                .map(InvitationService::toView).toList();
    }

    @Transactional
    public void revoke(Long invitationId) {
        Invitation invitation = invitations.findById(invitationId)
                .orElseThrow(() -> new NotFoundException("Invitation", invitationId));
        authz.requireStaffOrManagerOfTeam(invitation.getTeamId());
        invitations.delete(invitation);
    }

    /** Public: lets the invitee see what he or she is accepting before signing up. */
    @Transactional(readOnly = true)
    public InvitationPreview preview(String rawToken) {
        Invitation invitation = findByToken(rawToken);
        Team team = teams.findById(invitation.getTeamId()).orElseThrow();
        String clubName = clubs.findById(team.getClubId()).map(c -> c.getName()).orElse("");
        boolean usable = invitation.getUsedAt() == null && invitation.getExpiresAt().isAfter(clock.instant());
        return new InvitationPreview(team.getName(), clubName, invitation.getEmail(), invitation.getRole(),
                invitation.getExpiresAt(), usable);
    }

    /** Marks the invitation as used and returns it, so the caller can apply its effect. */
    @Transactional
    Invitation consume(String rawToken) {
        Invitation invitation = findByToken(rawToken);
        invitation.markUsed(clock.instant());
        return invitation;
    }

    private Invitation findByToken(String rawToken) {
        return invitations.findByTokenHash(TokenHasher.sha256(rawToken))
                .orElseThrow(() -> new NotFoundException("Invitation", "token"));
    }

    private static InvitationView toView(Invitation i) {
        return new InvitationView(i.getId(), i.getTeamId(), i.getEmail(), i.getRole(), i.getExpiresAt());
    }
}
