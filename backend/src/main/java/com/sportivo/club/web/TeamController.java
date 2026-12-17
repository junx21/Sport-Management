package com.sportivo.club.web;

import com.sportivo.club.application.ClubViews.InvitationView;
import com.sportivo.club.application.ClubViews.SquadMember;
import com.sportivo.club.application.ClubViews.StaffView;
import com.sportivo.club.application.ClubViews.TeamView;
import com.sportivo.club.application.TeamService;
import com.sportivo.club.domain.StaffRole;
import com.sportivo.club.web.dto.ClubDtos.AssignCoachRequest;
import com.sportivo.club.web.dto.ClubDtos.UpdateSquadMemberRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Teams")
@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService teams;

    public TeamController(TeamService teams) {
        this.teams = teams;
    }

    @GetMapping("/mine")
    public List<TeamView> mine() {
        return teams.myTeams();
    }

    @GetMapping("/{teamId}")
    public TeamView get(@PathVariable Long teamId) {
        return teams.get(teamId);
    }

    @GetMapping("/{teamId}/squad")
    public List<SquadMember> squad(@PathVariable Long teamId) {
        return teams.squad(teamId);
    }

    @PatchMapping("/{teamId}/squad/{playerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateMember(@PathVariable Long teamId, @PathVariable Long playerId,
                             @Valid @RequestBody UpdateSquadMemberRequest req) {
        teams.updateSquadMember(teamId, playerId, req.shirtNumber(), req.preferredPosition());
    }

    @DeleteMapping("/{teamId}/squad/{playerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable Long teamId, @PathVariable Long playerId) {
        teams.removeFromSquad(teamId, playerId);
    }

    @GetMapping("/{teamId}/staff")
    public List<StaffView> staff(@PathVariable Long teamId) {
        return teams.staff(teamId);
    }

    /** 204 if the user existed and is now coach, 202 with the invitation otherwise. */
    @PostMapping("/{teamId}/staff")
    public ResponseEntity<InvitationView> assignCoach(@PathVariable Long teamId,
                                                      @Valid @RequestBody AssignCoachRequest req) {
        StaffRole role = req.role() == null ? StaffRole.COACH : req.role();
        return teams.assignCoach(teamId, req.email(), role)
                .map(inv -> ResponseEntity.status(HttpStatus.ACCEPTED).body(inv))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @DeleteMapping("/{teamId}/staff/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeStaff(@PathVariable Long teamId, @PathVariable Long userId) {
        teams.removeStaff(teamId, userId);
    }
}
