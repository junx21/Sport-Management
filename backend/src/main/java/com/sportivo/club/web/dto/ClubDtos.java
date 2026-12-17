package com.sportivo.club.web.dto;

import com.sportivo.club.application.InvitationService;
import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.club.domain.InvitationRole;
import com.sportivo.club.domain.Position;
import com.sportivo.club.domain.StaffRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public interface ClubDtos {


    record CreateClubRequest(@NotBlank @Size(max = FieldLimits.NAME) String name,
                             @NotBlank @Size(max = FieldLimits.NAME) String city) {
    }

    record CreateSeasonRequest(@NotBlank @Size(max = FieldLimits.SEASON_LABEL) String label,
                               @NotNull LocalDate startDate,
                                      @NotNull LocalDate endDate) {
    }

    record CreateTeamRequest(@NotNull Long seasonId, @NotBlank @Size(max = FieldLimits.NAME) String name,
                                    @NotBlank @Size(max = FieldLimits.CATEGORY) String category) {
    }

    record AssignCoachRequest(@NotBlank @Email String email, StaffRole role) {
    }

    record UpdateSquadMemberRequest(@Min(1) @Max(FieldLimits.MAX_SHIRT_NUMBER) Short shirtNumber,
                                    Position preferredPosition) {
    }

    record InviteRequest(@NotEmpty @Size(max = InvitationService.MAX_EMAILS_PER_REQUEST)
                         List<@NotBlank @Email String> emails,
                                @NotNull InvitationRole role) {
    }

    record AcceptInvitationRequest(@Size(max = FieldLimits.NAME) String firstName,
                                   @Size(max = FieldLimits.NAME) String lastName,
                                          @Past LocalDate birthDate, Long existingPlayerId, boolean guardianConsent) {
    }

    record AcceptInvitationResponse(Long teamId) {
    }

    record AddChildRequest(Long existingPlayerId, @Size(max = FieldLimits.NAME) String firstName,
                                  @Size(max = FieldLimits.NAME) String lastName, @Past LocalDate birthDate,
                                  boolean guardianConsent) {
    }

    record PlayerDataRequest(@NotBlank @Size(max = FieldLimits.NAME) String firstName,
                             @NotBlank @Size(max = FieldLimits.NAME) String lastName,
                             @NotNull @Past LocalDate birthDate) {
    }

    record IdResponse(Long id) {
    }
}
