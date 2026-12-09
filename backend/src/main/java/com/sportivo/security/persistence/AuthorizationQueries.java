package com.sportivo.security.persistence;

import com.sportivo.security.domain.Role;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Read-only SQL used by the central authorisation layer (NFR-S1).
 * It reads the relationship tables directly so that the security module does not
 * depend on any feature module and there are no cycles between modules (Section 4.1.4).
 */
@Repository
public class AuthorizationQueries {

    private final NamedParameterJdbcTemplate jdbc;

    public AuthorizationQueries(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Set<Role> rolesOf(long userId) {
        Set<Role> roles = EnumSet.noneOf(Role.class);
        var p = new MapSqlParameterSource("u", userId);
        if (exists("select 1 from club where manager_id = :u", p)) {
            roles.add(Role.MANAGER);
        }
        if (exists("select 1 from team_staff where user_id = :u", p)) {
            roles.add(Role.COACH);
        }
        if (exists("select 1 from player where user_id = :u", p)) {
            roles.add(Role.PLAYER);
        }
        if (exists("select 1 from parent_link where parent_user_id = :u", p)) {
            roles.add(Role.PARENT);
        }
        return roles;
    }

    public boolean isStaffOfTeam(long userId, long teamId) {
        return exists("select 1 from team_staff where user_id = :u and team_id = :t",
                params(userId).addValue("t", teamId));
    }

    public boolean isManagerOfClub(long userId, long clubId) {
        return exists("select 1 from club where id = :c and manager_id = :u", params(userId).addValue("c", clubId));
    }

    public boolean isManagerOfTeam(long userId, long teamId) {
        return exists("""
                select 1 from team t join club c on c.id = t.club_id
                where t.id = :t and c.manager_id = :u""", params(userId).addValue("t", teamId));
    }

    /** Staff, manager, player of the team or approved parent of a player of the team. */
    public boolean isMemberOfTeam(long userId, long teamId) {
        return exists("""
                select 1 from team_staff s where s.team_id = :t and s.user_id = :u
                union all
                select 1 from team t join club c on c.id = t.club_id where t.id = :t and c.manager_id = :u
                union all
                select 1 from team_player tp join player p on p.id = tp.player_id
                where tp.team_id = :t and p.user_id = :u
                union all
                select 1 from team_player tp join parent_link pl on pl.player_id = tp.player_id
                where tp.team_id = :t and pl.parent_user_id = :u and pl.status = 'APPROVED'""",
                params(userId).addValue("t", teamId));
    }

    /** The player himself (adult account) or an approved parent (UC-04). */
    public boolean canActForPlayer(long userId, long playerId) {
        return exists("""
                select 1 from player p where p.id = :p and p.user_id = :u
                union all
                select 1 from parent_link pl
                where pl.player_id = :p and pl.parent_user_id = :u and pl.status = 'APPROVED'""",
                params(userId).addValue("p", playerId));
    }

    public boolean isStaffOfPlayer(long userId, long playerId) {
        return exists("""
                select 1 from team_player tp join team_staff s on s.team_id = tp.team_id
                where tp.player_id = :p and s.user_id = :u""", params(userId).addValue("p", playerId));
    }

    public boolean isPlayerOfTeam(long playerId, long teamId) {
        return exists("select 1 from team_player where player_id = :p and team_id = :t",
                new MapSqlParameterSource("p", playerId).addValue("t", teamId));
    }

    public Optional<Long> teamOfEvent(long eventId) {
        return single("select team_id from event where id = :id", eventId);
    }

    public Optional<Long> teamOfAnnouncement(long announcementId) {
        return single("select team_id from announcement where id = :id", announcementId);
    }

    public Optional<Long> playerOfAbsence(long absenceId) {
        return single("select player_id from absence where id = :id", absenceId);
    }

    private MapSqlParameterSource params(long userId) {
        return new MapSqlParameterSource("u", userId);
    }

    private boolean exists(String sql, MapSqlParameterSource params) {
        Boolean result = jdbc.queryForObject("select exists(" + sql + ")", params, Boolean.class);
        return Boolean.TRUE.equals(result);
    }

    private Optional<Long> single(String sql, long id) {
        return jdbc.queryForList(sql, new MapSqlParameterSource("id", id), Long.class).stream().findFirst();
    }
}
