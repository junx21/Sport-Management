package com.sportivo.notification.application;

import java.time.LocalDate;
import java.util.List;

/**
 * Delivery rate of the notifications (G5) over the last days. {@code rate} is null when
 * nothing was sent through a channel in the period.
 */
public record DeliveryReport(LocalDate from, LocalDate to, double target, List<ChannelRate> channels,
                             List<DailyCount> days) {

    public record ChannelRate(String channel, long delivered, long failed, Double rate, boolean meetsTarget) {
    }

    public record DailyCount(LocalDate day, String channel, int delivered, int failed) {
    }
}
