package com.sportivo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point of the Sportivo API (modular monolith, ADR-05).
 * Async and scheduling support the notification module (ADR-06, UC-14);
 * retry is used by the e-mail channel (NFR-R3).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@EnableAsync
@EnableScheduling
@EnableRetry
public class SportivoApplication {

    public static void main(String[] args) {
        SpringApplication.run(SportivoApplication.class, args);
    }
}
