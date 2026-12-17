package com.sportivo.support;

import com.sportivo.security.application.JwtService;
import com.sportivo.security.persistence.AppUserRepository;
import com.sportivo.security.persistence.AuthorizationQueries;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Builds test fixtures quickly with SQL and creates access tokens without logging in. */
public class TestData {

    public static final String PASSWORD = "Password1";

    private final JdbcTemplate jdbc;
    private final JwtService jwt;
    private final AppUserRepository users;
    private final AuthorizationQueries roles;
    private final String passwordHash;

    public TestData(JdbcTemplate jdbc, JwtService jwt, AppUserRepository users, AuthorizationQueries roles,
                    PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.jwt = jwt;
        this.users = users;
        this.roles = roles;
        this.passwordHash = encoder.encode(PASSWORD);
    }

    public void reset() {
        jdbc.execute("""
                TRUNCATE delivery_stats, delivery_failure, reminder_log, notification, announcement, line_up_slot, call_up_player, call_up,
                availability, absence, match_detail, event, invitation, parent_link, team_player, player,
                team_staff, team, season, club, refresh_token, app_user RESTART IDENTITY CASCADE""");
    }

    public long user(String email) {
        return user(email, "User " + email.substring(0, email.indexOf('@')));
    }

    public long user(String email, String name) {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name) values (?, ?, ?) returning id",
                Long.class, email, passwordHash, name);
    }

    public String token(long userId) {
        var user = users.findById(userId).orElseThrow();
        return "Bearer " + jwt.createAccessToken(user, roles.rolesOf(userId));
    }

    public long season() {
        LocalDate today = LocalDate.now();
        return jdbc.queryForObject("insert into season (label, start_date, end_date) values (?, ?, ?) returning id",
                Long.class, "S" + System.nanoTime() % 100000000, today.minusDays(60), today.plusDays(300));
    }

    public long club(long managerId) {
        return jdbc.queryForObject("insert into club (name, city, manager_id) values (?, 'Madrid', ?) returning id",
                Long.class, "Club " + System.nanoTime(), managerId);
    }

    public long team(long clubId, long seasonId, String category) {
        return jdbc.queryForObject(
                "insert into team (club_id, season_id, name, category) values (?, ?, ?, ?) returning id",
                Long.class, clubId, seasonId, "Team " + System.nanoTime(), category);
    }

    public void coach(long teamId, long userId) {
        jdbc.update("insert into team_staff (team_id, user_id, role) values (?, ?, 'COACH')", teamId, userId);
    }

    /** A player without account (a child) in the team. */
    public long player(long teamId, String firstName) {
        return player(teamId, firstName, null, LocalDate.now().minusYears(12));
    }

    public long player(long teamId, String firstName, Long userId, LocalDate birthDate) {
        long id = jdbc.queryForObject(
                "insert into player (user_id, first_name, last_name, birth_date) values (?, ?, 'Test', ?) returning id",
                Long.class, userId, firstName, birthDate);
        jdbc.update("insert into team_player (team_id, player_id) values (?, ?)", teamId, id);
        return id;
    }

    public void parentLink(long parentUserId, long playerId, String status) {
        jdbc.update("insert into parent_link (parent_user_id, player_id, status) values (?, ?, ?)",
                parentUserId, playerId, status);
    }

    /** A match that starts {@code daysAhead} days from now; deadline 48 h before. */
    public long match(long teamId, int daysAhead) {
        Instant start = Instant.now().plus(daysAhead, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        return event(teamId, "MATCH", start, start.minus(Duration.ofHours(48)), "Rival " + daysAhead);
    }

    public long event(long teamId, String type, Instant start, Instant deadline, String opponent) {
        long id = jdbc.queryForObject("""
                insert into event (team_id, type, starts_at, ends_at, venue, availability_deadline)
                values (?, ?, ?, ?, 'Campo', ?) returning id""", Long.class, teamId, type,
                Timestamp.from(start), Timestamp.from(start.plus(Duration.ofHours(2))), Timestamp.from(deadline));
        if ("MATCH".equals(type)) {
            jdbc.update("insert into match_detail (event_id, opponent, home_away) values (?, ?, 'HOME')", id, opponent);
        }
        return id;
    }

    public void answer(long eventId, long playerId, String status, String reason, long answeredBy) {
        jdbc.update("""
                insert into availability (event_id, player_id, status, reason_category, answered_by)
                values (?, ?, ?, ?, ?)""", eventId, playerId, status, reason, answeredBy);
    }

    public JdbcTemplate jdbc() {
        return jdbc;
    }

    /** A complete team: manager, coach, parent with an approved child, and {@code players} more players. */
    public Team fullTeam(int players) {
        long manager = user("manager" + System.nanoTime() + "@test.com");
        long coach = user("coach" + System.nanoTime() + "@test.com");
        long parent = user("parent" + System.nanoTime() + "@test.com");
        long club = club(manager);
        long team = team(club, season(), "U14");
        coach(team, coach);
        long child = player(team, "Child");
        parentLink(parent, child, "APPROVED");
        long[] others = new long[players];
        for (int i = 0; i < players; i++) others[i] = player(team, "P" + i);
        return new Team(manager, coach, parent, club, team, child, others);
    }

    public record Team(long manager, long coach, long parent, long club, long team, long child, long[] players) {
    }
}
