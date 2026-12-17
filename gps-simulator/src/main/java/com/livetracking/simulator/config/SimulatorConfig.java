package com.livetracking.simulator.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Supplies the {@link Clock} that stamps simulator events, so tests can replace it with a fixed clock.
 */
@Configuration
public class SimulatorConfig {

    /**
     * Creates the configuration; Spring instantiates it once at startup.
     */
    public SimulatorConfig() {
    }

    /**
     * Provides the production clock.
     *
     * @return a UTC system clock, never {@code null}
     */
    @Bean
    Clock simulatorClock() {
        return Clock.systemUTC();
    }
}
