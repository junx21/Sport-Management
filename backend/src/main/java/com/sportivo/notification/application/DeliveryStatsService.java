package com.sportivo.notification.application;

import com.sportivo.notification.application.DeliveryReport.ChannelRate;
import com.sportivo.notification.application.DeliveryReport.DailyCount;
import com.sportivo.notification.domain.DeliveryStats;
import com.sportivo.notification.persistence.DeliveryStatsRepository;
import com.sportivo.security.application.AuthorizationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** G5: "≥ 99 % e-mail delivery success", measured from the counters of delivery_stats. */
@Service
public class DeliveryStatsService {

    /** Target of G5 (Section 1.2). */
    public static final double TARGET = 0.99;
    public static final int DEFAULT_DAYS = 14;
    public static final int MAX_DAYS = 90;

    private final DeliveryStatsRepository stats;
    private final AuthorizationService authz;
    private final Clock clock;

    public DeliveryStatsService(DeliveryStatsRepository stats, AuthorizationService authz, Clock clock) {
        this.stats = stats;
        this.authz = authz;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DeliveryReport report(int days) {
        authz.requireManager();
        int period = Math.clamp(days, 1, MAX_DAYS);
        LocalDate to = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        LocalDate from = to.minusDays(period - 1L);
        List<DeliveryStats> rows = stats.since(from);

        Map<String, long[]> totals = new TreeMap<>();
        for (DeliveryStats row : rows) {
            long[] sum = totals.computeIfAbsent(row.getId().channel(), c -> new long[2]);
            sum[0] += row.getDelivered();
            sum[1] += row.getFailed();
        }
        List<ChannelRate> channels = totals.entrySet().stream()
                .map(e -> toRate(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();
        List<DailyCount> daily = rows.stream()
                .map(r -> new DailyCount(r.getId().day(), r.getId().channel(), r.getDelivered(), r.getFailed()))
                .toList();
        return new DeliveryReport(from, to, TARGET, channels, daily);
    }

    static ChannelRate toRate(String channel, long delivered, long failed) {
        long total = delivered + failed;
        Double rate = total == 0 ? null : (double) delivered / total;
        return new ChannelRate(channel, delivered, failed, rate, rate != null && rate >= TARGET);
    }
}
