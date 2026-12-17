package com.sportivo.notification.persistence;

import com.sportivo.notification.domain.DeliveryStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface DeliveryStatsRepository extends JpaRepository<DeliveryStats, DeliveryStats.Id> {

    /** Atomic increment: two threads delivering at the same time never lose a count. */
    @Modifying
    @Query(value = """
            insert into delivery_stats (stat_date, channel, delivered, failed)
            values (:day, :channel, :delivered, :failed)
            on conflict (stat_date, channel) do update set delivered = delivery_stats.delivered + excluded.delivered,
                                                    failed = delivery_stats.failed + excluded.failed""",
            nativeQuery = true)
    void add(@Param("day") LocalDate day, @Param("channel") String channel, @Param("delivered") int delivered,
             @Param("failed") int failed);

    @Query("select s from DeliveryStats s where s.id.day >= :from order by s.id.day, s.id.channel")
    List<DeliveryStats> since(@Param("from") LocalDate from);
}
