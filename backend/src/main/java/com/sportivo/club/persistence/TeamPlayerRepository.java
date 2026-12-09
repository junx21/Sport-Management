package com.sportivo.club.persistence;

import com.sportivo.club.domain.TeamPlayer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TeamPlayerRepository extends JpaRepository<TeamPlayer, TeamPlayer.Id> {

    @Query("select tp from TeamPlayer tp where tp.id.teamId = :teamId")
    List<TeamPlayer> findByTeamId(Long teamId);

    @Query("select tp.id.teamId from TeamPlayer tp where tp.id.playerId = :playerId")
    List<Long> teamIdsOfPlayer(Long playerId);
}
