package com.sportivo.club.application;

import com.sportivo.club.domain.InvitationRole;
import com.sportivo.club.domain.ParentLinkStatus;
import com.sportivo.club.domain.Position;
import com.sportivo.club.domain.StaffRole;

import java.time.Instant;
import java.time.LocalDate;

/** Read models of the club module, shared with the web layer and with other modules. */
public interface ClubViews {


    record ClubView(Long id, String name, String city, String sport) {
    }

    record SeasonView(Long id, String label, LocalDate startDate, LocalDate endDate) {
    }

    record TeamView(Long id, Long clubId, String clubName, Long seasonId, String seasonLabel,
                           LocalDate seasonStart, LocalDate seasonEnd, String name, String category) {
    }

    record StaffView(Long userId, String fullName, String email, StaffRole role) {
    }

    record SquadMember(Long playerId, String firstName, String lastName, Short shirtNumber,
                              Position preferredPosition, boolean hasAccount, boolean under14) {

        public String fullName() {
            return firstName + " " + lastName;
        }
    }

    record PlayerView(Long id, String firstName, String lastName, LocalDate birthDate, boolean hasAccount) {
    }

    record ChildView(Long playerId, String firstName, String lastName, java.time.LocalDate birthDate,
                            ParentLinkStatus status,
                            java.util.List<Long> teamIds) {
    }

    /** A player the user can act for: his or her own profile or an approved child (UC-08, UC-09). */
    record ActablePlayer(Long playerId, String name, boolean self) {
    }

    record ParentLinkView(Long parentUserId, String parentName, String parentEmail, Long playerId,
                                 String playerName, ParentLinkStatus status, Instant consentAt) {
    }

    record InvitationView(Long id, Long teamId, String email, InvitationRole role, Instant expiresAt) {
    }

    record InvitationPreview(String teamName, String clubName, String email, InvitationRole role,
                                    Instant expiresAt, boolean usable) {
    }
}
