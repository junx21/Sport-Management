package com.sportivo.calendar.persistence;

import com.sportivo.calendar.domain.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    /** Uses the index ix_event_team_start (UC-07, NFR-P2). */
    @Query("""
            select e from Event e left join fetch e.matchDetail
            where e.teamId in :teamIds and e.startsAt >= :from and e.startsAt < :to
            order by e.startsAt""")
    List<Event> findCalendar(Collection<Long> teamIds, Instant from, Instant to);

    /** UC-05: a match cannot overlap another match of the same team. */
    @Query("""
            select count(e) > 0 from Event e
            where e.teamId = :teamId and e.type = com.sportivo.calendar.domain.EventType.MATCH
              and e.status = com.sportivo.calendar.domain.EventStatus.SCHEDULED
              and e.startsAt < :end and e.endsAt > :start and e.id <> :excludeId""")
    boolean matchOverlaps(Long teamId, Instant start, Instant end, Long excludeId);

    /** UC-06: duplicate fixtures (same day and opponent) are rejected. */
    @Query("""
            select count(e) > 0 from Event e join e.matchDetail m
            where e.teamId = :teamId and e.startsAt >= :dayStart and e.startsAt < :dayEnd
              and lower(m.opponent) = lower(:opponent)""")
    boolean fixtureExists(Long teamId, Instant dayStart, Instant dayEnd, String opponent);

    /** UC-14: scheduled events whose availability deadline is inside the window. */
    @Query("""
            select e from Event e
            where e.status = com.sportivo.calendar.domain.EventStatus.SCHEDULED
              and e.availabilityDeadline > :from and e.availabilityDeadline <= :to""")
    List<Event> findWithDeadlineBetween(Instant from, Instant to);

    @Query("""
            select e from Event e
            where e.teamId in :teamIds and e.status = com.sportivo.calendar.domain.EventStatus.SCHEDULED
              and e.startsAt >= :from and e.startsAt < :to""")
    List<Event> findScheduled(Collection<Long> teamIds, Instant from, Instant to);
}
