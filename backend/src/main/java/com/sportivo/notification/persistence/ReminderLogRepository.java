package com.sportivo.notification.persistence;

import com.sportivo.notification.domain.ReminderLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReminderLogRepository extends JpaRepository<ReminderLog, ReminderLog.Id> {

    @Query("select r.id.playerId from ReminderLog r where r.id.eventId = :eventId")
    List<Long> playersReminded(Long eventId);
}
