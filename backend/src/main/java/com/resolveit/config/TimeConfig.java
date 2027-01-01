package com.resolveit.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Provides one shared {@link Clock}. Services ask this clock for "now" instead of calling
 * {@code Instant.now()} directly, so tests can pass in a fixed clock and get predictable times.
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
