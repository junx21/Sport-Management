package com.sportivo.shared.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * A single {@link Clock} for the whole application so that tests can fix the time.
 * Dates are stored in UTC and interpreted in the club's time zone (Table 4.5).
 */
@Configuration
public class TimeConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    ZoneId clubZone(@Value("${sportivo.zone:Europe/Madrid}") String zone) {
        return ZoneId.of(zone);
    }
}
