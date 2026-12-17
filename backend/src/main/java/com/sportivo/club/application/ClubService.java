package com.sportivo.club.application;

import com.sportivo.club.application.ClubViews.ClubView;
import com.sportivo.club.application.ClubViews.SeasonView;
import com.sportivo.club.application.ClubViews.TeamView;
import com.sportivo.club.domain.Club;
import com.sportivo.club.domain.Season;
import com.sportivo.club.domain.Team;
import com.sportivo.club.persistence.ClubRepository;
import com.sportivo.club.persistence.SeasonRepository;
import com.sportivo.club.persistence.TeamRepository;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** UC-02 Create club and team. */
@Service
public class ClubService {

    private final ClubRepository clubs;
    private final SeasonRepository seasonRepository;
    private final TeamRepository teams;
    private final SquadService squad;
    private final AuthorizationService authz;
    private final CurrentUser currentUser;

    public ClubService(ClubRepository clubs, SeasonRepository seasons, TeamRepository teams, SquadService squad,
                       AuthorizationService authz, CurrentUser currentUser) {
        this.clubs = clubs;
        this.seasonRepository = seasons;
        this.teams = teams;
        this.squad = squad;
        this.authz = authz;
        this.currentUser = currentUser;
    }

    @Transactional
    public ClubView createClub(String name, String city) {
        if (clubs.existsByNameAndCity(name.trim(), city.trim())) {
            throw new BusinessRuleException("CLUB_EXISTS", "There is already a club with this name in this city.");
        }
        Club club = clubs.save(new Club(name, city, currentUser.id()));
        return toView(club);
    }

    @Transactional(readOnly = true)
    public List<ClubView> myClubs() {
        return clubs.findByManagerIdOrderByName(currentUser.id()).stream().map(ClubService::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<SeasonView> seasons() {
        return seasonRepository.findAllByOrderByStartDateDesc().stream().map(ClubService::toSeasonView).toList();
    }

    /** Seasons are shared by all the clubs; only club managers can create them. */
    @Transactional
    public SeasonView createSeason(String label, LocalDate start, LocalDate end) {
        if (clubs.findByManagerIdOrderByName(currentUser.id()).isEmpty()) {
            throw new AccessDeniedException("Only club managers can create seasons");
        }
        if (seasonRepository.existsByLabel(label.trim())) {
            throw new BusinessRuleException("SEASON_EXISTS", "The season " + label + " already exists.");
        }
        return toSeasonView(seasonRepository.save(new Season(label, start, end)));
    }

    @Transactional
    public TeamView createTeam(Long clubId, Long seasonId, String name, String category) {
        authz.requireManagerOfClub(clubId);
        if (!seasonRepository.existsById(seasonId)) {
            throw new NotFoundException("Season", seasonId);
        }
        try {
            Team team = teams.saveAndFlush(new Team(clubId, seasonId, name, category));
            return squad.toView(team);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessRuleException("TEAM_EXISTS",
                    "The club already has a team with this name in this season.", e);
        }
    }

    @Transactional(readOnly = true)
    public List<TeamView> teamsOfClub(Long clubId) {
        authz.requireManagerOfClub(clubId);
        return teams.findByClubIdOrderByName(clubId).stream().map(squad::toView).toList();
    }

    private static ClubView toView(Club c) {
        return new ClubView(c.getId(), c.getName(), c.getCity(), c.getSport());
    }

    private static SeasonView toSeasonView(Season s) {
        return new SeasonView(s.getId(), s.getLabel(), s.getStartDate(), s.getEndDate());
    }
}
