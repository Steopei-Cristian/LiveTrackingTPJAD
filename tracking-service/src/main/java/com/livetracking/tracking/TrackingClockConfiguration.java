package com.livetracking.tracking;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TrackingClockConfiguration {
    @Bean
    Clock clock() { return Clock.systemUTC(); }
}
