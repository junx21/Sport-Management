package com.sportivo.security.application;

import com.sportivo.security.persistence.AuthorizationQueries;
import com.sportivo.shared.domain.NotFoundException;
import com.sportivo.security.domain.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Central authorisation layer (NFR-S1, ADR-04). Every ownership rule of the
 * application lives here, for example "a parent can only act for his or her own
 * children". Services call the {@code require...} methods; controllers can use the
 * boolean methods in {@code @PreAuthorize("@authz.isMemberOfTeam(#teamId)")}.
 */
@Service("authz")
@Transactional(readOnly = true)
public class AuthorizationService {

    private final AuthorizationQueries queries;
    private final CurrentUser currentUser;

    public AuthorizationService(AuthorizationQueries queries, CurrentUser currentUser) {
        this.queries = queries;
        this.currentUser = currentUser;
    }

    // ---------------------------------------------------------------- boolean checks

    public boolean isStaffOfTeam(Long teamId) {
        return queries.isStaffOfTeam(currentUser.id(), teamId);
    }

    public boolean isManagerOfTeam(Long teamId) {
        return queries.isManagerOfTeam(currentUser.id(), teamId);
    }

    public boolean isManagerOfClub(Long clubId) {
        return queries.isManagerOfClub(currentUser.id(), clubId);
    }

    public boolean isMemberOfTeam(Long teamId) {
        return queries.isMemberOfTeam(currentUser.id(), teamId);
    }

    public boolean canActForPlayer(Long playerId) {
        return queries.canActForPlayer(currentUser.id(), playerId);
    }

    public boolean isStaffOfPlayer(Long playerId) {
        return queries.isStaffOfPlayer(currentUser.id(), playerId);
    }

    /** NFR-L2: medical reasons are only visible to the coach and the family. */
    public boolean canSeeMedicalReason(Long playerId) {
        long user = currentUser.id();
        return queries.canActForPlayer(user, playerId) || queries.isStaffOfPlayer(user, playerId);
    }

    // ---------------------------------------------------------------- requirements

    public void requireStaffOfTeam(Long teamId) {
        if (!isStaffOfTeam(teamId)) {
            throw denied();
        }
    }

    public void requireStaffOrManagerOfTeam(Long teamId) {
        long user = currentUser.id();
        if (!queries.isStaffOfTeam(user, teamId) && !queries.isManagerOfTeam(user, teamId)) {
            throw denied();
        }
    }

    /** Aggregated, anonymous statistics (G5) are visible to any club manager. */
    public void requireManager() {
        if (!currentUser.get().has(Role.MANAGER)) {
            throw denied();
        }
    }

    public void requireManagerOfClub(Long clubId) {
        if (!isManagerOfClub(clubId)) {
            throw denied();
        }
    }

    public void requireMemberOfTeam(Long teamId) {
        if (!isMemberOfTeam(teamId)) {
            throw denied();
        }
    }

    public void requireCanActForPlayer(Long playerId) {
        if (!canActForPlayer(playerId)) {
            throw denied();
        }
    }

    /**
     * UC-08: who can answer the availability of a player for an event of a team.
     * The player must belong to the team; the staff can always answer, the player and
     * the approved parents only for themselves (NFR-S1). Returns true for the staff.
     */
    public boolean requireCanAnswerFor(Long teamId, Long playerId) {
        if (!queries.isPlayerOfTeam(playerId, teamId)) {
            throw new NotFoundException("Player of the team", playerId);
        }
        boolean staff = isStaffOfTeam(teamId);
        if (!staff) {
            requireCanActForPlayer(playerId);
        }
        return staff;
    }

    /** The family of the player or the staff of one of the player's teams. */
    public void requireFamilyOrStaffOfPlayer(Long playerId) {
        if (!canSeeMedicalReason(playerId)) {
            throw denied();
        }
    }

    public Long requireStaffOfEvent(Long eventId) {
        Long teamId = teamOfEvent(eventId);
        requireStaffOfTeam(teamId);
        return teamId;
    }

    public Long requireMemberOfEvent(Long eventId) {
        Long teamId = teamOfEvent(eventId);
        requireMemberOfTeam(teamId);
        return teamId;
    }

    public Long requireStaffOfAnnouncement(Long announcementId) {
        Long teamId = queries.teamOfAnnouncement(announcementId)
                .orElseThrow(() -> new NotFoundException("Announcement", announcementId));
        requireStaffOfTeam(teamId);
        return teamId;
    }

    public Long requireFamilyOrStaffOfAbsence(Long absenceId) {
        Long playerId = queries.playerOfAbsence(absenceId)
                .orElseThrow(() -> new NotFoundException("Absence", absenceId));
        requireFamilyOrStaffOfPlayer(playerId);
        return playerId;
    }

    private Long teamOfEvent(Long eventId) {
        return queries.teamOfEvent(eventId).orElseThrow(() -> new NotFoundException("Event", eventId));
    }

    private static AccessDeniedException denied() {
        return new AccessDeniedException("Forbidden");
    }
}
