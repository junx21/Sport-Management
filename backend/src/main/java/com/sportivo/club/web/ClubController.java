package com.sportivo.club.web;

import com.sportivo.club.application.ClubService;
import com.sportivo.club.application.ClubViews.ClubView;
import com.sportivo.club.application.ClubViews.SeasonView;
import com.sportivo.club.application.ClubViews.TeamView;
import com.sportivo.club.web.dto.ClubDtos.CreateClubRequest;
import com.sportivo.club.web.dto.ClubDtos.CreateSeasonRequest;
import com.sportivo.club.web.dto.ClubDtos.CreateTeamRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** UC-02 Create club and team. */
@Tag(name = "Clubs")
@RestController
public class ClubController {

    private final ClubService clubs;

    public ClubController(ClubService clubs) {
        this.clubs = clubs;
    }

    @PostMapping("/api/clubs")
    @ResponseStatus(HttpStatus.CREATED)
    public ClubView create(@Valid @RequestBody CreateClubRequest req) {
        return clubs.createClub(req.name(), req.city());
    }

    @GetMapping("/api/clubs/mine")
    public List<ClubView> mine() {
        return clubs.myClubs();
    }

    @GetMapping("/api/clubs/{clubId}/teams")
    public List<TeamView> teams(@PathVariable Long clubId) {
        return clubs.teamsOfClub(clubId);
    }

    @PostMapping("/api/clubs/{clubId}/teams")
    @ResponseStatus(HttpStatus.CREATED)
    public TeamView createTeam(@PathVariable Long clubId, @Valid @RequestBody CreateTeamRequest req) {
        return clubs.createTeam(clubId, req.seasonId(), req.name(), req.category());
    }

    @GetMapping("/api/seasons")
    public List<SeasonView> seasons() {
        return clubs.seasons();
    }

    @PostMapping("/api/seasons")
    @ResponseStatus(HttpStatus.CREATED)
    public SeasonView createSeason(@Valid @RequestBody CreateSeasonRequest req) {
        return clubs.createSeason(req.label(), req.startDate(), req.endDate());
    }
}
