package com.sportivo.club.web.dto;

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

public final class ClubDtos {

    private ClubDtos() {
    }

    public record CreateClubRequest(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 100) String city) {
    }

    public record CreateSeasonRequest(@NotBlank @Size(max = 20) String label, @NotNull LocalDate startDate,
                                      @NotNull LocalDate endDate) {
    }

    public record CreateTeamRequest(@NotNull Long seasonId, @NotBlank @Size(max = 100) String name,
                                    @NotBlank @Size(max = 30) String category) {
    }

    public record AssignCoachRequest(@NotBlank @Email String email, StaffRole role) {
    }

    public record UpdateSquadMemberRequest(@Min(1) @Max(99) Short shirtNumber, Position preferredPosition) {
    }

    public record InviteRequest(@NotEmpty @Size(max = 50) List<@NotBlank @Email String> emails,
                                @NotNull InvitationRole role) {
    }

    public record AcceptInvitationRequest(@Size(max = 100) String firstName, @Size(max = 100) String lastName,
                                          @Past LocalDate birthDate, Long existingPlayerId, boolean guardianConsent) {
    }

    public record AcceptInvitationResponse(Long teamId) {
    }

    public record AddChildRequest(Long existingPlayerId, @Size(max = 100) String firstName,
                                  @Size(max = 100) String lastName, @Past LocalDate birthDate,
                                  boolean guardianConsent) {
    }

    public record IdResponse(Long id) {
    }
}
