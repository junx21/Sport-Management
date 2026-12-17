package com.sportivo.availability.persistence;

import com.sportivo.availability.domain.Availability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Availability.Id> {

    @Query("select a from Availability a where a.id.eventId = :eventId")
    List<Availability> findByEventId(Long eventId);

    @Query("select a from Availability a where a.id.eventId in :eventIds and a.id.playerId in :playerIds")
    List<Availability> findByEventsAndPlayers(Collection<Long> eventIds, Collection<Long> playerIds);

    @Query("select a from Availability a where a.id.playerId = :playerId")
    List<Availability> findByPlayerId(Long playerId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Availability a where a.absenceId = :absenceId")
    int deleteRowsOfAbsence(Long absenceId);

    @Modifying
    @Query("delete from Availability a where a.id.eventId = :eventId and a.absenceId is not null")
    int deleteAbsenceRowsOfEvent(Long eventId);
}
