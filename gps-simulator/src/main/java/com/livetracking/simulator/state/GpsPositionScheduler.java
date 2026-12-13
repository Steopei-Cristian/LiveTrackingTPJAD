package com.livetracking.simulator.state;

import com.livetracking.simulator.config.SimulatorProperties;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class GpsPositionScheduler {

    private final SimulatorState state;
    private final SimulatorEventPublisher publisher;
    private final SimulatorProperties properties;
    private final Clock clock;

    public GpsPositionScheduler(
            SimulatorState state,
            SimulatorEventPublisher publisher,
            SimulatorProperties properties,
            Clock simulatorClock) {
        this.state = state;
        this.publisher = publisher;
        this.properties = properties;
        this.clock = simulatorClock;
    }

    @Scheduled(fixedRateString = "${simulator.tick:1s}")
    public void publishTick() {
        for (SimulatorState.TickResult result :
                state.advance(properties.tick(), properties.speedFactor(), clock.instant())) {
            publisher.position(result.position());
            if (result.completion() != null) {
                publisher.rideCompleted(result.completion());
            }
        }
    }
}
