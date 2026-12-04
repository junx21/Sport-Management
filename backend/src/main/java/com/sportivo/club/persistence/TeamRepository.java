package com.sportivo.club.persistence;

import com.sportivo.club.domain.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TeamRepository extends JpaRepository<Team, Long> {

    List<Team> findByClubIdOrderByName(Long clubId);

    /** Teams the user can see: staff, manager, player or approved parent (UC-07). */
    @Query(value = """
            select distinct t.* from team t
            left join club c on c.id = t.club_id
            where c.manager_id = :userId
               or exists (select 1 from team_staff s where s.team_id = t.id and s.user_id = :userId)
               or exists (select 1 from team_player tp join player p on p.id = tp.player_id
                          where tp.team_id = t.id and p.user_id = :userId)
               or exists (select 1 from team_player tp join parent_link pl on pl.player_id = tp.player_id
                          where tp.team_id = t.id and pl.parent_user_id = :userId and pl.status = 'APPROVED')
            order by t.name""", nativeQuery = true)
    List<Team> findVisibleTo(Long userId);

    /** UC-03 rule: a player can only belong to one team per season and category. */
    @Query("""
            select count(tp) > 0 from TeamPlayer tp, Team t
            where t.id = tp.id.teamId and tp.id.playerId = :playerId
              and t.seasonId = :seasonId and t.category = :category and t.id <> :excludeTeamId""")
    boolean playerInOtherTeamOfSameSeasonAndCategory(Long playerId, Long seasonId, String category, Long excludeTeamId);
}
