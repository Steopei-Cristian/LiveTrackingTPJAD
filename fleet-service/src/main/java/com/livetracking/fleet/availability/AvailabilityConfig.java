package com.livetracking.fleet.availability;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AvailabilityConfig {

    @Bean
    @ConditionalOnMissingBean(Availability.class)
    public Availability noRidesAvailability() {
        return new NoRidesAvailability();
    }
}
