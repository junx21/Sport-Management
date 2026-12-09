package com.sportivo.club.persistence;

import com.sportivo.club.domain.TeamStaff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TeamStaffRepository extends JpaRepository<TeamStaff, TeamStaff.Id> {

    @Query("select s from TeamStaff s where s.id.teamId = :teamId")
    List<TeamStaff> findByTeamId(Long teamId);

    @Query("select count(s) > 0 from TeamStaff s where s.id.teamId = :teamId")
    boolean teamHasStaff(Long teamId);
}
