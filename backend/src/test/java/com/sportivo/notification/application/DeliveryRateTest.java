package com.sportivo.notification.application;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** G5: the rate is delivered / (delivered + failed) and the target is 99 %. */
class DeliveryRateTest {

    @Test
    void rateAndTarget() {
        assertThat(DeliveryStatsService.toRate("email", 99, 1).rate()).isEqualTo(0.99);
        assertThat(DeliveryStatsService.toRate("email", 99, 1).meetsTarget()).isTrue();
        assertThat(DeliveryStatsService.toRate("email", 98, 2).meetsTarget()).isFalse();
        assertThat(DeliveryStatsService.toRate("in-app", 0, 0).rate()).isNull();
        assertThat(DeliveryStatsService.toRate("in-app", 0, 0).meetsTarget()).isFalse();
    }
}
