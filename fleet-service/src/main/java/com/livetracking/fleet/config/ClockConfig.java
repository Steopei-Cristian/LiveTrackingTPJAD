package com.livetracking.fleet.config;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides the {@link Clock} that services use to read the time, so tests can substitute a fixed clock.
 */
@Configuration
public class ClockConfig {

    /** Creates the configuration; Spring instantiates it. */
    public ClockConfig() {}

    /**
     * Supplies the default time source, unless another {@link Clock} bean is defined (for example in tests).
     *
     * @return a clock reading the system time in UTC
     */
    @Bean
    @ConditionalOnMissingBean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
