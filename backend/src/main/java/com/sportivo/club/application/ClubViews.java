package com.sportivo.club.application;

import com.sportivo.club.domain.InvitationRole;
import com.sportivo.club.domain.ParentLinkStatus;
import com.sportivo.club.domain.Position;
import com.sportivo.club.domain.StaffRole;

import java.time.Instant;
import java.time.LocalDate;

/** Read models of the club module, shared with the web layer and with other modules. */
public final class ClubViews {

    private ClubViews() {
    }

    public record ClubView(Long id, String name, String city, String sport) {
    }

    public record SeasonView(Long id, String label, LocalDate startDate, LocalDate endDate) {
    }

    public record TeamView(Long id, Long clubId, String clubName, Long seasonId, String seasonLabel,
                           LocalDate seasonStart, LocalDate seasonEnd, String name, String category) {
    }

    public record StaffView(Long userId, String fullName, String email, StaffRole role) {
    }

    public record SquadMember(Long playerId, String firstName, String lastName, Short shirtNumber,
                              Position preferredPosition, boolean hasAccount, boolean under14) {

        public String fullName() {
            return firstName + " " + lastName;
        }
    }

    public record PlayerView(Long id, String firstName, String lastName, LocalDate birthDate, boolean hasAccount) {
    }

    public record ChildView(Long playerId, String firstName, String lastName, ParentLinkStatus status,
                            java.util.List<Long> teamIds) {
    }

    /** A player the user can act for: his or her own profile or an approved child (UC-08, UC-09). */
    public record ActablePlayer(Long playerId, String name, boolean self) {
    }

    public record ParentLinkView(Long parentUserId, String parentName, String parentEmail, Long playerId,
                                 String playerName, ParentLinkStatus status, Instant consentAt) {
    }

    public record InvitationView(Long id, Long teamId, String email, InvitationRole role, Instant expiresAt) {
    }

    public record InvitationPreview(String teamName, String clubName, String email, InvitationRole role,
                                    Instant expiresAt, boolean usable) {
    }
}
