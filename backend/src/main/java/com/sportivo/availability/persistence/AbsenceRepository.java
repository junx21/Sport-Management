package com.sportivo.availability.persistence;

import com.sportivo.availability.domain.Absence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface AbsenceRepository extends JpaRepository<Absence, Long> {

    List<Absence> findByPlayerIdOrderByStartDateDesc(Long playerId);

    List<Absence> findByPlayerIdInOrderByStartDateDesc(Collection<Long> playerIds);

    @Query("""
            select a from Absence a
            where a.playerId in :playerIds and a.startDate <= :day and a.endDate >= :day""")
    List<Absence> findCovering(Collection<Long> playerIds, LocalDate day);
}
