package com.livetracking.tracking;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes the {@link Clock} used to timestamp ride start and completion events, so tests can replace it with a
 * fixed clock.
 */
@Configuration
public class TrackingClockConfiguration {

    /**
     * Creates the configuration; Spring instantiates it once at startup.
     */
    public TrackingClockConfiguration() {
    }

    /**
     * Provides the production clock.
     *
     * @return a UTC system clock, never {@code null}
     */
    @Bean
    Clock clock() { return Clock.systemUTC(); }
}
